package com.aura.widgets.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Colour that is either a fixed ARGB value or a dynamic (Material You) token resolved at render time. */
@Serializable
data class ColorRef(val argb: Long = 0xFFFFFFFF, val token: String = "") {
    companion object {
        fun of(argb: Long) = ColorRef(argb)
        fun token(t: String, fallback: Long = 0xFFFFFFFF) = ColorRef(fallback, t)
    }
}

@Serializable
enum class ElementType {
    TEXT, CLOCK, DATE, BATTERY_PERCENT, BATTERY_STATUS, BATTERY_BAR, BATTERY_RING,
    STORAGE_TEXT, STORAGE_BAR, STORAGE_RING, NETWORK, DEVICE_MODEL, ANDROID_VERSION,
    RAM_TEXT, UPTIME, CPU_ABI, ICON, APP_ICON, SHAPE,
    WEATHER_TEMP, WEATHER_CONDITION, WEATHER_DETAIL, WEATHER_FORECAST, WEATHER_PLACE,
    NOTE, COUNTDOWN, TODO, CALENDAR_NEXT, CALENDAR_AGENDA, MEDIA_TITLE, MEDIA_ARTIST, MEDIA_ART
}

@Serializable
data class ClickAction(
    /** none | open_aura | app | settings | url | refresh | todo | clock | calculator | media */
    val kind: String = "none",
    val target: String = "",
)

@Serializable
data class Background(
    /** solid | gradient | image */
    val kind: String = "solid",
    val colors: List<ColorRef> = listOf(ColorRef(0xFF121212)),
    val angle: Int = 135,
    val alpha: Float = 1f,
    /** File name inside the app's private bg/ directory when kind == image. */
    val imageFile: String = "",
    val overlay: ColorRef = ColorRef(0x00000000),
)

@Serializable
data class Element(
    val id: String,
    val type: ElementType = ElementType.TEXT,
    val name: String = "",
    // Geometry as fractions (0..1) of the padded content area.
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0.5f,
    val h: Float = 0.2f,
    /** TEXT: literal text. ICON: icon key. APP_ICON: package name. */
    val text: String = "",
    /** Font size as a fraction of the element height. */
    val fontScale: Float = 0.7f,
    val color: ColorRef = ColorRef(0xFFFFFFFF),
    val color2: ColorRef = ColorRef(0x33FFFFFF),
    val weight: Int = 400,
    val italic: Boolean = false,
    /** sans | serif | mono | condensed | cursive */
    val family: String = "sans",
    /** start | center | end */
    val align: String = "start",
    val caps: Boolean = false,
    val letterSpacing: Float = 0f,
    /** Date/time pattern for CLOCK / DATE; blank = automatic. */
    val format: String = "",
    /** Time zone id for CLOCK / DATE (world clocks); blank = device zone. */
    val tz: String = "",
    /** SHAPE: rect | circle. */
    val shape: String = "rect",
    val radiusDp: Float = 0f,
    val alpha: Float = 1f,
    val visible: Boolean = true,
    val group: String = "",
    val action: ClickAction = ClickAction(),
)

@Serializable
data class WidgetDesign(
    val id: String,
    val name: String = "Untitled",
    val category: String = "Custom",
    val style: String = "Minimal",
    val widthDp: Int = 160,
    val heightDp: Int = 160,
    val background: Background = Background(),
    val cornerDp: Float = 24f,
    val borderDp: Float = 0f,
    val border: ColorRef = ColorRef(0x33FFFFFF),
    val paddingDp: Float = 12f,
    val action: ClickAction = ClickAction(kind = "open_aura"),
    val elements: List<Element> = emptyList(),
    val schemaVersion: Int = 1,
)

object DesignJson {
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    fun encode(d: WidgetDesign): String = json.encodeToString(WidgetDesign.serializer(), d)
    fun decode(s: String): WidgetDesign = json.decodeFromString(WidgetDesign.serializer(), s)
}

/** Clamps untrusted designs (AI output, imported backups) into renderable bounds. */
object DesignValidator {
    const val MAX_ELEMENTS = 40
    private val families = setOf("sans", "serif", "mono", "condensed", "cursive")
    private val aligns = setOf("start", "center", "end")
    private val bgKinds = setOf("solid", "gradient", "image")
    private val actionKinds = setOf("none", "open_aura", "app", "settings", "url", "refresh", "todo", "clock", "calculator", "media")

    fun sanitize(d: WidgetDesign): WidgetDesign {
        val seen = HashSet<String>()
        val els = d.elements.take(MAX_ELEMENTS).mapIndexed { i, e ->
            var id = e.id.ifBlank { "e$i" }
            while (!seen.add(id)) id += "_"
            e.copy(
                id = id,
                name = e.name.take(40),
                x = e.x.coerceIn(-0.5f, 1.5f),
                y = e.y.coerceIn(-0.5f, 1.5f),
                w = e.w.coerceIn(0.01f, 2f),
                h = e.h.coerceIn(0.01f, 2f),
                text = e.text.take(if (e.type == ElementType.TODO || e.type == ElementType.NOTE) 600 else 200),
                fontScale = e.fontScale.coerceIn(0.1f, 1.2f),
                weight = e.weight.coerceIn(100, 900),
                family = if (e.family in families) e.family else "sans",
                align = if (e.align in aligns) e.align else "start",
                letterSpacing = e.letterSpacing.coerceIn(-0.1f, 1f),
                radiusDp = e.radiusDp.coerceIn(0f, 200f),
                alpha = e.alpha.coerceIn(0f, 1f),
                format = e.format.take(30),
                tz = if (e.tz in java.util.TimeZone.getAvailableIDs()) e.tz else "",
                action = sanitizeAction(e.action),
            )
        }
        val bg = d.background.copy(
            kind = if (d.background.kind in bgKinds) d.background.kind else "solid",
            colors = d.background.colors.take(4).ifEmpty { listOf(ColorRef(0xFF121212)) },
            angle = d.background.angle.coerceIn(0, 360),
            alpha = d.background.alpha.coerceIn(0f, 1f),
            imageFile = d.background.imageFile.filter { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }.take(80),
        )
        return d.copy(
            name = d.name.ifBlank { "Untitled" }.take(60),
            widthDp = d.widthDp.coerceIn(40, 600),
            heightDp = d.heightDp.coerceIn(40, 800),
            cornerDp = d.cornerDp.coerceIn(0f, 100f),
            borderDp = d.borderDp.coerceIn(0f, 12f),
            paddingDp = d.paddingDp.coerceIn(0f, 48f),
            background = bg,
            action = sanitizeAction(d.action),
            elements = els,
        )
    }

    private fun sanitizeAction(a: ClickAction): ClickAction {
        if (a.kind !in actionKinds) return ClickAction()
        if (a.kind == "url" && !(a.target.startsWith("https://") || a.target.startsWith("http://"))) return ClickAction()
        return a.copy(target = a.target.take(300))
    }
}
