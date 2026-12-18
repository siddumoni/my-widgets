package com.aura.widgets.system

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.aura.widgets.core.render.DeviceData
import com.aura.widgets.core.render.Palette

/** How Android lets a third-party app deal with a feature. Drives the UI so no control is ever faked. */
enum class Api { PUBLIC_API, SETTINGS_PANEL, SETTINGS_INTENT, TILE_SERVICE, READ_ONLY, UNSUPPORTED }

data class Capability(
    val id: String,
    val title: String,
    val category: String,
    val api: Api,
    val settingKey: String,
    val permissions: List<String> = emptyList(),
    val minSdk: Int = 31,
    val interactive: Boolean = false,
    val fallback: String = "",
)

object Capabilities {
    val all = listOf(
        Capability("wifi", "Wi-Fi", "Connectivity", Api.SETTINGS_PANEL, "internet", fallback = "Android 10+ forbids apps from switching Wi-Fi; the Internet panel is the supported route."),
        Capability("bluetooth", "Bluetooth", "Connectivity", Api.SETTINGS_INTENT, "bluetooth", listOf(Manifest.permission.BLUETOOTH_CONNECT), fallback = "State needs Bluetooth permission; toggling opens settings."),
        Capability("mobile", "Mobile data", "Connectivity", Api.SETTINGS_PANEL, "internet", fallback = "Only the active network type can be read; changing it opens the Internet panel."),
        Capability("airplane", "Airplane mode", "Connectivity", Api.SETTINGS_INTENT, "airplane", fallback = "Apps cannot toggle airplane mode since Android 4.2."),
        Capability("hotspot", "Hotspot", "Connectivity", Api.UNSUPPORTED, "hotspot", fallback = "No public API or screen; opens network settings."),
        Capability("nfc", "NFC", "Connectivity", Api.SETTINGS_INTENT, "nfc", listOf(Manifest.permission.NFC), fallback = "State is readable; toggling opens NFC settings."),
        Capability("flashlight", "Flashlight", "Quick controls", Api.PUBLIC_API, "all", interactive = true, fallback = "Also available as a Quick Settings tile."),
        Capability("brightness", "Brightness", "Display", Api.PUBLIC_API, "brightness", listOf(Manifest.permission.WRITE_SETTINGS), interactive = true, fallback = "Needs the optional “Modify system settings” access; otherwise opens Display settings."),
        Capability("rotation", "Auto rotation", "Display", Api.PUBLIC_API, "brightness", listOf(Manifest.permission.WRITE_SETTINGS), interactive = true, fallback = "Needs “Modify system settings” access."),
        Capability("timeout", "Screen timeout", "Display", Api.SETTINGS_INTENT, "screen_timeout", fallback = "Read-only state; changing it opens Display settings."),
        Capability("darkmode", "Dark mode", "Display", Api.READ_ONLY, "dark_theme", fallback = "System theme can only be changed in Settings."),
        Capability("volume", "Volume", "Sound", Api.PUBLIC_API, "volume_panel", interactive = true, fallback = "Ring/notification streams can be blocked by Do Not Disturb."),
        Capability("dnd", "Do Not Disturb", "Sound", Api.PUBLIC_API, "all", listOf("notification_policy"), interactive = true, fallback = "Needs Do Not Disturb access, granted by you in system settings."),
        Capability("battery", "Battery saver", "Device", Api.READ_ONLY, "battery", fallback = "State only; changing it opens Battery settings."),
        Capability("location", "Location", "Device", Api.SETTINGS_INTENT, "location", fallback = "State only; changing it opens Location settings."),
        Capability("storage", "Storage", "Device", Api.READ_ONLY, "storage", fallback = "Read-only usage; opens Storage settings."),
    )
    fun byId(id: String) = all.first { it.id == id }
}

object Torch {
    private val main = Handler(Looper.getMainLooper())

    private fun mgr(ctx: Context) = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    fun cameraId(ctx: Context): String? = try {
        mgr(ctx).cameraIdList.firstOrNull { mgr(ctx).getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
    } catch (_: Exception) { null }

    fun available(ctx: Context) = cameraId(ctx) != null

    fun set(ctx: Context, on: Boolean): Boolean = try {
        val id = cameraId(ctx) ?: return false
        mgr(ctx).setTorchMode(id, on); true
    } catch (_: Exception) { false }

    fun register(ctx: Context, cb: (Boolean) -> Unit): CameraManager.TorchCallback {
        val c = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { cb(enabled) }
        }
        mgr(ctx).registerTorchCallback(c, main)
        return c
    }

    fun unregister(ctx: Context, c: CameraManager.TorchCallback) = mgr(ctx).unregisterTorchCallback(c)
}

object SystemState {
    fun hasPermission(ctx: Context, p: String): Boolean = when (p) {
        "notification_policy" -> (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted
        Manifest.permission.WRITE_SETTINGS -> Settings.System.canWrite(ctx)
        else -> ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    }

    fun canWriteSettings(ctx: Context) = Settings.System.canWrite(ctx)
    fun hasDndAccess(ctx: Context) = hasPermission(ctx, "notification_policy")

    /** Human-readable live state, or null when Android exposes none. Never fabricated. */
    fun state(ctx: Context, id: String): String? = try {
        when (id) {
            "wifi" -> onOff((ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled)
            "bluetooth" -> if (!hasPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT)) "Permission needed"
            else (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as android.bluetooth.BluetoothManager).adapter?.let { onOff(it.isEnabled) } ?: "Not available"
            "mobile" -> DeviceData.network(ctx).let { if (it == "Mobile data") "Active network" else "Not the active network" }
            "airplane" -> onOff(Settings.Global.getInt(ctx.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1)
            "nfc" -> NfcAdapter.getDefaultAdapter(ctx)?.let { onOff(it.isEnabled) } ?: "Not available"
            "brightness" -> "${Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 0) * 100 / 255}%"
            "rotation" -> onOff(Settings.System.getInt(ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1)
            "timeout" -> Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 0).let { ms ->
                if (ms >= 60_000) "${ms / 60_000} min" else "${ms / 1000} s"
            }
            "darkmode" -> onOff(Palette.isDark(ctx))
            "dnd" -> onOff((ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL)
            "battery" -> DeviceData.battery(ctx).percent.toString() + "%" +
                if ((ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode) " · Saver on" else ""
            "location" -> onOff((ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager).isLocationEnabled)
            "storage" -> DeviceData.storage().let { "${DeviceData.formatBytes(it.freeBytes)} free" }
            "hotspot" -> "No public state"
            else -> null
        }
    } catch (_: Exception) { null }

    private fun onOff(b: Boolean) = if (b) "On" else "Off"

    // ---- Real controls ---------------------------------------------------------------------

    val streams = listOf(
        "Media" to AudioManager.STREAM_MUSIC, "Ring" to AudioManager.STREAM_RING,
        "Notifications" to AudioManager.STREAM_NOTIFICATION, "Alarm" to AudioManager.STREAM_ALARM,
    )

    fun volume(ctx: Context, stream: Int): Pair<Int, Int> {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getStreamVolume(stream) to am.getStreamMaxVolume(stream)
    }

    fun setVolume(ctx: Context, stream: Int, v: Int): Boolean = try {
        (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).setStreamVolume(stream, v, 0); true
    } catch (_: SecurityException) { false }

    fun brightnessRaw(ctx: Context) = Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)

    fun setBrightness(ctx: Context, raw: Int): Boolean {
        if (!Settings.System.canWrite(ctx)) return false
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        return Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw.coerceIn(1, 255))
    }

    fun setRotation(ctx: Context, on: Boolean): Boolean =
        Settings.System.canWrite(ctx) && Settings.System.putInt(ctx.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0)

    fun setDnd(ctx: Context, on: Boolean): Boolean {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return false
        nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
        return true
    }
}
