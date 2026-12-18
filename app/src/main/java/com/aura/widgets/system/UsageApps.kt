package com.aura.widgets.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

/** Optional: ranks apps by foreground time. Requires the user to grant Usage access; never requested silently. */
object UsageApps {
    fun granted(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    }

    fun frequent(ctx: Context, days: Int = 7, limit: Int = 16): List<String> {
        if (!granted(ctx)) return emptyList()
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        return usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - days * 86_400_000L, now)
            .groupBy { it.packageName }
            .mapValues { e -> e.value.sumOf { it.totalTimeInForeground } }
            .filterValues { it > 0 }
            .entries.sortedByDescending { it.value }.map { it.key }.take(limit)
    }

    fun recent(ctx: Context, limit: Int = 8): List<String> {
        if (!granted(ctx)) return emptyList()
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        return usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 3 * 86_400_000L, now)
            .sortedByDescending { it.lastTimeUsed }.map { it.packageName }.distinct().take(limit)
    }
}
