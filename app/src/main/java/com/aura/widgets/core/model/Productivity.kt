package com.aura.widgets.core.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Countdown {
    /** spec = "yyyy-MM-dd" (an optional "|label" suffix is ignored here). */
    fun text(spec: String, today: LocalDate): String {
        val date = try { LocalDate.parse(spec.substringBefore('|').trim()) } catch (_: Exception) { return "Set date" }
        val d = ChronoUnit.DAYS.between(today, date)
        return when {
            d == 0L -> "Today"
            d == 1L -> "1 day"
            d > 1 -> "$d days"
            d == -1L -> "1 day ago"
            else -> "${-d} days ago"
        }
    }
}

/** Checklist stored in Element.text, one item per line; "[x] " marks done, "[ ] " (or nothing) open. */
object Todo {
    data class Item(val done: Boolean, val text: String)

    fun parse(text: String): List<Item> = text.lines().filter { it.isNotBlank() }.map {
        val t = it.trim()
        when {
            t.startsWith("[x] ", ignoreCase = true) -> Item(true, t.drop(4))
            t.startsWith("[ ] ") -> Item(false, t.drop(4))
            else -> Item(false, t)
        }
    }

    fun format(items: List<Item>): String = items.joinToString("\n") { (if (it.done) "[x] " else "[ ] ") + it.text }

    fun toggle(text: String, index: Int): String {
        val items = parse(text).toMutableList()
        if (index !in items.indices) return text
        items[index] = items[index].copy(done = !items[index].done)
        return format(items)
    }
}
