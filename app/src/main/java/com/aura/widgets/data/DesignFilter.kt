package com.aura.widgets.data

fun filterDesigns(all: List<DesignItem>, query: String, category: String): List<DesignItem> {
    val q = query.trim().lowercase()
    return all.filter { it.design.elements.isNotEmpty() || it.design.category == "Custom" }
        .filter {
            when (category) {
                "All" -> true
                "Favourites" -> it.favorite
                "Recent" -> it.lastUsedAt > 0
                else -> it.design.category.equals(category, ignoreCase = true)
            }
        }
        .filter {
            q.isEmpty() || it.design.name.lowercase().contains(q) || it.design.style.lowercase().contains(q) ||
                it.design.category.lowercase().contains(q)
        }
        .let { if (category == "Recent") it.sortedByDescending { d -> d.lastUsedAt } else it }
}

