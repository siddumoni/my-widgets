package com.aura.widgets.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.aura.widgets.core.model.WidgetDesign

object Pinning {
    private const val PREFS = "aura_pin"
    private const val MAX_AGE_MS = 10 * 60_000L

    fun providerFor(d: WidgetDesign): Class<out BaseAuraProvider> {
        val ratio = d.widthDp.toFloat() / d.heightDp.coerceAtLeast(1)
        return when {
            ratio >= 3.2f -> AuraWidget4x1::class.java
            ratio >= 1.8f -> AuraWidget4x2::class.java
            d.widthDp >= 250 && d.heightDp >= 250 -> AuraWidget4x4::class.java
            else -> AuraWidget2x2::class.java
        }
    }

    fun isSupported(ctx: Context) = AppWidgetManager.getInstance(ctx).isRequestPinAppWidgetSupported

    /** Asks the launcher to pin a widget; the chosen design is bound when the new widget id first appears. */
    fun request(ctx: Context, d: WidgetDesign): Boolean {
        val awm = AppWidgetManager.getInstance(ctx)
        if (!awm.isRequestPinAppWidgetSupported) return false
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("design", d.id).putLong("t", System.currentTimeMillis()).apply()
        return awm.requestPinAppWidget(ComponentName(ctx, providerFor(d)), null, null)
    }

    fun consumePending(ctx: Context): String? {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val id = p.getString("design", null) ?: return null
        val fresh = System.currentTimeMillis() - p.getLong("t", 0) < MAX_AGE_MS
        p.edit().clear().apply()
        return if (fresh) id else null
    }
}
