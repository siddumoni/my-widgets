package com.aura.widgets.core.model

/** Bounded undo/redo stack. `replace` lets continuous edits (slider drags) coalesce into one step. */
class History<T>(initial: T, private val limit: Int = 60) {
    private val past = ArrayDeque<T>()
    private val future = ArrayDeque<T>()
    var current: T = initial
        private set

    val canUndo get() = past.isNotEmpty()
    val canRedo get() = future.isNotEmpty()

    fun push(next: T) {
        if (next == current) return
        past.addLast(current)
        if (past.size > limit) past.removeFirst()
        current = next
        future.clear()
    }

    fun replace(next: T) { current = next }

    fun undo(): T? {
        if (past.isEmpty()) return null
        future.addLast(current)
        current = past.removeLast()
        return current
    }

    fun redo(): T? {
        if (future.isEmpty()) return null
        past.addLast(current)
        current = future.removeLast()
        return current
    }
}
