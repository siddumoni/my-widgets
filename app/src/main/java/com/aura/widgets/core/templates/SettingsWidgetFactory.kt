package com.aura.widgets.core.templates

import com.aura.widgets.core.model.Background
import com.aura.widgets.core.model.ClickAction
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.system.SettingEntry

object SettingsWidgetFactory {
    fun create(entry: SettingEntry, id: String): WidgetDesign = WidgetDesign(
        id = id, name = entry.title, category = "System settings", style = "Premium dark",
        widthDp = 110, heightDp = 110,
        background = Background("gradient", listOf(B.c(0xFF23232E), B.c(0xFF14141A)), 130),
        cornerDp = 30f, borderDp = 1f, border = B.c(0x22FFFFFF), paddingDp = 12f,
        action = ClickAction("settings", entry.action),
        elements = listOf(
            B.el("i", ElementType.ICON, 0.2f, 0.05f, 0.6f, 0.55f, text = entry.icon, color = B.tok("accent", 0xFFB9A8FF)),
            B.el("t", ElementType.TEXT, 0f, 0.68f, 1f, 0.22f, text = entry.title, fs = 0.7f, weight = 600, align = "center"),
        ),
    )
}
