package com.aura.widgets.data

import android.content.Context
import com.aura.widgets.AuraApp
import com.aura.widgets.core.weather.WeatherParser
import com.aura.widgets.core.weather.WeatherSnapshot
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class GeoResult(val name: String, val lat: Float, val lon: Float)

/** Open-Meteo needs no API key. Responses are cached; widgets only ever read the cache while rendering. */
object WeatherRepository {
    private const val PREFS = "aura_weather"
    private val json = Json { ignoreUnknownKeys = true }

    fun cached(ctx: Context): WeatherSnapshot? = try {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("snap", null)?.let { json.decodeFromString(WeatherSnapshot.serializer(), it) }
    } catch (_: Exception) { null }

    private fun store(ctx: Context, s: WeatherSnapshot) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("snap", json.encodeToString(WeatherSnapshot.serializer(), s)).apply()
    }

    fun clear(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()

    /** Fetches only when the cache is older than [maxAgeMs], for another place/unit, or when [force]. */
    suspend fun refresh(ctx: Context, force: Boolean = false, maxAgeMs: Long = 30 * 60_000L): Result<WeatherSnapshot?> = withContext(Dispatchers.IO) {
        val s = (ctx.applicationContext as AuraApp).container.settings.current()
        if (s.weatherLat.isNaN() || s.weatherLon.isNaN()) return@withContext Result.success(null)
        val old = cached(ctx)
        val fresh = old != null && old.place == s.weatherName && old.celsius == s.weatherUnitsCelsius &&
            System.currentTimeMillis() - old.fetchedAt < maxAgeMs
        if (fresh && !force) return@withContext Result.success(old)
        try {
            val body = get(WeatherParser.url(s.weatherLat, s.weatherLon, s.weatherUnitsCelsius))
            val snap = WeatherParser.parse(body, s.weatherName, s.weatherUnitsCelsius, System.currentTimeMillis())
            store(ctx, snap)
            Result.success(snap)
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun search(query: String): Result<List<GeoResult>> = withContext(Dispatchers.IO) {
        try {
            val body = get("https://geocoding-api.open-meteo.com/v1/search?count=6&name=" + URLEncoder.encode(query.trim(), "UTF-8"))
            val res = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray ?: return@withContext Result.success(emptyList())
            Result.success(res.map {
                val o = it.jsonObject
                val label = listOfNotNull(o["name"]?.jsonPrimitive?.content, o["admin1"]?.jsonPrimitive?.content, o["country"]?.jsonPrimitive?.content).joinToString(", ")
                GeoResult(label, (o["latitude"]!!.jsonPrimitive.doubleOrNull ?: 0.0).toFloat(), (o["longitude"]!!.jsonPrimitive.doubleOrNull ?: 0.0).toFloat())
            })
        } catch (e: Exception) { Result.failure(e) }
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 15_000
        try {
            if (c.responseCode !in 200..299) error("Weather service error ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}
