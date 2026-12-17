package com.aura.widgets.core.render

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import java.util.Locale

/** Real device readings only. Nothing in here is simulated. */
object DeviceData {
    data class Battery(val percent: Int, val charging: Boolean, val full: Boolean, val tempC: Float?)

    fun battery(ctx: Context): Battery {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val temp = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
        return Battery(
            percent = pct,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING,
            full = status == BatteryManager.BATTERY_STATUS_FULL,
            tempC = if (temp == Int.MIN_VALUE) null else temp / 10f,
        )
    }

    data class Storage(val totalBytes: Long, val freeBytes: Long) {
        val usedFraction: Float get() = if (totalBytes <= 0) 0f else 1f - freeBytes.toFloat() / totalBytes
    }

    fun storage(): Storage {
        val s = StatFs(Environment.getDataDirectory().path)
        return Storage(s.blockCountLong * s.blockSizeLong, s.availableBlocksLong * s.blockSizeLong)
    }

    data class Memory(val totalBytes: Long, val availBytes: Long) {
        val usedFraction: Float get() = if (totalBytes <= 0) 0f else 1f - availBytes.toFloat() / totalBytes
    }

    fun memory(ctx: Context): Memory {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return Memory(mi.totalMem, mi.availMem)
    }

    fun network(ctx: Context): String {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "Connected"
        }
    }

    fun deviceModel(): String {
        val m = Build.MODEL ?: ""
        val man = Build.MANUFACTURER ?: ""
        return if (m.startsWith(man, ignoreCase = true)) m else "${man.replaceFirstChar { it.uppercase() }} $m".trim()
    }

    fun androidVersion(): String = "Android ${Build.VERSION.RELEASE}"

    fun cpuAbi(): String = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"

    fun uptime(): String = formatDuration(SystemClock.elapsedRealtime())

    fun formatDuration(ms: Long): String {
        val totalMin = ms / 60_000
        val d = totalMin / (60 * 24)
        val h = (totalMin / 60) % 24
        val m = totalMin % 60
        return when {
            d > 0 -> "${d}d ${h}h"
            h > 0 -> "${h}h ${m}m"
            else -> "${m}m"
        }
    }

    fun formatBytes(b: Long): String {
        val gb = b / 1_000_000_000.0
        return if (gb >= 10) String.format(Locale.US, "%.0f GB", gb) else String.format(Locale.US, "%.1f GB", gb)
    }
}
