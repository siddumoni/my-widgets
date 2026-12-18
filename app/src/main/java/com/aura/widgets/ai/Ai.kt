package com.aura.widgets.ai

import com.aura.widgets.core.model.DesignJson
import com.aura.widgets.core.model.DesignValidator
import com.aura.widgets.core.model.WidgetDesign
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

object AiPrompt {
    const val SYSTEM = """You design Android home-screen widgets. Reply with ONE JSON object only (no prose, no markdown) that is a WidgetDesign:
{"id":"x","name":"..","category":"AI widgets","style":"..","widthDp":160,"heightDp":160,
 "background":{"kind":"solid|gradient|image","colors":[{"argb":4279312404,"token":""}],"angle":135,"alpha":1.0},
 "cornerDp":28,"borderDp":0,"border":{"argb":872415231},"paddingDp":14,"action":{"kind":"open_aura"},
 "elements":[{"id":"e1","type":"CLOCK","x":0,"y":0.3,"w":1,"h":0.35,"text":"","fontScale":0.9,"color":{"argb":4294967295},"color2":{"argb":855638015},"weight":300,"family":"sans","align":"start","format":"","radiusDp":0,"alpha":1,"action":{"kind":"none"}}]}
Rules:
- element type is one of: TEXT, CLOCK, DATE, BATTERY_PERCENT, BATTERY_STATUS, BATTERY_BAR, BATTERY_RING, STORAGE_TEXT, STORAGE_BAR, STORAGE_RING, NETWORK, DEVICE_MODEL, ANDROID_VERSION, RAM_TEXT, UPTIME, CPU_ABI, ICON, SHAPE, WEATHER_TEMP, WEATHER_CONDITION, WEATHER_DETAIL, WEATHER_FORECAST, WEATHER_PLACE. Media is NOT supported; never invent other types.
- x,y,w,h are fractions (0..1) of the padded widget area; keep elements inside it and non-overlapping unless layering is intended.
- colors: argb is a signed-free decimal of 0xAARRGGBB (e.g. opaque white 4294967295). For wallpaper-matching Material You colours set "token" to one of accent, accent2, onSurface, muted, surface, container (argb then acts as fallback).
- ICON elements use text = one of wifi, bluetooth, battery, flashlight, settings, volume, brightness, storage, location, moon, apps, clock, phone, rotate, airplane. ICON/other elements may have action {"kind":"settings","target":"android.settings.WIFI_SETTINGS"}.
- family is sans|serif|mono|condensed|cursive; align is start|center|end; weight 100-900; fontScale is a fraction of element height (0.5-1.0).
- Sizes: 2x2 = 160x160, 4x2 = 320x150, 4x1 = 320x70, 4x4 = 320x320.
- Choose contrasting text colours for the background. Make the design distinctive and polished."""

    fun user(request: String, current: WidgetDesign?): String =
        if (current == null) "Create a widget: $request"
        else "Current widget JSON:\n${DesignJson.encode(current)}\n\nModify it as follows and return the full updated JSON: $request"
}

object AiProtocol {
    private val json = Json { ignoreUnknownKeys = true }

    fun defaultEndpoint(provider: String) =
        if (provider == "anthropic") "https://api.anthropic.com/v1/messages" else "https://api.openai.com/v1/chat/completions"

    fun buildBody(provider: String, model: String, system: String, user: String): String = buildJsonObject {
        put("model", model)
        if (provider == "anthropic") {
            put("max_tokens", 4096)
            put("system", system)
            put("messages", buildJsonArray {
                add(buildJsonObject { put("role", "user"); put("content", user) })
            })
        } else {
            put("messages", buildJsonArray {
                add(buildJsonObject { put("role", "system"); put("content", system) })
                add(buildJsonObject { put("role", "user"); put("content", user) })
            })
        }
    }.toString()

    fun parseText(provider: String, body: String): String {
        val root = json.parseToJsonElement(body).jsonObject
        return if (provider == "anthropic") {
            root["content"]!!.jsonArray.firstOrNull { it.jsonObject["type"]?.jsonPrimitive?.contentOrNull == "text" }
                ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull ?: error("Empty response")
        } else {
            root["choices"]!!.jsonArray[0].jsonObject["message"]!!.jsonObject["content"]!!.jsonPrimitive.content
        }
    }

    fun extractJson(text: String): String {
        val a = text.indexOf('{')
        val b = text.lastIndexOf('}')
        require(a >= 0 && b > a) { "The model did not return JSON" }
        return text.substring(a, b + 1)
    }

    /** Decodes + validates model output; throws with a user-readable message when unusable. */
    fun toDesign(text: String, newId: String): WidgetDesign {
        val d = try { DesignJson.decode(extractJson(text)) } catch (e: Exception) { throw IllegalArgumentException("The AI response wasn't a valid widget (${e.message?.take(80)})") }
        val clean = DesignValidator.sanitize(d.copy(id = newId, category = "AI widgets"))
        require(clean.elements.isNotEmpty()) { "The AI returned a widget with no elements" }
        return clean
    }
}

class AiClient {
    /** Calls the user's configured provider. Never logs the key; HTTPS only. */
    suspend fun complete(provider: String, endpoint: String, model: String, apiKey: String, system: String, user: String): String =
        withContext(Dispatchers.IO) {
            require(endpoint.startsWith("https://")) { "Endpoint must use https://" }
            require(apiKey.isNotBlank()) { "No API key configured" }
            require(model.isNotBlank()) { "No model configured" }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 15_000; readTimeout = 90_000; doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (provider == "anthropic") {
                    setRequestProperty("x-api-key", apiKey); setRequestProperty("anthropic-version", "2023-06-01")
                } else setRequestProperty("Authorization", "Bearer $apiKey")
            }
            try {
                conn.outputStream.use { it.write(AiProtocol.buildBody(provider, model, system, user).toByteArray()) }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error("AI provider error $code: ${body.take(200)}")
                AiProtocol.parseText(provider, body)
            } finally { conn.disconnect() }
        }
}
