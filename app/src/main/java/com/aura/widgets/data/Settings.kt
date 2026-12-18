package com.aura.widgets.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_settings")

data class AppSettings(
    val themeMode: String = "system", // system | light | dark
    val dynamicColor: Boolean = true,
    val accent: Long = 0xFF6C4CFF,
    val cornerScale: Float = 1f,
    val spacingScale: Float = 1f,
    val transparency: Float = 1f,
    val animationIntensity: Float = 1f,
    val haptics: Boolean = true,
    val refreshMinutes: Int = 30,
    val favoriteApps: Set<String> = emptySet(),
    // Weather (Open-Meteo needs no key; the provider URL is configurable)
    val weatherName: String = "",
    val weatherLat: Float = Float.NaN,
    val weatherLon: Float = Float.NaN,
    val weatherUnitsCelsius: Boolean = true,
    // AI
    val aiProvider: String = "openai", // openai (OpenAI-compatible) | anthropic
    val aiEndpoint: String = "https://api.openai.com/v1/chat/completions",
    val aiModel: String = "",
    // Quick Settings tile targets
    val tileApp: String = "",
    val tileSetting: String = "android.settings.SETTINGS",
)

/** Backup-safe subset of settings (never secrets). */
fun AppSettings.toBackupMap(): Map<String, String> = mapOf(
    "theme" to themeMode, "dynamic" to dynamicColor.toString(), "accent" to accent.toString(),
    "corner" to cornerScale.toString(), "spacing" to spacingScale.toString(), "transparency" to transparency.toString(),
    "anim" to animationIntensity.toString(), "haptics" to haptics.toString(), "refresh" to refreshMinutes.toString(),
)

fun AppSettings.applyBackupMap(m: Map<String, String>): AppSettings = copy(
    themeMode = m["theme"]?.takeIf { it in setOf("system", "light", "dark") } ?: themeMode,
    dynamicColor = m["dynamic"]?.toBooleanStrictOrNull() ?: dynamicColor,
    accent = m["accent"]?.toLongOrNull() ?: accent,
    cornerScale = m["corner"]?.toFloatOrNull()?.coerceIn(0.5f, 1.5f) ?: cornerScale,
    spacingScale = m["spacing"]?.toFloatOrNull()?.coerceIn(0.75f, 1.5f) ?: spacingScale,
    transparency = m["transparency"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: transparency,
    animationIntensity = m["anim"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: animationIntensity,
    haptics = m["haptics"]?.toBooleanStrictOrNull() ?: haptics,
    refreshMinutes = m["refresh"]?.toIntOrNull()?.takeIf { it in setOf(15, 30, 60, 180) } ?: refreshMinutes,
)

class SettingsStore(private val ctx: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val dynamic = booleanPreferencesKey("dynamic")
        val accent = longPreferencesKey("accent")
        val corner = floatPreferencesKey("corner")
        val spacing = floatPreferencesKey("spacing")
        val transparency = floatPreferencesKey("transparency")
        val anim = floatPreferencesKey("anim")
        val haptics = booleanPreferencesKey("haptics")
        val refresh = intPreferencesKey("refresh")
        val favApps = stringSetPreferencesKey("fav_apps")
        val wName = stringPreferencesKey("w_name")
        val wLat = floatPreferencesKey("w_lat")
        val wLon = floatPreferencesKey("w_lon")
        val wC = booleanPreferencesKey("w_c")
        val aiProvider = stringPreferencesKey("ai_provider")
        val aiEndpoint = stringPreferencesKey("ai_endpoint")
        val aiModel = stringPreferencesKey("ai_model")
        val tileApp = stringPreferencesKey("tile_app")
        val tileSetting = stringPreferencesKey("tile_setting")
    }

    val flow: Flow<AppSettings> = ctx.dataStore.data.map { p ->
        val d = AppSettings()
        AppSettings(
            themeMode = p[K.theme] ?: d.themeMode,
            dynamicColor = p[K.dynamic] ?: d.dynamicColor,
            accent = p[K.accent] ?: d.accent,
            cornerScale = p[K.corner] ?: d.cornerScale,
            spacingScale = p[K.spacing] ?: d.spacingScale,
            transparency = p[K.transparency] ?: d.transparency,
            animationIntensity = p[K.anim] ?: d.animationIntensity,
            haptics = p[K.haptics] ?: d.haptics,
            refreshMinutes = p[K.refresh] ?: d.refreshMinutes,
            favoriteApps = p[K.favApps] ?: d.favoriteApps,
            weatherName = p[K.wName] ?: d.weatherName,
            weatherLat = p[K.wLat] ?: d.weatherLat,
            weatherLon = p[K.wLon] ?: d.weatherLon,
            weatherUnitsCelsius = p[K.wC] ?: d.weatherUnitsCelsius,
            aiProvider = p[K.aiProvider] ?: d.aiProvider,
            aiEndpoint = p[K.aiEndpoint] ?: d.aiEndpoint,
            aiModel = p[K.aiModel] ?: d.aiModel,
            tileApp = p[K.tileApp] ?: d.tileApp,
            tileSetting = p[K.tileSetting] ?: d.tileSetting,
        )
    }

    suspend fun current(): AppSettings = flow.first()

    suspend fun save(s: AppSettings) {
        ctx.dataStore.edit { p ->
            p[K.theme] = s.themeMode
            p[K.dynamic] = s.dynamicColor
            p[K.accent] = s.accent
            p[K.corner] = s.cornerScale
            p[K.spacing] = s.spacingScale
            p[K.transparency] = s.transparency
            p[K.anim] = s.animationIntensity
            p[K.haptics] = s.haptics
            p[K.refresh] = s.refreshMinutes
            p[K.favApps] = s.favoriteApps
            p[K.wName] = s.weatherName
            if (!s.weatherLat.isNaN()) p[K.wLat] = s.weatherLat else p.remove(K.wLat)
            if (!s.weatherLon.isNaN()) p[K.wLon] = s.weatherLon else p.remove(K.wLon)
            p[K.wC] = s.weatherUnitsCelsius
            p[K.aiProvider] = s.aiProvider
            p[K.aiEndpoint] = s.aiEndpoint
            p[K.aiModel] = s.aiModel
            p[K.tileApp] = s.tileApp
            p[K.tileSetting] = s.tileSetting
        }
    }

    suspend fun update(block: (AppSettings) -> AppSettings) = save(block(current()))

    suspend fun reset() = ctx.dataStore.edit { it.clear() }
}

/** API keys live only in the Android Keystore-encrypted private prefs; never in source or backups. */
class SecretStore(ctx: Context) {
    private val prefs: SharedPreferences = ctx.getSharedPreferences("aura_secrets", Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    fun put(name: String, value: String) {
        if (value.isEmpty()) { prefs.edit().remove(name).apply(); return }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val enc = c.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(name, Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(enc, Base64.NO_WRAP)).apply()
    }

    fun get(name: String): String {
        val s = prefs.getString(name, null) ?: return ""
        return try {
            val (iv, data) = s.split(":")
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(c.doFinal(Base64.decode(data, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun has(name: String) = prefs.contains(name)
    fun clear() = prefs.edit().clear().apply()

    companion object {
        const val AI_KEY = "ai_api_key"
        private const val ALIAS = "aura_secret_key"
    }
}

/** Test hook so unit tests can reach the extension helpers without Android types. */
object AppSettingsTestAccess {
    fun AppSettings.map() = toBackupMap()
    fun AppSettings.apply(m: Map<String, String>) = applyBackupMap(m)
}
