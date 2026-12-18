package com.aura.widgets.core.templates

import com.aura.widgets.core.model.Background
import com.aura.widgets.core.model.ClickAction
import com.aura.widgets.core.model.ColorRef
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign

/** Shared element builders. */
object B {
    fun c(argb: Long) = ColorRef(argb)
    fun tok(t: String, fallback: Long = 0xFFFFFFFF) = ColorRef(fallback, t)

    fun el(
        id: String, type: ElementType, x: Float, y: Float, w: Float, h: Float,
        color: ColorRef = c(0xFFFFFFFF), fs: Float = 0.7f, weight: Int = 400, align: String = "start",
        family: String = "sans", text: String = "", color2: ColorRef = c(0x33FFFFFF), caps: Boolean = false,
        ls: Float = 0f, shape: String = "rect", radius: Float = 0f, format: String = "",
        action: ClickAction = ClickAction(), alpha: Float = 1f, name: String = "", tz: String = "",
    ) = Element(
        id = id, type = type, name = name, x = x, y = y, w = w, h = h, text = text, fontScale = fs,
        color = color, color2 = color2, weight = weight, family = family, align = align, caps = caps,
        letterSpacing = ls, shape = shape, radiusDp = radius, format = format, action = action, alpha = alpha, tz = tz,
    )

    fun solid(argb: Long, alpha: Float = 1f) = Background("solid", listOf(c(argb)), alpha = alpha)
    fun grad(a: ColorRef, b: ColorRef, angle: Int = 135, alpha: Float = 1f) = Background("gradient", listOf(a, b), angle, alpha)

    fun settings(action: String) = ClickAction("settings", action)
}

object Templates {
    private const val PANEL_INTERNET = "android.settings.panel.action.INTERNET_CONNECTIVITY"
    private const val PANEL_VOLUME = "android.settings.panel.action.VOLUME"

    private val minimalClock = WidgetDesign(
        id = "tpl_minimal_clock", name = "Minimal Clock", category = "Clocks", style = "Minimal",
        widthDp = 160, heightDp = 160,
        background = B.solid(0xFF101114), cornerDp = 28f, paddingDp = 16f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0.3f, 1f, 0.38f, fs = 0.95f, weight = 200, family = "sans", align = "start"),
            B.el("d", ElementType.DATE, 0f, 0.7f, 1f, 0.12f, color = B.c(0xB3FFFFFF), fs = 0.8f, weight = 500),
            B.el("b", ElementType.BATTERY_PERCENT, 0f, 0f, 0.5f, 0.12f, color = B.c(0x99FFFFFF), fs = 0.8f, weight = 500),
        ),
    )

    private val materialYou = WidgetDesign(
        id = "tpl_material_you", name = "Material You Clock", category = "Clocks", style = "Material You",
        widthDp = 160, heightDp = 160,
        background = Background("solid", listOf(B.tok("container", 0xFF3A3A4A))), cornerDp = 36f, paddingDp = 18f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0.18f, 1f, 0.4f, color = B.tok("onSurface"), fs = 0.95f, weight = 400, align = "center"),
            B.el("d", ElementType.DATE, 0f, 0.6f, 1f, 0.12f, color = B.tok("accent", 0xFFB9A8FF), fs = 0.85f, weight = 600, align = "center"),
            B.el("bar", ElementType.BATTERY_BAR, 0.15f, 0.84f, 0.7f, 0.07f, color = B.tok("accent", 0xFFB9A8FF), color2 = B.c(0x33FFFFFF)),
        ),
    )

    private val nothingMono = WidgetDesign(
        id = "tpl_nothing_mono", name = "Dot Mono", category = "Clocks", style = "Nothing",
        widthDp = 160, heightDp = 160,
        background = B.solid(0xFF000000), cornerDp = 32f, borderDp = 1f, border = B.c(0x44FFFFFF), paddingDp = 16f,
        elements = listOf(
            B.el("dot", ElementType.SHAPE, 0.88f, 0f, 0.12f, 0.12f, color = B.c(0xFFFF2B2B), shape = "circle"),
            B.el("c", ElementType.CLOCK, 0f, 0.28f, 1f, 0.34f, fs = 0.9f, weight = 400, family = "mono", format = "HH:mm"),
            B.el("d", ElementType.DATE, 0f, 0.66f, 1f, 0.1f, color = B.c(0xCCFFFFFF), fs = 0.85f, family = "mono", format = "EEE dd MMM"),
            B.el("b", ElementType.BATTERY_PERCENT, 0f, 0f, 0.6f, 0.1f, color = B.c(0xFFFFFFFF), fs = 0.85f, family = "mono"),
            B.el("n", ElementType.NETWORK, 0f, 0.9f, 1f, 0.1f, color = B.c(0x99FFFFFF), fs = 0.8f, family = "mono"),
        ),
    )

    private val glassDash = WidgetDesign(
        id = "tpl_glass_dash", name = "Glass Dashboard", category = "Device information", style = "Glass",
        widthDp = 320, heightDp = 140,
        background = B.grad(B.c(0x66FFFFFF), B.c(0x22FFFFFF), 135, 1f), cornerDp = 30f, borderDp = 1f, border = B.c(0x55FFFFFF), paddingDp = 16f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0.08f, 0.5f, 0.55f, fs = 0.9f, weight = 300),
            B.el("d", ElementType.DATE, 0f, 0.66f, 0.5f, 0.2f, color = B.c(0xCCFFFFFF), fs = 0.75f, weight = 500),
            B.el("ring", ElementType.BATTERY_RING, 0.55f, 0.05f, 0.2f, 0.7f, color = B.c(0xFFB7F7D2), color2 = B.c(0x33FFFFFF), fs = 0.55f, weight = 600, text = ""),
            B.el("n", ElementType.NETWORK, 0.78f, 0.1f, 0.22f, 0.2f, color = B.c(0xFFFFFFFF), fs = 0.7f, weight = 600, align = "end", action = B.settings(PANEL_INTERNET)),
            B.el("s", ElementType.STORAGE_TEXT, 0.55f, 0.8f, 0.45f, 0.18f, color = B.c(0xCCFFFFFF), fs = 0.7f, align = "end"),
        ),
    ).copy(action = ClickAction("open_aura"))

    private val gradientWide = WidgetDesign(
        id = "tpl_gradient_wide", name = "Aurora Strip", category = "Clocks", style = "Gradient",
        widthDp = 320, heightDp = 70,
        background = B.grad(B.c(0xFF6C4CFF), B.c(0xFF1FD1C4), 100), cornerDp = 26f, paddingDp = 12f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0f, 0.3f, 1f, fs = 0.85f, weight = 600),
            B.el("d", ElementType.DATE, 0.3f, 0.1f, 0.45f, 0.38f, fs = 0.75f, weight = 600, color = B.c(0xFFFFFFFF)),
            B.el("n", ElementType.NETWORK, 0.3f, 0.52f, 0.45f, 0.36f, fs = 0.7f, color = B.c(0xCCFFFFFF)),
            B.el("b", ElementType.BATTERY_PERCENT, 0.75f, 0f, 0.25f, 1f, fs = 0.6f, weight = 700, align = "end"),
        ),
    )

    private val editorial = WidgetDesign(
        id = "tpl_editorial", name = "Editorial Date", category = "Calendar", style = "Editorial",
        widthDp = 160, heightDp = 160,
        background = B.solid(0xFFF4EFE6), cornerDp = 8f, paddingDp = 16f,
        elements = listOf(
            B.el("m", ElementType.DATE, 0f, 0f, 1f, 0.1f, color = B.c(0xFF8A2B1D), fs = 0.8f, weight = 700, caps = true, ls = 0.2f, format = "MMMM"),
            B.el("day", ElementType.DATE, 0f, 0.1f, 1f, 0.6f, color = B.c(0xFF1B1B1B), fs = 1.0f, weight = 400, family = "serif", format = "d"),
            B.el("line", ElementType.SHAPE, 0f, 0.74f, 1f, 0.012f, color = B.c(0xFF1B1B1B)),
            B.el("wd", ElementType.DATE, 0f, 0.8f, 1f, 0.12f, color = B.c(0xFF1B1B1B), fs = 0.85f, family = "serif", weight = 400, format = "EEEE"),
        ),
    )

    private val highContrast = WidgetDesign(
        id = "tpl_high_contrast", name = "High Contrast", category = "Clocks", style = "High contrast",
        widthDp = 160, heightDp = 160,
        background = B.solid(0xFF000000), cornerDp = 20f, borderDp = 3f, border = B.c(0xFFFFE600), paddingDp = 14f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0.1f, 1f, 0.5f, color = B.c(0xFFFFE600), fs = 0.95f, weight = 900, family = "condensed", align = "center"),
            B.el("d", ElementType.DATE, 0f, 0.62f, 1f, 0.14f, fs = 0.85f, weight = 800, align = "center"),
            B.el("b", ElementType.BATTERY_PERCENT, 0f, 0.8f, 1f, 0.14f, color = B.c(0xFFFFFFFF), fs = 0.85f, weight = 800, align = "center"),
        ),
    )

    private val pastel = WidgetDesign(
        id = "tpl_soft_pastel", name = "Soft Pastel", category = "Clocks", style = "Soft pastel",
        widthDp = 160, heightDp = 160,
        background = B.grad(B.c(0xFFFFD6E8), B.c(0xFFD6E4FF), 160), cornerDp = 44f, paddingDp = 18f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0.2f, 1f, 0.35f, color = B.c(0xFF3B2F4A), fs = 0.95f, weight = 500, align = "center", family = "sans"),
            B.el("d", ElementType.DATE, 0f, 0.58f, 1f, 0.12f, color = B.c(0xFF6A5A7E), fs = 0.85f, weight = 500, align = "center"),
            B.el("bar", ElementType.BATTERY_BAR, 0.2f, 0.82f, 0.6f, 0.08f, color = B.c(0xFF8E6FD1), color2 = B.c(0x44FFFFFF)),
        ),
    )

    private val deviceInfo = WidgetDesign(
        id = "tpl_device_info", name = "Device Card", category = "Device information", style = "Digital dashboard",
        widthDp = 320, heightDp = 150,
        background = B.solid(0xFF0E1A24), cornerDp = 24f, borderDp = 1f, border = B.c(0x3322D3EE), paddingDp = 16f,
        elements = listOf(
            B.el("m", ElementType.DEVICE_MODEL, 0f, 0f, 0.7f, 0.2f, fs = 0.8f, weight = 700),
            B.el("v", ElementType.ANDROID_VERSION, 0f, 0.2f, 0.7f, 0.14f, color = B.c(0xFF22D3EE), fs = 0.8f, weight = 500),
            B.el("sl", ElementType.TEXT, 0f, 0.46f, 0.3f, 0.13f, color = B.c(0x99FFFFFF), fs = 0.8f, text = "Storage"),
            B.el("sb", ElementType.STORAGE_BAR, 0.3f, 0.5f, 0.7f, 0.07f, color = B.c(0xFF22D3EE), color2 = B.c(0x22FFFFFF)),
            B.el("rl", ElementType.TEXT, 0f, 0.66f, 0.3f, 0.13f, color = B.c(0x99FFFFFF), fs = 0.8f, text = "Memory"),
            B.el("rt", ElementType.RAM_TEXT, 0.3f, 0.66f, 0.7f, 0.13f, fs = 0.8f, weight = 500, align = "end"),
            B.el("ul", ElementType.TEXT, 0f, 0.86f, 0.3f, 0.13f, color = B.c(0x99FFFFFF), fs = 0.8f, text = "Uptime"),
            B.el("ut", ElementType.UPTIME, 0.3f, 0.86f, 0.7f, 0.13f, fs = 0.8f, weight = 500, align = "end"),
            B.el("ring", ElementType.BATTERY_RING, 0.78f, 0f, 0.22f, 0.4f, color = B.c(0xFF22D3EE), color2 = B.c(0x22FFFFFF), fs = 0.5f, weight = 600),
        ),
    )

    private val dataViz = WidgetDesign(
        id = "tpl_data_rings", name = "System Rings", category = "Device information", style = "Data visualization",
        widthDp = 320, heightDp = 320,
        background = B.grad(B.c(0xFF16131F), B.c(0xFF0B1B2B), 150), cornerDp = 36f, paddingDp = 18f,
        elements = listOf(
            B.el("c", ElementType.CLOCK, 0f, 0f, 0.55f, 0.2f, fs = 0.9f, weight = 300),
            B.el("d", ElementType.DATE, 0f, 0.2f, 0.55f, 0.07f, color = B.c(0xAAFFFFFF), fs = 0.85f, weight = 500),
            B.el("r1", ElementType.BATTERY_RING, 0f, 0.33f, 0.46f, 0.3f, color = B.c(0xFF7CF29C), fs = 0.5f, weight = 600),
            B.el("l1", ElementType.TEXT, 0f, 0.65f, 0.46f, 0.06f, color = B.c(0xAAFFFFFF), fs = 0.85f, align = "center", text = "Battery"),
            B.el("r2", ElementType.STORAGE_RING, 0.54f, 0.33f, 0.46f, 0.3f, color = B.c(0xFF7C9CFF), fs = 0.5f, weight = 600),
            B.el("l2", ElementType.TEXT, 0.54f, 0.65f, 0.46f, 0.06f, color = B.c(0xAAFFFFFF), fs = 0.85f, align = "center", text = "Storage"),
            B.el("n", ElementType.NETWORK, 0f, 0.8f, 0.5f, 0.07f, fs = 0.85f, weight = 600, action = B.settings(PANEL_INTERNET)),
            B.el("rm", ElementType.RAM_TEXT, 0f, 0.89f, 0.5f, 0.07f, color = B.c(0xAAFFFFFF), fs = 0.85f),
            B.el("up", ElementType.UPTIME, 0.5f, 0.89f, 0.5f, 0.07f, color = B.c(0xAAFFFFFF), fs = 0.85f, align = "end"),
        ),
    )

    private val systemRow = WidgetDesign(
        id = "tpl_system_row", name = "Quick Controls", category = "System settings", style = "Premium dark",
        widthDp = 320, heightDp = 70,
        background = B.grad(B.c(0xFF1C1C24), B.c(0xFF111116), 120), cornerDp = 30f, borderDp = 1f, border = B.c(0x22FFFFFF), paddingDp = 10f,
        elements = listOf(
            B.el("i1", ElementType.ICON, 0.02f, 0.1f, 0.18f, 0.8f, text = "wifi", action = B.settings(PANEL_INTERNET)),
            B.el("i2", ElementType.ICON, 0.26f, 0.1f, 0.18f, 0.8f, text = "bluetooth", action = B.settings("android.settings.BLUETOOTH_SETTINGS")),
            B.el("i3", ElementType.ICON, 0.5f, 0.1f, 0.18f, 0.8f, text = "brightness", action = B.settings("android.settings.DISPLAY_SETTINGS")),
            B.el("i4", ElementType.ICON, 0.74f, 0.1f, 0.18f, 0.8f, text = "volume", action = B.settings(PANEL_VOLUME)),
        ),
    )

    private val appDock = WidgetDesign(
        id = "tpl_app_dock", name = "App Dock", category = "Installed applications", style = "Glass",
        widthDp = 320, heightDp = 80,
        background = B.grad(B.c(0x55FFFFFF), B.c(0x22FFFFFF), 120), cornerDp = 32f, borderDp = 1f, border = B.c(0x44FFFFFF), paddingDp = 10f,
        elements = (0 until 4).map { i ->
            B.el("a$i", ElementType.APP_ICON, 0.02f + i * 0.25f, 0f, 0.21f, 1f, radius = 14f)
        },
    )

    private val appGrid = WidgetDesign(
        id = "tpl_app_grid", name = "App Grid", category = "Installed applications", style = "Premium dark",
        widthDp = 320, heightDp = 320,
        background = B.solid(0xFF14141A), cornerDp = 36f, paddingDp = 16f,
        elements = (0 until 16).map { i ->
            B.el("a$i", ElementType.APP_ICON, (i % 4) * 0.25f + 0.02f, (i / 4) * 0.25f + 0.02f, 0.21f, 0.21f, radius = 16f)
        },
    )

    private val weatherCard = WidgetDesign(
        id = "tpl_weather_card", name = "Weather Card", category = "Weather", style = "Material You",
        widthDp = 320, heightDp = 150,
        background = Background("solid", listOf(B.tok("container", 0xFF2D3A55))), cornerDp = 32f, paddingDp = 18f,
        action = ClickAction("refresh"),
        elements = listOf(
            B.el("t", ElementType.WEATHER_TEMP, 0f, 0.05f, 0.45f, 0.5f, color = B.tok("onSurface"), fs = 0.95f, weight = 300),
            B.el("c", ElementType.WEATHER_CONDITION, 0f, 0.58f, 0.6f, 0.16f, color = B.tok("accent", 0xFFB9A8FF), fs = 0.8f, weight = 600),
            B.el("p", ElementType.WEATHER_PLACE, 0.55f, 0.05f, 0.45f, 0.16f, color = B.tok("muted"), fs = 0.8f, align = "end"),
            B.el("f", ElementType.WEATHER_FORECAST, 0f, 0.82f, 1f, 0.15f, color = B.tok("muted"), fs = 0.75f),
            B.el("d", ElementType.WEATHER_DETAIL, 0.4f, 0.58f, 0.6f, 0.16f, color = B.tok("onSurface"), fs = 0.7f, align = "end"),
        ),
    )

    private val weatherDot = WidgetDesign(
        id = "tpl_weather_dot", name = "Dot Weather", category = "Weather", style = "Nothing",
        widthDp = 160, heightDp = 160,
        background = B.solid(0xFF000000), cornerDp = 32f, borderDp = 1f, border = B.c(0x44FFFFFF), paddingDp = 16f,
        action = ClickAction("refresh"),
        elements = listOf(
            B.el("dot", ElementType.SHAPE, 0.88f, 0f, 0.12f, 0.12f, color = B.c(0xFFFF2B2B), shape = "circle"),
            B.el("t", ElementType.WEATHER_TEMP, 0f, 0.2f, 1f, 0.42f, fs = 0.95f, weight = 400, family = "mono"),
            B.el("c", ElementType.WEATHER_CONDITION, 0f, 0.66f, 1f, 0.12f, color = B.c(0xCCFFFFFF), fs = 0.8f, family = "mono"),
            B.el("p", ElementType.WEATHER_PLACE, 0f, 0.84f, 1f, 0.1f, color = B.c(0x88FFFFFF), fs = 0.8f, family = "mono"),
        ),
    )


    private val mediaPlayer = WidgetDesign(
        id = "tpl_media_player", name = "Now Playing", category = "Media controls", style = "Material You",
        widthDp = 320, heightDp = 160,
        background = Background("solid", listOf(B.tok("container", 0xFF22232B))), cornerDp = 32f, paddingDp = 14f,
        elements = listOf(
            B.el("art", ElementType.MEDIA_ART, 0f, 0f, 0.3f, 1f, radius = 14f),
            B.el("t", ElementType.MEDIA_TITLE, 0.34f, 0.05f, 0.66f, 0.2f, fs = 0.75f, weight = 600),
            B.el("a", ElementType.MEDIA_ARTIST, 0.34f, 0.27f, 0.66f, 0.14f, color = B.c(0xB3FFFFFF), fs = 0.75f),
            B.el("prev", ElementType.ICON, 0.4f, 0.62f, 0.14f, 0.28f, text = "prev", action = ClickAction("media", "prev")),
            B.el("pp", ElementType.ICON, 0.58f, 0.58f, 0.16f, 0.36f, text = "play", action = ClickAction("media", "play_pause")),
            B.el("next", ElementType.ICON, 0.78f, 0.62f, 0.14f, 0.28f, text = "next", action = ClickAction("media", "next")),
        ),
    )

    private val todoCard = WidgetDesign(
        id = "tpl_todo", name = "To-do List", category = "Productivity", style = "Minimal",
        widthDp = 200, heightDp = 200,
        background = B.solid(0xFF14161A), cornerDp = 28f, paddingDp = 16f,
        elements = listOf(
            B.el("h", ElementType.TEXT, 0f, 0f, 1f, 0.14f, text = "To-do", weight = 700, fs = 0.8f, caps = true, ls = 0.1f, color = B.c(0x99FFFFFF)),
            B.el("l", ElementType.TODO, 0f, 0.2f, 1f, 0.8f, fs = 0.55f, color = B.c(0xFFFFFFFF),
                text = "[ ] Plan the week\n[ ] Review pull requests\n[x] Drink water\n[ ] Call home"),
        ),
    )

    private val noteCard = WidgetDesign(
        id = "tpl_note", name = "Sticky Note", category = "Notes", style = "Pastel",
        widthDp = 160, heightDp = 160,
        background = B.solid(0xFFFFE9A8), cornerDp = 18f, paddingDp = 14f,
        elements = listOf(
            B.el("n", ElementType.NOTE, 0f, 0f, 1f, 1f, fs = 0.6f, color = B.c(0xFF3B3320), family = "cursive",
                text = "Edit this note\nin Widget Studio"),
        ),
    )

    private val countdown = WidgetDesign(
        id = "tpl_countdown", name = "Countdown", category = "Reminders", style = "Futuristic",
        widthDp = 160, heightDp = 160,
        background = B.grad(B.c(0xFF0B1026), B.c(0xFF1B2A5C)), cornerDp = 30f, paddingDp = 16f,
        borderDp = 1f, border = B.c(0x5500E5FF),
        elements = listOf(
            B.el("h", ElementType.TEXT, 0f, 0f, 1f, 0.12f, text = "Countdown", caps = true, ls = 0.15f, fs = 0.7f, color = B.c(0xFF00E5FF)),
            B.el("d", ElementType.COUNTDOWN, 0f, 0.3f, 1f, 0.36f, text = "2027-05-10", fs = 0.8f, weight = 300, family = "condensed", color = B.c(0xFFFFFFFF)),
            B.el("e", ElementType.TEXT, 0f, 0.72f, 1f, 0.12f, text = "Edit date in Studio", fs = 0.7f, color = B.c(0x88FFFFFF)),
        ),
    )

    private val agenda = WidgetDesign(
        id = "tpl_agenda", name = "Agenda", category = "Calendar", style = "Premium Dark",
        widthDp = 240, heightDp = 160,
        background = B.grad(B.c(0xFF16130F), B.c(0xFF2A2318)), cornerDp = 28f, paddingDp = 16f,
        borderDp = 1f, border = B.c(0x44D4AF37),
        elements = listOf(
            B.el("d", ElementType.DATE, 0f, 0f, 1f, 0.16f, format = "EEEE, d MMM", color = B.c(0xFFD4AF37), fs = 0.8f, family = "serif", weight = 600),
            B.el("l", ElementType.CALENDAR_AGENDA, 0f, 0.24f, 1f, 0.76f, fs = 0.55f, color = B.c(0xFFF2E9D0), action = ClickAction("app", "com.google.android.calendar")),
        ),
    )

    private val worldClock = WidgetDesign(
        id = "tpl_world_clock", name = "World Clock", category = "Clocks", style = "Neumorphic",
        widthDp = 320, heightDp = 100,
        background = B.solid(0xFFE3E7EE), cornerDp = 28f, paddingDp = 14f,
        action = ClickAction("clock", "alarms"),
        elements = listOf(
            B.el("l1", ElementType.TEXT, 0f, 0f, 0.32f, 0.25f, text = "Chennai", color = B.c(0xFF5A6070), fs = 0.7f),
            B.el("c1", ElementType.CLOCK, 0f, 0.3f, 0.32f, 0.5f, color = B.c(0xFF2B3040), fs = 0.8f, weight = 600, format = "HH:mm"),
            B.el("l2", ElementType.TEXT, 0.34f, 0f, 0.32f, 0.25f, text = "London", color = B.c(0xFF5A6070), fs = 0.7f, align = "center"),
            B.el("c2", ElementType.CLOCK, 0.34f, 0.3f, 0.32f, 0.5f, color = B.c(0xFF2B3040), fs = 0.8f, weight = 600, format = "HH:mm", align = "center", tz = "Europe/London"),
            B.el("l3", ElementType.TEXT, 0.68f, 0f, 0.32f, 0.25f, text = "New York", color = B.c(0xFF5A6070), fs = 0.7f, align = "end"),
            B.el("c3", ElementType.CLOCK, 0.68f, 0.3f, 0.32f, 0.5f, color = B.c(0xFF2B3040), fs = 0.8f, weight = 600, format = "HH:mm", align = "end", tz = "America/New_York"),
        ),
    )

    private val quickTools = WidgetDesign(
        id = "tpl_quick_tools", name = "Quick Tools", category = "Calculator", style = "Futuristic",
        widthDp = 320, heightDp = 80,
        background = B.solid(0xFF0E1116), cornerDp = 28f, paddingDp = 12f, borderDp = 1f, border = B.c(0x3300E5FF),
        elements = listOf(
            B.el("calc", ElementType.ICON, 0.02f, 0.05f, 0.2f, 0.9f, text = "calculator", color = B.c(0xFF00E5FF), action = ClickAction("calculator")),
            B.el("alarm", ElementType.ICON, 0.28f, 0.05f, 0.2f, 0.9f, text = "clock", color = B.c(0xFF00E5FF), action = ClickAction("clock", "alarms")),
            B.el("timer", ElementType.ICON, 0.54f, 0.05f, 0.2f, 0.9f, text = "moon", color = B.c(0xFF00E5FF), action = ClickAction("clock", "timers")),
            B.el("set", ElementType.ICON, 0.8f, 0.05f, 0.2f, 0.9f, text = "settings", color = B.c(0xFF00E5FF), action = ClickAction("open_aura")),
        ),
    )


    private fun tile(id: String, name: String, cat: String, style: String, icon: String, label: String, action: ClickAction,
                     bg: Background, fg: Long, accent: Long, corner: Float = 28f, family: String = "sans", live: ElementType? = null) = WidgetDesign(
        id = id, name = name, category = cat, style = style, widthDp = 160, heightDp = 160,
        background = bg, cornerDp = corner, paddingDp = 16f, action = action,
        elements = listOf(
            B.el("i", ElementType.ICON, 0f, 0.05f, 0.4f, 0.4f, text = icon, color = B.c(accent)),
            B.el("l", ElementType.TEXT, 0f, 0.62f, 1f, 0.16f, text = label, color = B.c(fg), fs = 0.75f, weight = 600, family = family),
            if (live != null) B.el("v", live, 0f, 0.8f, 1f, 0.13f, color = B.c(fg and 0x00FFFFFF or 0x99000000), fs = 0.7f, family = family)
            else B.el("v", ElementType.BATTERY_PERCENT, 0.6f, 0.05f, 0.4f, 0.14f, color = B.c(fg and 0x00FFFFFF or 0x99000000), fs = 0.7f, align = "end", family = family),
        ),
    )

    private val wifiTile = tile("tpl_wifi", "Wi-Fi Tile", "Wi-Fi", "Cyberpunk", "wifi", "Wi-Fi", B.settings(PANEL_INTERNET),
        B.grad(B.c(0xFF1A0033), B.c(0xFF3D0066)), 0xFFFFFFFF, 0xFFFF2BD6, live = ElementType.NETWORK)
    private val btTile = tile("tpl_bluetooth", "Bluetooth Tile", "Bluetooth", "Neon", "bluetooth", "Bluetooth", B.settings("android.settings.BLUETOOTH_SETTINGS"),
        B.solid(0xFF05080F), 0xFFFFFFFF, 0xFF2D7BFF, family = "mono", live = ElementType.DEVICE_MODEL)
    private val volTile = tile("tpl_volume", "Volume Tile", "Volume", "Retro", "volume", "Volume", B.settings(PANEL_VOLUME),
        B.solid(0xFFF2E4C4), 0xFF3B2A14, 0xFFC4572B, corner = 14f, family = "serif", live = ElementType.DEVICE_MODEL)
    private val brightTile = tile("tpl_brightness", "Brightness Tile", "Brightness", "Sunset", "brightness", "Display", B.settings("android.settings.DISPLAY_SETTINGS"),
        B.grad(B.c(0xFFFF8A3D), B.c(0xFFB3205F), 160), 0xFFFFFFFF, 0xFFFFF3C4, live = ElementType.BATTERY_STATUS)
    private val netTile = tile("tpl_network", "Network Status", "Network", "Terminal", "airplane", "Network", B.settings("android.settings.WIRELESS_SETTINGS"),
        B.solid(0xFF0A0F0A), 0xFF9CFF9C, 0xFF3DFF3D, corner = 8f, family = "mono", live = ElementType.NETWORK)
    private val batteryTile = tile("tpl_battery_tile", "Battery Tile", "Battery", "Paper", "battery", "Battery", B.settings("android.settings.BATTERY_SAVER_SETTINGS"),
        B.solid(0xFFFAF7F0), 0xFF222222, 0xFF2E7D32, corner = 20f, family = "serif", live = ElementType.BATTERY_STATUS)
    private val storageTile = tile("tpl_storage_tile", "Storage Tile", "Storage", "Aurora", "storage", "Storage", B.settings("android.settings.INTERNAL_STORAGE_SETTINGS"),
        B.grad(B.c(0xFF0F2027), B.c(0xFF2C5364), 140), 0xFFFFFFFF, 0xFF7FFFD4, live = ElementType.STORAGE_TEXT)
    private val habit = WidgetDesign(
        id = "tpl_habits", name = "Habit Tracker", category = "Productivity", style = "Brutalist",
        widthDp = 200, heightDp = 200, background = B.solid(0xFFFFE14D), cornerDp = 6f, borderDp = 3f, border = B.c(0xFF000000), paddingDp = 14f,
        elements = listOf(
            B.el("h", ElementType.TEXT, 0f, 0f, 1f, 0.14f, text = "TODAY", color = B.c(0xFF000000), weight = 900, family = "condensed", fs = 0.85f),
            B.el("l", ElementType.TODO, 0f, 0.2f, 1f, 0.8f, color = B.c(0xFF000000), color2 = B.c(0x55000000), fs = 0.55f, weight = 700, family = "condensed",
                text = "[ ] Workout\n[ ] Read 20 min\n[ ] Study DevOps\n[ ] Sleep by 11"),
        ),
    )
    private val stopwatch = WidgetDesign(
        id = "tpl_timer_shortcut", name = "Timer and Stopwatch", category = "Reminders", style = "Soft glass",
        widthDp = 160, heightDp = 160, background = B.grad(B.c(0x66FFFFFF), B.c(0x22FFFFFF)), cornerDp = 36f, borderDp = 1f, border = B.c(0x55FFFFFF), paddingDp = 16f,
        elements = listOf(
            B.el("i", ElementType.ICON, 0.3f, 0.05f, 0.4f, 0.4f, text = "clock", action = ClickAction("clock", "timers")),
            B.el("l", ElementType.TEXT, 0f, 0.58f, 1f, 0.16f, text = "Timer", align = "center", weight = 600, action = ClickAction("clock", "timers")),
            B.el("a", ElementType.TEXT, 0f, 0.78f, 1f, 0.14f, text = "Alarms", align = "center", color = B.c(0xB3FFFFFF), fs = 0.7f, action = ClickAction("clock", "alarms")),
        ),
    )

    val all: List<WidgetDesign> = listOf(
        wifiTile, btTile, volTile, brightTile, netTile, batteryTile, storageTile, habit, stopwatch,
        mediaPlayer, todoCard, noteCard, countdown, agenda, worldClock, quickTools,
        weatherCard, weatherDot,
        minimalClock, materialYou, nothingMono, glassDash, gradientWide, editorial, highContrast,
        pastel, deviceInfo, dataViz, systemRow, appDock, appGrid,
    )

    fun byId(id: String): WidgetDesign? = all.firstOrNull { it.id == id }
    val categories: List<String> get() = all.map { it.category }.distinct()
}
