package com.aura.widgets

import com.aura.widgets.core.model.ClickAction
import com.aura.widgets.core.model.Countdown
import com.aura.widgets.core.model.Todo
import com.aura.widgets.core.model.DesignJson
import com.aura.widgets.core.model.DesignValidator
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.templates.Templates
import com.aura.widgets.data.DesignItem
import com.aura.widgets.data.filterDesigns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignTest {
    @Test fun templatesHaveUniqueIdsAndRoundTrip() {
        val ids = Templates.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        Templates.all.forEach {
            assertEquals(it, DesignJson.decode(DesignJson.encode(it)))
        }
    }

    @Test fun templatesSurviveSanitizeUnchanged() {
        Templates.all.forEach { assertEquals(it.elements.size, DesignValidator.sanitize(it).elements.size) }
    }

    @Test fun sanitizeClampsAndDedupes() {
        val bad = WidgetDesign(
            id = "x", widthDp = 99999, cornerDp = -5f,
            elements = listOf(
                Element("a", ElementType.TEXT, w = 50f, family = "comic", align = "weird", fontScale = 9f),
                Element("a", ElementType.TEXT, action = ClickAction("url", "javascript:alert(1)")),
            ),
        )
        val s = DesignValidator.sanitize(bad)
        assertEquals(600, s.widthDp)
        assertEquals(0f, s.cornerDp)
        assertEquals(2, s.elements.map { it.id }.toSet().size)
        assertEquals("sans", s.elements[0].family)
        assertEquals("start", s.elements[0].align)
        assertEquals(1.2f, s.elements[0].fontScale)
        assertEquals("none", s.elements[1].action.kind)
    }

    @Test fun limitsElementCount() {
        val many = WidgetDesign("m", elements = (0 until 100).map { Element("e$it") })
        assertEquals(DesignValidator.MAX_ELEMENTS, DesignValidator.sanitize(many).elements.size)
    }

    @Test fun unknownEnumValuesDoNotCrashDecode() {
        val json = """{"id":"z","elements":[{"id":"q","type":"FUTURE_TYPE"}],"extra":1}"""
        val d = DesignJson.decode(json)
        assertEquals(ElementType.TEXT, d.elements[0].type)
    }

    @Test fun filterByCategoryQueryAndFavourites() {
        val items = Templates.all.mapIndexed { i, d -> DesignItem(d, favorite = i == 0, builtIn = true, updatedAt = 0, lastUsedAt = 0) }
        assertEquals(1, filterDesigns(items, "", "Favourites").size)
        assertTrue(filterDesigns(items, "glass", "All").all { it.design.style.lowercase().contains("glass") || it.design.name.lowercase().contains("glass") || it.design.category.lowercase().contains("glass") })
        assertTrue(filterDesigns(items, "", "Clocks").all { it.design.category == "Clocks" })
    }
}

class HistoryTest {
    @Test fun undoRedoAndCoalesce() {
        val h = com.aura.widgets.core.model.History(0)
        h.push(1); h.push(2)
        h.replace(3)
        assertEquals(3, h.current)
        assertEquals(1, h.undo())
        assertEquals(3, h.redo())
        assertTrue(h.canUndo)
        h.undo(); h.push(9)
        assertTrue(!h.canRedo)
    }
}

class FactoryAndSettingsTest {
    @Test fun appGridBuildsClickableIcons() {
        val apps = (1..6).map { com.aura.widgets.core.templates.AppWidgetFactory.App("pkg.$it", "App $it") }
        val d = com.aura.widgets.core.templates.AppWidgetFactory.build("g", "Grid", apps, showLabels = true)
        assertEquals(6, d.elements.count { it.type == ElementType.APP_ICON })
        assertTrue(d.elements.filter { it.type == ElementType.APP_ICON }.all { it.action.kind == "app" })
        assertEquals(d.elements.map { it.id }, DesignValidator.sanitize(d).elements.map { it.id })
    }

    @Test fun singleAppIsSquare() {
        val d = com.aura.widgets.core.templates.AppWidgetFactory.build("s", "One", listOf(com.aura.widgets.core.templates.AppWidgetFactory.App("a", "A")), true)
        assertEquals(d.widthDp, d.heightDp)
    }

    @Test fun backupSettingsRoundTripClamps() {
        val base = com.aura.widgets.data.AppSettings()
        val m = base.copy(themeMode = "dark", refreshMinutes = 60).let { with(com.aura.widgets.data.AppSettingsTestAccess) { it.map() } }
        val back = with(com.aura.widgets.data.AppSettingsTestAccess) { base.apply(m + mapOf("corner" to "99", "theme" to "neon")) }
        assertEquals(1.5f, back.cornerScale)
        assertEquals("system", back.themeMode)
        assertEquals(60, back.refreshMinutes)
    }

    @Test fun settingsCatalogActionsAreUnique() {
        val keys = com.aura.widgets.system.SettingsCatalog.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }
}

class AiTest {
    @Test fun offlineGeneratorHonoursRequestedContent() {
        val r = com.aura.widgets.ai.RuleBasedGenerator.generate("Create a transparent digital clock with date and battery percentage", "t1")
        val types = r.design.elements.map { it.type }
        assertTrue(ElementType.CLOCK in types && ElementType.DATE in types && ElementType.BATTERY_PERCENT in types)
        assertEquals(0f, r.design.background.alpha)
        assertEquals(r.design, DesignValidator.sanitize(r.design))
    }

    @Test fun offlineGeneratorBuildsWeather() {
        val r = com.aura.widgets.ai.RuleBasedGenerator.generate("weather widget", "t2")
        assertTrue(r.design.elements.any { it.type == ElementType.WEATHER_TEMP })
    }

    @Test fun refineAppliesColourAndTransparency() {
        val base = com.aura.widgets.ai.RuleBasedGenerator.generate("battery ring and clock", "t3").design
        val r = com.aura.widgets.ai.RuleBasedGenerator.refine(base, "make it red and transparent")
        assertEquals(0f, r.design.background.alpha)
    }

    @Test fun protocolBuildsBodiesWithoutSecrets() {
        val o = com.aura.widgets.ai.AiProtocol.buildBody("openai", "m1", "sys", "usr")
        assertTrue(o.contains("\"model\":\"m1\"") && o.contains("\"system\"") && !o.contains("Bearer"))
        val a = com.aura.widgets.ai.AiProtocol.buildBody("anthropic", "m2", "sys", "usr")
        assertTrue(a.contains("\"max_tokens\"") && a.contains("\"system\":\"sys\""))
    }

    @Test fun protocolParsesBothProviders() {
        val oa = """{"choices":[{"message":{"content":"hi"}}]}"""
        assertEquals("hi", com.aura.widgets.ai.AiProtocol.parseText("openai", oa))
        val an = """{"content":[{"type":"text","text":"yo"}]}"""
        assertEquals("yo", com.aura.widgets.ai.AiProtocol.parseText("anthropic", an))
    }

    @Test fun toDesignValidatesModelOutput() {
        val text = "Sure!\n```json\n{\"id\":\"zzz\",\"name\":\"X\",\"widthDp\":9999,\"elements\":[{\"id\":\"a\",\"type\":\"CLOCK\"}]}\n```"
        val d = com.aura.widgets.ai.AiProtocol.toDesign(text, "new1")
        assertEquals("new1", d.id)
        assertEquals(600, d.widthDp)
        assertEquals("AI widgets", d.category)
        try { com.aura.widgets.ai.AiProtocol.toDesign("no json here", "n"); org.junit.Assert.fail() } catch (_: IllegalArgumentException) {}
        try { com.aura.widgets.ai.AiProtocol.toDesign("{\"id\":\"q\",\"elements\":[]}", "n"); org.junit.Assert.fail() } catch (_: IllegalArgumentException) {}
    }
}


class WeatherTest {
    private val sample = """{"current":{"temperature_2m":21.4,"relative_humidity_2m":60,"weather_code":2,"wind_speed_10m":12.3,"is_day":1},
      "daily":{"time":["2026-12-18","2026-12-19","2026-12-20","2026-12-21"],"weather_code":[2,61,0,3],"temperature_2m_max":[24,22,25,23],"temperature_2m_min":[18,17,19,18]}}"""

    @Test fun parsesOpenMeteo() {
        val s = com.aura.widgets.core.weather.WeatherParser.parse(sample, "Chennai, India", true, 1L)
        assertEquals(21.4f, s.temp)
        assertEquals(4, s.daily.size)
        assertEquals("Partly cloudy", com.aura.widgets.core.weather.WeatherParser.describe(s.code))
        assertEquals("Sat 22°/17°  Sun 25°/19°  Mon 23°/18°", com.aura.widgets.core.weather.WeatherParser.forecastLine(s))
    }

    @Test fun fahrenheitUrlCarriesUnits() {
        assertTrue(com.aura.widgets.core.weather.WeatherParser.url(1f, 2f, false).contains("fahrenheit"))
        assertTrue(!com.aura.widgets.core.weather.WeatherParser.url(1f, 2f, true).contains("fahrenheit"))
    }
}


class ProductivityTest {
    @Test fun countdownText() {
        val t = java.time.LocalDate.of(2026, 12, 18)
        assertEquals("Today", Countdown.text("2026-12-18", t))
        assertEquals("1 day", Countdown.text("2026-12-19", t))
        assertEquals("10 days", Countdown.text("2026-12-28|Trip", t))
        assertEquals("2 days ago", Countdown.text("2026-12-16", t))
        assertEquals("Set date", Countdown.text("nope", t))
    }

    @Test fun todoToggleAndParse() {
        val text = "[ ] a\n[x] b\nplain"
        val items = Todo.parse(text)
        assertEquals(listOf(false, true, false), items.map { it.done })
        assertEquals("[x] a\n[x] b\n[x] plain", Todo.toggle(text, 0).let { Todo.toggle(it, 2) })
        assertEquals(text, Todo.toggle(text, 9))
    }

    @Test fun templatesWithNewTypesSurviveSanitize() {
        for (id in listOf("tpl_media_player", "tpl_todo", "tpl_countdown", "tpl_world_clock", "tpl_quick_tools")) {
            val d = Templates.byId(id)!!
            val s = DesignValidator.sanitize(d)
            assertEquals(d.elements.size, s.elements.size)
            assertEquals(d.elements.map { it.type }, s.elements.map { it.type })
        }
        assertEquals("Europe/London", DesignValidator.sanitize(Templates.byId("tpl_world_clock")!!).elements.first { it.id == "c2" }.tz)
    }
}


class CatalogCoverageTest {
    @Test fun everyExploreCategoryHasADesign() {
        val cats = Templates.all.map { it.category }.toSet()
        for (c in listOf("Clocks", "Weather", "Calendar", "Productivity", "Battery", "Network", "Wi-Fi", "Bluetooth", "Volume",
            "Brightness", "Storage", "Device information", "System settings", "Installed applications", "Media controls", "Notes",
            "Reminders", "Calculator")) assertTrue("missing $c", c in cats)
    }

    @Test fun atLeastFifteenDistinctStyles() {
        assertTrue(Templates.all.map { it.style.lowercase() }.toSet().size >= 15)
    }
}
