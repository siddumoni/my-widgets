package com.aura.widgets.ai

import com.aura.widgets.core.model.Background
import com.aura.widgets.core.model.ClickAction
import com.aura.widgets.core.model.ColorRef
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.templates.B

/** Deterministic offline fallback: keyword-driven, always yields a valid design. Not an AI; the UI says so. */
object RuleBasedGenerator {
    data class Result(val design: WidgetDesign, val notes: List<String>)

    private val colors = mapOf(
        "red" to 0xFFFF3B4EL, "blue" to 0xFF2E7DFFL, "green" to 0xFF22C55EL, "purple" to 0xFF8B5CF6L, "violet" to 0xFF8B5CF6L,
        "orange" to 0xFFFF8A00L, "pink" to 0xFFFF6FB5L, "teal" to 0xFF1FD1C4L, "cyan" to 0xFF22D3EEL, "yellow" to 0xFFFFE600L,
    )

    fun generate(prompt: String, id: String): Result {
        val p = prompt.lowercase()
        val notes = ArrayList<String>()
        fun has(vararg w: String) = w.any { p.contains(it) }

        if (has("music", "media", "song")) notes += "Media elements aren't part of designs yet, so the media part was skipped."

        val wants = ArrayList<ElementType>()
        if (has("clock", "time")) wants += ElementType.CLOCK
        if (has("date", "calendar", "day")) wants += ElementType.DATE
        if (has("battery", "charge")) wants += if (has("bar")) ElementType.BATTERY_BAR else if (has("ring", "circle")) ElementType.BATTERY_RING else ElementType.BATTERY_PERCENT
        if (has("wifi", "wi-fi", "network", "internet")) wants += ElementType.NETWORK
        if (has("storage", "disk")) wants += ElementType.STORAGE_BAR
        if (has("weather", "temperature", "forecast")) { wants += ElementType.WEATHER_TEMP; wants += ElementType.WEATHER_CONDITION; if (has("forecast")) wants += ElementType.WEATHER_FORECAST }
        if (has("ram", "memory")) wants += ElementType.RAM_TEXT
        if (has("model", "device")) wants += ElementType.DEVICE_MODEL
        if (has("uptime")) wants += ElementType.UPTIME
        if (wants.isEmpty()) { wants += ElementType.CLOCK; wants += ElementType.DATE; notes += "No specific content found, so I used clock and date." }
        val icons = ArrayList<String>()
        if (has("bluetooth")) icons += "bluetooth"
        if (has("wifi", "wi-fi")) icons += "wifi"
        if (has("brightness")) icons += "brightness"
        if (has("volume", "sound")) icons += "volume"
        if (has("flashlight", "torch")) icons += "flashlight"

        val nothing = has("nothing", "dot", "mono")
        val light = has("light", "white", "pastel", "paper") && !has("dark")
        val glass = has("glass", "frosted")
        val transparent = has("transparent", "clear", "see-through")
        val dynamic = has("dynamic", "material you", "phone's theme", "wallpaper", "system color")
        val grad = has("gradient", "aurora")
        val serif = has("editorial", "serif", "elegant")
        val accentWord = colors.entries.firstOrNull { p.contains(it.key) }?.value
        val accent = accentWord ?: if (nothing) 0xFFFF2B2BL else 0xFF7C9CFFL

        val bg = when {
            transparent -> Background("solid", listOf(B.c(0x00000000)), alpha = 0f)
            dynamic -> Background("solid", listOf(B.tok("container", 0xFF2A2A38)))
            glass -> Background("gradient", listOf(B.c(0x66FFFFFF), B.c(0x22FFFFFF)), 135)
            grad -> Background("gradient", listOf(B.c(accentWord ?: 0xFF6C4CFF), B.c(0xFF1FD1C4)), 120)
            nothing -> Background("solid", listOf(B.c(0xFF000000)))
            light -> Background("gradient", listOf(B.c(0xFFFFE3F0), B.c(0xFFDDE8FF)), 150)
            else -> Background("solid", listOf(B.c(0xFF121218)))
        }
        val onDark = !(light && !glass && !transparent && !dynamic)
        val text = if (dynamic) B.tok("onSurface") else if (onDark || transparent) B.c(0xFFFFFFFF) else B.c(0xFF22202B)
        val muted = if (dynamic) B.tok("muted") else if (onDark || transparent) B.c(0xB3FFFFFF) else B.c(0xFF6A5A7E)
        val accentRef = if (dynamic) B.tok("accent", accent) else B.c(accent)
        val family = if (nothing) "mono" else if (serif) "serif" else "sans"

        val wide = has("wide", "strip", "bar") && !has("battery bar") && wants.size + icons.size <= 3
        val (w, h) = when {
            wide -> 320 to 70
            wants.size + (if (icons.isNotEmpty()) 1 else 0) <= 2 -> 160 to 160
            wants.size + (if (icons.isNotEmpty()) 1 else 0) <= 4 -> 320 to 150
            else -> 320 to 320
        }

        val els = ArrayList<Element>()
        val rest = wants.filter { it != ElementType.CLOCK }
        val hasClock = ElementType.CLOCK in wants
        if (wide) {
            var x = 0f
            if (hasClock) { els += B.el("clock", ElementType.CLOCK, 0f, 0f, 0.3f, 1f, color = text, fs = 0.85f, weight = if (nothing) 400 else 300, family = family); x = 0.32f }
            val each = (1f - x) / rest.size.coerceAtLeast(1)
            rest.forEachIndexed { i, t -> els += styled(t, "e$i", x + i * each, 0.1f, each, 0.8f, text, muted, accentRef, family) }
        } else {
            var y = 0f
            if (hasClock) {
                val ch = if (h >= 300) 0.2f else if (rest.isEmpty() && icons.isEmpty()) 0.45f else 0.38f
                val cy = if (rest.isEmpty() && icons.isEmpty()) 0.25f else 0.02f
                els += B.el("clock", ElementType.CLOCK, 0f, cy, 1f, ch, color = text, fs = 0.95f, weight = if (nothing) 400 else 300, family = family, align = if (w == 160 && !nothing) "start" else "start")
                y = cy + ch + 0.03f
            }
            val slots = rest.size + if (icons.isNotEmpty()) 1 else 0
            val rowH = if (slots == 0) 0f else minOf(0.16f, (0.96f - y) / slots - 0.02f).coerceAtLeast(0.05f)
            rest.forEachIndexed { i, t ->
                val big = t == ElementType.BATTERY_BAR || t == ElementType.STORAGE_BAR
                els += styled(t, "e$i", 0f, y, 1f, if (big) rowH * 0.6f else rowH, text, muted, accentRef, family)
                y += rowH + 0.02f
            }
            if (icons.isNotEmpty()) {
                val iw = 1f / (icons.size.coerceAtLeast(1) * 1.4f)
                icons.forEachIndexed { i, k ->
                    els += B.el("i$i", ElementType.ICON, i * iw * 1.3f, y.coerceAtMost(0.8f), iw, rowH.coerceAtLeast(0.14f), text = k, color = accentRef,
                        action = ClickAction("settings", iconAction(k)))
                }
            }
        }
        val d = WidgetDesign(
            id = id, name = prompt.trim().take(32).ifBlank { "Generated widget" }, category = "AI widgets", style = "Generated (offline)",
            widthDp = w, heightDp = h, background = bg, cornerDp = if (has("round", "pastel")) 44f else if (has("sharp", "square")) 8f else 28f,
            borderDp = if (glass || nothing) 1f else 0f, border = B.c(0x44FFFFFF), paddingDp = 14f, elements = els,
        )
        return Result(com.aura.widgets.core.model.DesignValidator.sanitize(d), notes)
    }

    private fun iconAction(k: String) = when (k) {
        "bluetooth" -> "android.settings.BLUETOOTH_SETTINGS"
        "wifi" -> "android.settings.panel.action.INTERNET_CONNECTIVITY"
        "brightness" -> "android.settings.DISPLAY_SETTINGS"
        "volume" -> "android.settings.panel.action.VOLUME"
        else -> "android.settings.SETTINGS"
    }

    private fun styled(t: ElementType, id: String, x: Float, y: Float, w: Float, h: Float, text: ColorRef, muted: ColorRef, accent: ColorRef, family: String): Element = when (t) {
        ElementType.DATE -> B.el(id, t, x, y, w, h, color = muted, fs = 0.8f, weight = 500, family = family)
        ElementType.BATTERY_BAR, ElementType.STORAGE_BAR -> B.el(id, t, x, y, w, h, color = accent, color2 = B.c(0x33FFFFFF))
        ElementType.BATTERY_RING -> B.el(id, t, x, y, w.coerceAtMost(0.3f), h * 2, color = accent, fs = 0.5f, weight = 600)
        ElementType.WEATHER_TEMP -> B.el(id, t, x, y, w, h * 1.6f, color = text, fs = 0.95f, weight = 300, family = family)
        ElementType.WEATHER_CONDITION, ElementType.WEATHER_FORECAST -> B.el(id, t, x, y, w, h, color = muted, fs = 0.8f, weight = 500, family = family)
        else -> B.el(id, t, x, y, w, h, color = text, fs = 0.8f, weight = 500, family = family)
    }

    /** Small set of offline edits so refinement works without a model. */
    fun refine(current: WidgetDesign, prompt: String): Result {
        val p = prompt.lowercase()
        val notes = ArrayList<String>()
        var d = current
        val acc = colors.entries.firstOrNull { p.contains(it.key) }?.value
        if (acc != null) d = d.copy(elements = d.elements.map { if (it.type in setOf(ElementType.ICON, ElementType.BATTERY_BAR, ElementType.STORAGE_BAR, ElementType.BATTERY_RING, ElementType.STORAGE_RING, ElementType.SHAPE)) it.copy(color = B.c(acc)) else it }) else Unit
        if (p.contains("transparent")) d = d.copy(background = d.background.copy(alpha = 0f), borderDp = 0f)
        if (p.contains("rounder") || p.contains("more round")) d = d.copy(cornerDp = d.cornerDp + 12f)
        if (p.contains("sharper") || p.contains("square")) d = d.copy(cornerDp = (d.cornerDp - 12f).coerceAtLeast(0f))
        if (p.contains("serif")) d = d.copy(elements = d.elements.map { it.copy(family = "serif") })
        if (p.contains("mono")) d = d.copy(elements = d.elements.map { it.copy(family = "mono") })
        if (p.contains("bigger") || p.contains("larger")) d = d.copy(elements = d.elements.map { it.copy(fontScale = (it.fontScale * 1.12f).coerceAtMost(1.2f)) })
        if (p.contains("smaller")) d = d.copy(elements = d.elements.map { it.copy(fontScale = it.fontScale * 0.9f) })
        if (p.contains("dark")) d = d.copy(background = Background("solid", listOf(B.c(0xFF101014))), elements = d.elements.map { if (it.type == ElementType.TEXT || it.type == ElementType.CLOCK || it.type == ElementType.DATE) it.copy(color = B.c(0xFFFFFFFF)) else it })
        if (d == current) notes += "Offline mode only understands simple edits (colour names, transparent, rounder/sharper, serif/mono, bigger/smaller, dark). Connect an AI provider in Settings for free-form edits."
        return Result(com.aura.widgets.core.model.DesignValidator.sanitize(d), notes)
    }
}
