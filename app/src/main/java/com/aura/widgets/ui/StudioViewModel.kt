package com.aura.widgets.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.widgets.AuraApp
import com.aura.widgets.core.model.Background
import com.aura.widgets.core.model.ColorRef
import com.aura.widgets.core.model.DesignValidator
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.History
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.templates.B
import com.aura.widgets.widget.WidgetUpdater
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun newDesignId() = "user_" + UUID.randomUUID().toString().take(8)

fun defaultElement(type: ElementType): Element {
    val id = "e" + UUID.randomUUID().toString().take(6)
    return when (type) {
        ElementType.TEXT -> B.el(id, type, 0.1f, 0.4f, 0.8f, 0.2f, text = "Text")
        ElementType.CLOCK -> B.el(id, type, 0f, 0.3f, 1f, 0.35f, fs = 0.9f, weight = 300)
        ElementType.DATE -> B.el(id, type, 0f, 0.7f, 1f, 0.12f, fs = 0.8f)
        ElementType.BATTERY_BAR, ElementType.STORAGE_BAR -> B.el(id, type, 0.1f, 0.85f, 0.8f, 0.06f)
        ElementType.BATTERY_RING, ElementType.STORAGE_RING -> B.el(id, type, 0.3f, 0.2f, 0.4f, 0.4f, fs = 0.5f, weight = 600)
        ElementType.NOTE -> B.el(id, type, 0f, 0f, 1f, 0.5f, text = "New note", fs = 0.5f)
        ElementType.TODO -> B.el(id, type, 0f, 0f, 1f, 0.7f, text = "[ ] First item\n[ ] Second item", fs = 0.55f)
        ElementType.COUNTDOWN -> B.el(id, type, 0f, 0.3f, 1f, 0.35f, text = "2027-01-01", fs = 0.8f)
        ElementType.CALENDAR_AGENDA -> B.el(id, type, 0f, 0f, 1f, 0.7f, fs = 0.55f)
        ElementType.MEDIA_ART -> B.el(id, type, 0f, 0f, 0.3f, 1f, radius = 12f)
        ElementType.ICON -> B.el(id, type, 0.4f, 0.4f, 0.2f, 0.2f, text = "wifi")
        ElementType.APP_ICON -> B.el(id, type, 0.4f, 0.4f, 0.2f, 0.2f, radius = 14f)
        ElementType.SHAPE -> B.el(id, type, 0.2f, 0.2f, 0.4f, 0.3f, color = B.c(0x44FFFFFF), radius = 16f)
        else -> B.el(id, type, 0.1f, 0.4f, 0.8f, 0.15f, fs = 0.8f)
    }
}

class StudioViewModel(private val app: AuraApp, saved: SavedStateHandle) : ViewModel() {
    private val c = app.container
    private val argId: String = saved["id"] ?: "new"

    var design by mutableStateOf(blank())
        private set
    var loaded by mutableStateOf(false)
        private set
    var selectedId by mutableStateOf<String?>(null)
    var dirty by mutableStateOf(false)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private var history = History(design)
    private var lastKey: String? = null
    private var lastAt = 0L

    init { viewModelScope.launch { load() } }

    private fun blank() = WidgetDesign(
        id = newDesignId(), name = "New widget", category = "Custom", style = "Custom",
        background = B.solid(0xFF14141A), cornerDp = 28f,
        elements = listOf(defaultElement(ElementType.CLOCK), defaultElement(ElementType.DATE)),
    )

    private suspend fun load() {
        val item = if (argId == "new") null else c.repo.get(argId)
        design = when {
            item == null -> blank()
            item.builtIn -> item.design.copy(id = newDesignId(), name = item.design.name + " copy", category = item.design.category)
            else -> item.design
        }
        dirty = argId == "new" || item?.builtIn == true
        history = History(design)
        sync()
        loaded = true
    }

    private fun sync() { canUndo = history.canUndo; canRedo = history.canRedo }

    /** Applies an edit; repeated edits with the same [key] within 1s coalesce into one undo step. */
    fun edit(key: String? = null, f: (WidgetDesign) -> WidgetDesign) {
        val next = DesignValidator.sanitize(f(design))
        if (next == design) return
        val now = SystemClock.uptimeMillis()
        if (key != null && key == lastKey && now - lastAt < 1000 && history.canUndo) history.replace(next) else history.push(next)
        lastKey = key; lastAt = now
        design = next; dirty = true; sync()
    }

    fun undo() { history.undo()?.let { design = it; dirty = true; lastKey = null; sync() } }
    fun redo() { history.redo()?.let { design = it; dirty = true; lastKey = null; sync() } }

    val selected: Element? get() = design.elements.firstOrNull { it.id == selectedId }

    fun editElement(id: String, key: String? = null, f: (Element) -> Element) =
        edit(key?.let { "$it:$id" }) { d -> d.copy(elements = d.elements.map { if (it.id == id) f(it) else it }) }

    fun addElement(type: ElementType) {
        val e = defaultElement(type)
        edit { it.copy(elements = it.elements + e) }
        selectedId = e.id
    }

    fun deleteElement(id: String) {
        edit { it.copy(elements = it.elements.filterNot { e -> e.id == id }) }
        if (selectedId == id) selectedId = null
    }

    fun duplicateElement(id: String) {
        val src = design.elements.firstOrNull { it.id == id } ?: return
        val copy = src.copy(id = "e" + UUID.randomUUID().toString().take(6), x = src.x + 0.04f, y = src.y + 0.04f)
        edit { d -> d.copy(elements = d.elements + copy) }
        selectedId = copy.id
    }

    fun toggleVisible(id: String) = editElement(id) { it.copy(visible = !it.visible) }

    /** Layering: moving an element later in the list draws it on top. */
    fun moveLayer(id: String, up: Boolean) = edit { d ->
        val list = d.elements.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = if (up) i + 1 else i - 1
        if (i < 0 || j < 0 || j >= list.size) d else { val t = list[i]; list[i] = list[j]; list[j] = t; d.copy(elements = list) }
    }

    fun setGroup(id: String, group: String) = editElement(id) { it.copy(group = group.take(20)) }

    /** Drag in fractions of the content area; grouped elements move together. */
    fun nudge(id: String, dx: Float, dy: Float) {
        val g = design.elements.firstOrNull { it.id == id }?.group.orEmpty()
        edit("drag:$id") { d ->
            d.copy(elements = d.elements.map {
                if (it.id == id || (g.isNotEmpty() && it.group == g)) it.copy(x = (it.x + dx).coerceIn(-0.2f, 1.2f), y = (it.y + dy).coerceIn(-0.2f, 1.2f)) else it
            })
        }
    }

    fun resize(id: String, dw: Float, dh: Float) = edit("resize:$id") { d ->
        d.copy(elements = d.elements.map {
            if (it.id == id) it.copy(w = (it.w + dw).coerceIn(0.03f, 1.5f), h = (it.h + dh).coerceIn(0.03f, 1.5f)) else it
        })
    }

    fun setBackground(f: (Background) -> Background) = edit("bg") { it.copy(background = f(it.background)) }

    fun importBackground(ctx: Context, uri: Uri) = viewModelScope.launch {
        val name = withContext(Dispatchers.IO) {
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                while (opts.outWidth / sample > 1600 || opts.outHeight / sample > 1600) sample *= 2
                val bmp = ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: return@withContext null
                val dir = File(ctx.filesDir, "bg").apply { mkdirs() }
                val file = File(dir, "bg_${UUID.randomUUID().toString().take(8)}.jpg")
                file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                bmp.recycle()
                file.name
            } catch (_: Exception) { null }
        }
        if (name != null) setBackground { it.copy(kind = "image", imageFile = name) }
    }

    fun save(ctx: Context, done: () -> Unit = {}) {
        val d = design
        val appCtx = ctx.applicationContext
        viewModelScope.launch {
            c.repo.save(d)
            dirty = false
            WidgetUpdater.updateForDesign(appCtx, d.id)
            done()
        }
    }

    fun colorOf(ref: ColorRef) = ref
}
