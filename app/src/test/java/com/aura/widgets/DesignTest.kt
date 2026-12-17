package com.aura.widgets

import com.aura.widgets.core.model.ClickAction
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
