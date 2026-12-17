package com.aura.widgets.system

data class SettingEntry(
    val key: String,
    val title: String,
    val category: String,
    val action: String,
    val icon: String,
    val note: String = "",
)

/** Public Settings intents only. Every action is verified with resolveActivity before use (see Actions.settingsIntent). */
object SettingsCatalog {
    const val PANEL_INTERNET = "android.settings.panel.action.INTERNET_CONNECTIVITY"
    const val PANEL_VOLUME = "android.settings.panel.action.VOLUME"
    const val PANEL_NFC = "android.settings.panel.action.NFC"

    val all: List<SettingEntry> = listOf(
        SettingEntry("brightness", "Brightness", "Display", "android.settings.DISPLAY_SETTINGS", "brightness"),
        SettingEntry("adaptive_brightness", "Adaptive brightness", "Display", "android.settings.DISPLAY_SETTINGS", "brightness"),
        SettingEntry("screen_timeout", "Screen timeout", "Display", "android.settings.DISPLAY_SETTINGS", "clock"),
        SettingEntry("font_size", "Font size", "Display", "android.settings.DISPLAY_SETTINGS", "settings"),
        SettingEntry("display_size", "Display size", "Display", "android.settings.DISPLAY_SETTINGS", "phone"),
        SettingEntry("dark_theme", "Dark theme", "Display", "android.settings.DISPLAY_SETTINGS", "moon"),
        SettingEntry("wifi", "Wi-Fi", "Connectivity", "android.settings.WIFI_SETTINGS", "wifi"),
        SettingEntry("internet", "Internet panel", "Connectivity", PANEL_INTERNET, "wifi", "Quick panel with Wi-Fi and mobile data switches"),
        SettingEntry("bluetooth", "Bluetooth", "Connectivity", "android.settings.BLUETOOTH_SETTINGS", "bluetooth"),
        SettingEntry("mobile", "Mobile network", "Connectivity", "android.settings.WIRELESS_SETTINGS", "phone"),
        SettingEntry("hotspot", "Hotspot & tethering", "Connectivity", "android.settings.WIRELESS_SETTINGS", "wifi", "Android has no public hotspot screen; opens network settings"),
        SettingEntry("nfc", "NFC", "Connectivity", "android.settings.NFC_SETTINGS", "phone"),
        SettingEntry("airplane", "Airplane mode", "Connectivity", "android.settings.AIRPLANE_MODE_SETTINGS", "airplane"),
        SettingEntry("volume_panel", "Volume panel", "Sound", PANEL_VOLUME, "volume"),
        SettingEntry("media_volume", "Media volume", "Sound", "android.settings.SOUND_SETTINGS", "volume"),
        SettingEntry("ring_volume", "Ring volume", "Sound", "android.settings.SOUND_SETTINGS", "volume"),
        SettingEntry("notification_volume", "Notification volume", "Sound", "android.settings.SOUND_SETTINGS", "volume"),
        SettingEntry("alarm_volume", "Alarm volume", "Sound", "android.settings.SOUND_SETTINGS", "volume"),
        SettingEntry("vibration", "Vibration", "Sound", "android.settings.SOUND_SETTINGS", "volume"),
        SettingEntry("battery", "Battery", "Device", "android.settings.BATTERY_SAVER_SETTINGS", "battery"),
        SettingEntry("storage", "Storage", "Device", "android.settings.INTERNAL_STORAGE_SETTINGS", "storage"),
        SettingEntry("apps", "Apps", "Device", "android.settings.APPLICATION_SETTINGS", "apps"),
        SettingEntry("default_apps", "Default apps", "Device", "android.settings.MANAGE_DEFAULT_APPS_SETTINGS", "apps"),
        SettingEntry("language", "Language", "Device", "android.settings.LOCALE_SETTINGS", "settings"),
        SettingEntry("date_time", "Date & time", "Device", "android.settings.DATE_SETTINGS", "clock"),
        SettingEntry("location", "Location", "Device", "android.settings.LOCATION_SOURCE_SETTINGS", "location"),
        SettingEntry("security", "Security", "Device", "android.settings.SECURITY_SETTINGS", "settings"),
        SettingEntry("privacy", "Privacy", "Device", "android.settings.PRIVACY_SETTINGS", "settings"),
        SettingEntry("all", "All settings", "Device", "android.settings.SETTINGS", "settings"),
    )

    val actions: List<String> = all.map { it.action }.distinct()
    fun byKey(key: String) = all.firstOrNull { it.key == key }
    fun byAction(action: String) = all.firstOrNull { it.action == action }
}
