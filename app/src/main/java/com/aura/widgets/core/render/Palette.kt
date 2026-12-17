package com.aura.widgets.core.render

import android.content.Context
import android.content.res.Configuration
import com.aura.widgets.core.model.ColorRef

/** Resolves Material You tokens from the system wallpaper palette (Android 12+). */
object Palette {
    fun isDark(ctx: Context): Boolean =
        (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val tokens = listOf("accent", "onSurface", "muted", "surface", "container", "accent2")

    fun resolve(ctx: Context, ref: ColorRef): Int {
        if (ref.token.isBlank()) return ref.argb.toInt()
        val dark = isDark(ctx)
        val res = when (ref.token) {
            "accent" -> if (dark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600
            "accent2" -> if (dark) android.R.color.system_accent3_200 else android.R.color.system_accent3_600
            "onSurface" -> if (dark) android.R.color.system_neutral1_50 else android.R.color.system_neutral1_900
            "muted" -> if (dark) android.R.color.system_neutral2_300 else android.R.color.system_neutral2_600
            "surface" -> if (dark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50
            "container" -> if (dark) android.R.color.system_accent2_800 else android.R.color.system_accent2_100
            else -> return ref.argb.toInt()
        }
        return try { ctx.getColor(res) } catch (_: Exception) { ref.argb.toInt() }
    }
}
