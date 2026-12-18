package com.aura.widgets.core.templates

import com.aura.widgets.core.model.Background
import com.aura.widgets.core.model.ClickAction
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import kotlin.math.ceil

/** Builds launcher-style widgets (single shortcut, dock, grid, panels) from chosen apps. */
object AppWidgetFactory {
    data class App(val pkg: String, val label: String)

    fun build(id: String, name: String, apps: List<App>, showLabels: Boolean, dark: Boolean = true): WidgetDesign {
        val list = apps.take(16)
        require(list.isNotEmpty()) { "Choose at least one app" }
        val single = list.size == 1
        val cols = if (single) 1 else minOf(4, list.size)
        val rows = if (single) 1 else ceil(list.size / 4f).toInt()
        val cellH = if (showLabels) 92 else 76
        val w = if (single) 110 else 320
        val h = if (single) 110 else rows * cellH + 24
        val textColor = if (dark) B.c(0xFFFFFFFF) else B.c(0xFF1B1B1B)
        val els = ArrayList<Element>()
        list.forEachIndexed { i, a ->
            val cw = 1f / cols
            val ch = 1f / rows
            val x = (i % cols) * cw
            val y = (i / cols) * ch
            val iconH = if (showLabels) ch * 0.72f else ch
            els += B.el("a$i", ElementType.APP_ICON, x + cw * 0.06f, y + ch * 0.02f, cw * 0.88f, iconH, text = a.pkg, radius = 16f, action = ClickAction("app", a.pkg), name = a.label)
            if (showLabels) {
                els += B.el("l$i", ElementType.TEXT, x, y + ch * 0.76f, cw, ch * 0.2f, text = a.label, color = textColor, fs = 0.7f, weight = 500, align = "center", name = a.label)
            }
        }
        return WidgetDesign(
            id = id, name = name, category = "Installed applications", style = if (single) "Minimal" else "Glass",
            widthDp = w, heightDp = h,
            background = if (dark) Background("gradient", listOf(B.c(0xCC1E1E26), B.c(0xCC111116)), 120) else Background("solid", listOf(B.c(0xE6F7F5FB))),
            cornerDp = 32f, paddingDp = 10f, action = ClickAction("none"), elements = els,
        )
    }
}
