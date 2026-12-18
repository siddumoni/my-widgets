package com.aura.widgets.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aura.widgets.core.model.ClickAction
import com.aura.widgets.core.model.ColorRef
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.render.IconPainter
import com.aura.widgets.core.render.Palette
import com.aura.widgets.system.AppEntry
import com.aura.widgets.system.InstalledApps
import com.aura.widgets.system.SettingsCatalog
import kotlin.math.roundToInt

private val swatches = listOf(
    0xFFFFFFFFL, 0xFF000000L, 0xFF121212L, 0xFF6C4CFFL, 0xFF1FD1C4L, 0xFFFF2B2BL, 0xFFFF8A00L,
    0xFFFFE600L, 0xFF7CF29CL, 0xFF22D3EEL, 0xFFFF6FB5L, 0xFFB9A8FFL, 0x66FFFFFFL, 0x33FFFFFFL, 0x00000000L,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(vm: StudioViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var addDialog by remember { mutableStateOf(false) }
    val exit = { if (vm.dirty) vm.save(ctx) { onBack() } else onBack() }
    BackHandler(onBack = exit)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(vm.design.name, maxLines = 1) },
                navigationIcon = { IconButton(onClick = exit) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Save and close") } },
                actions = {
                    IconButton(onClick = vm::undo, enabled = vm.canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo") }
                    IconButton(onClick = vm::redo, enabled = vm.canRedo) { Icon(Icons.AutoMirrored.Filled.Redo, "Redo") }
                    IconButton(onClick = { vm.save(ctx) }) { Icon(Icons.Default.Save, "Save") }
                },
            )
        },
    ) { inner ->
        if (!vm.loaded) return@Scaffold
        Column(Modifier.padding(inner).fillMaxSize()) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { EditablePreview(vm) }
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                listOf("Elements", "Selected", "Style", "Background").forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (tab) {
                    0 -> ElementsTab(vm, onAdd = { addDialog = true }, onSelected = { tab = 1 })
                    1 -> SelectedTab(vm, ctx)
                    2 -> StyleTab(vm)
                    else -> BackgroundTab(vm)
                }
            }
        }
    }

    if (addDialog) {
        AlertDialog(
            onDismissRequest = { addDialog = false },
            title = { Text("Add element") },
            text = {
                LazyColumn { items(ElementType.entries.toList()) { t ->
                    Text(
                        t.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                        Modifier.fillMaxWidth().clickable { vm.addElement(t); addDialog = false; tab = 1 }.padding(vertical = 12.dp),
                    )
                } }
            },
            confirmButton = { TextButton(onClick = { addDialog = false }) { Text("Cancel") } },
        )
    }
}

/** Live preview (same renderer as the home screen). Tap selects the topmost element, drag moves it, the corner dot resizes. */
@Composable
private fun EditablePreview(vm: StudioViewModel) {
    val d = vm.design
    var size by remember { mutableStateOf(Size(1f, 1f)) }
    val currentD by rememberUpdatedState(d)
    val currentSel by rememberUpdatedState(vm.selectedId)
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier.fillMaxWidth().onSizeChanged { size = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val dd = currentD
                    val density = size.width / dd.widthDp
                    val pad = dd.paddingDp * density
                    val cw = size.width - 2 * pad
                    val ch = size.height - 2 * pad
                    vm.selectedId = dd.elements.lastOrNull { e ->
                        e.visible && p.x in (pad + e.x * cw)..(pad + (e.x + e.w) * cw) && p.y in (pad + e.y * ch)..(pad + (e.y + e.h) * ch)
                    }?.id
                }
            }
            .pointerInput(Unit) {
                var resizing = false
                detectDragGestures(
                    onDragStart = { start ->
                        val dd = currentD
                        val e = dd.elements.firstOrNull { it.id == currentSel }
                        resizing = false
                        if (e != null) {
                            val pad = dd.paddingDp * (size.width / dd.widthDp)
                            val cx = pad + (e.x + e.w) * (size.width - 2 * pad)
                            val cy = pad + (e.y + e.h) * (size.height - 2 * pad)
                            resizing = kotlin.math.abs(start.x - cx) < 28.dp.toPx() && kotlin.math.abs(start.y - cy) < 28.dp.toPx()
                        }
                    },
                ) { change, drag ->
                    val id = currentSel ?: return@detectDragGestures
                    change.consume()
                    val dd = currentD
                    val density = size.width / dd.widthDp
                    val pad = dd.paddingDp * density
                    val fx = drag.x / (size.width - 2 * pad)
                    val fy = drag.y / (size.height - 2 * pad)
                    if (resizing) vm.resize(id, fx, fy) else vm.nudge(id, fx, fy)
                }
            }
            .drawWithContent {
                drawContent()
                val e = currentD.elements.firstOrNull { it.id == currentSel } ?: return@drawWithContent
                val density = size.width / currentD.widthDp
                val pad = currentD.paddingDp * density
                val cw = size.width - 2 * pad
                val ch = size.height - 2 * pad
                drawRect(
                    primary, Offset(pad + e.x * cw, pad + e.y * ch), Size(e.w * cw, e.h * ch),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(primary, 7.dp.toPx(), Offset(pad + (e.x + e.w) * cw, pad + (e.y + e.h) * ch))
            },
    ) {
        DesignPreview(d, Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium))
    }
}

@Composable
private fun ElementsTab(vm: StudioViewModel, onAdd: () -> Unit, onSelected: () -> Unit) {
    Button(onClick = onAdd, Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Add element") }
    // Listed top layer first.
    vm.design.elements.asReversed().forEach { e ->
        val sel = e.id == vm.selectedId
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                .clickable { vm.selectedId = e.id; onSelected() }.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(elementLabel(e), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (e.group.isNotEmpty()) Text("Group: ${e.group}", style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = { vm.toggleVisible(e.id) }) { Icon(if (e.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff, "Toggle visibility") }
            IconButton(onClick = { vm.moveLayer(e.id, up = true) }) { Icon(Icons.Default.ArrowUpward, "Bring forward") }
            IconButton(onClick = { vm.moveLayer(e.id, up = false) }) { Icon(Icons.Default.ArrowDownward, "Send backward") }
        }
    }
}

private fun elementLabel(e: Element): String {
    val base = e.type.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    return if (e.type == ElementType.TEXT && e.text.isNotBlank()) "Text · ${e.text}" else base
}

@Composable
private fun SelectedTab(vm: StudioViewModel, ctx: Context) {
    val e = vm.selected
    if (e == null) {
        Text("Tap an element in the preview or the list to edit it.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    var appPicker by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { vm.duplicateElement(e.id) }) { Icon(Icons.Default.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text("Duplicate") }
        OutlinedButton(onClick = { vm.deleteElement(e.id) }) { Icon(Icons.Default.Delete, null); Spacer(Modifier.width(6.dp)); Text("Delete") }
    }
    when (e.type) {
        ElementType.TEXT -> OutlinedTextField(e.text, { v -> vm.editElement(e.id, "text") { it.copy(text = v) } }, label = { Text("Text") }, modifier = Modifier.fillMaxWidth())
        ElementType.NOTE, ElementType.TODO -> OutlinedTextField(e.text, { v -> vm.editElement(e.id, "text") { it.copy(text = v) } },
            label = { Text(if (e.type == ElementType.TODO) "Items, one per line (prefix [x] when done)" else "Note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        ElementType.COUNTDOWN -> OutlinedTextField(e.text, { v -> vm.editElement(e.id, "text") { it.copy(text = v) } }, label = { Text("Target date (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ElementType.ICON -> ChipRow(IconPainter.keys, e.text, { k -> vm.editElement(e.id) { it.copy(text = k) } }, "Icon")
        ElementType.APP_ICON -> OutlinedButton(onClick = { appPicker = true }) { Text(if (e.text.isBlank()) "Choose app" else "App: ${e.text}") }
        else -> {}
    }
    Labeled("Size (font)") { Slider(e.fontScale, { v -> vm.editElement(e.id, "fs") { it.copy(fontScale = v) } }, valueRange = 0.2f..1.2f) }
    Labeled("Weight ${e.weight}") { Slider(e.weight.toFloat(), { v -> vm.editElement(e.id, "wt") { it.copy(weight = (v / 100).roundToInt() * 100) } }, valueRange = 100f..900f) }
    ChipRow(listOf("sans", "serif", "mono", "condensed", "cursive"), e.family, { f -> vm.editElement(e.id) { it.copy(family = f) } }, "Font")
    ChipRow(listOf("start", "center", "end"), e.align, { a -> vm.editElement(e.id) { it.copy(align = a) } }, "Align")
    ColorRow("Colour", e.color) { c -> vm.editElement(e.id, "col") { it.copy(color = c) } }
    ColorRow("Track / secondary", e.color2) { c -> vm.editElement(e.id, "col2") { it.copy(color2 = c) } }
    Labeled("X") { Slider(e.x, { v -> vm.editElement(e.id, "x") { it.copy(x = v) } }, valueRange = -0.2f..1.2f) }
    Labeled("Y") { Slider(e.y, { v -> vm.editElement(e.id, "y") { it.copy(y = v) } }, valueRange = -0.2f..1.2f) }
    Labeled("Width") { Slider(e.w, { v -> vm.editElement(e.id, "w") { it.copy(w = v) } }, valueRange = 0.02f..1.5f) }
    Labeled("Height") { Slider(e.h, { v -> vm.editElement(e.id, "h") { it.copy(h = v) } }, valueRange = 0.02f..1.5f) }
    Labeled("Opacity") { Slider(e.alpha, { v -> vm.editElement(e.id, "a") { it.copy(alpha = v) } }, valueRange = 0f..1f) }
    Labeled("Corner radius") { Slider(e.radiusDp, { v -> vm.editElement(e.id, "r") { it.copy(radiusDp = v) } }, valueRange = 0f..60f) }
    OutlinedTextField(e.group, { g -> vm.setGroup(e.id, g) }, label = { Text("Group (elements with the same name move together)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    ActionEditor("Tap action", e.action) { a -> vm.editElement(e.id) { it.copy(action = a) } }

    if (appPicker) AppPickerDialog(ctx, onDismiss = { appPicker = false }) { app ->
        vm.editElement(e.id) { it.copy(text = app.pkg, action = ClickAction("app", app.pkg)) }
        appPicker = false
    }
}

@Composable
private fun StyleTab(vm: StudioViewModel) {
    val d = vm.design
    OutlinedTextField(d.name, { n -> vm.edit("name") { it.copy(name = n) } }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    Labeled("Width ${d.widthDp} dp") { Slider(d.widthDp.toFloat(), { v -> vm.edit("w") { it.copy(widthDp = v.roundToInt()) } }, valueRange = 60f..400f) }
    Labeled("Height ${d.heightDp} dp") { Slider(d.heightDp.toFloat(), { v -> vm.edit("h") { it.copy(heightDp = v.roundToInt()) } }, valueRange = 40f..400f) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("2×2" to (160 to 160), "4×2" to (320 to 150), "4×1" to (320 to 70), "4×4" to (320 to 320)).forEach { (l, s) ->
            OutlinedButton(onClick = { vm.edit { it.copy(widthDp = s.first, heightDp = s.second) } }) { Text(l) }
        }
    }
    Labeled("Corner radius ${d.cornerDp.roundToInt()} dp") { Slider(d.cornerDp, { v -> vm.edit("corner") { it.copy(cornerDp = v) } }, valueRange = 0f..80f) }
    Labeled("Inner padding ${d.paddingDp.roundToInt()} dp") { Slider(d.paddingDp, { v -> vm.edit("pad") { it.copy(paddingDp = v) } }, valueRange = 0f..40f) }
    Labeled("Border ${"%.1f".format(d.borderDp)} dp") { Slider(d.borderDp, { v -> vm.edit("bw") { it.copy(borderDp = v) } }, valueRange = 0f..8f) }
    ColorRow("Border colour", d.border) { c -> vm.edit("bc") { it.copy(border = c) } }
    ActionEditor("Widget tap action", d.action) { a -> vm.edit { it.copy(action = a) } }
}

@Composable
private fun BackgroundTab(vm: StudioViewModel) {
    val bg = vm.design.background
    val ctx = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.importBackground(ctx, uri) }
    ChipRow(listOf("solid", "gradient", "image"), bg.kind, { k ->
        vm.setBackground { b ->
            val cols = if (k == "gradient" && b.colors.size < 2) b.colors + ColorRef(0xFF1FD1C4) else b.colors
            b.copy(kind = k, colors = cols)
        }
    }, "Type")
    ColorRow(if (bg.kind == "gradient") "Colour 1" else "Colour", bg.colors.first()) { c -> vm.setBackground { b -> b.copy(colors = listOf(c) + b.colors.drop(1)) } }
    if (bg.kind == "gradient") {
        ColorRow("Colour 2", bg.colors.getOrElse(1) { ColorRef(0xFF1FD1C4) }) { c -> vm.setBackground { b -> b.copy(colors = listOf(b.colors.first(), c)) } }
        Labeled("Angle ${bg.angle}°") { Slider(bg.angle.toFloat(), { v -> vm.setBackground { it.copy(angle = v.roundToInt()) } }, valueRange = 0f..360f) }
    }
    if (bg.kind == "image") {
        Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Choose image") }
        ColorRow("Overlay (scrim)", bg.overlay) { c -> vm.setBackground { it.copy(overlay = c) } }
    }
    Labeled("Transparency (opacity ${(bg.alpha * 100).roundToInt()}%)") { Slider(bg.alpha, { v -> vm.setBackground { it.copy(alpha = v) } }, valueRange = 0f..1f) }
    Text("Blur is not available in home-screen widgets (Android RemoteViews limitation); use translucent gradients for a glass look.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Labeled(label: String, content: @Composable () -> Unit) {
    Column { Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant); content() }
}

@Composable
private fun ChipRow(options: List<String>, selected: String, onSelect: (String) -> Unit, label: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(o) }) }
        }
    }
}

@Composable
private fun ColorRow(label: String, value: ColorRef, onChange: (ColorRef) -> Unit) {
    val ctx = LocalContext.current
    var hex by remember(value) { mutableStateOf(if (value.token.isNotBlank()) value.token else "%08X".format(value.argb and 0xFFFFFFFFL)) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Palette.tokens) { t ->
                FilterChip(selected = value.token == t, onClick = { onChange(ColorRef(Palette.resolve(ctx, ColorRef(0, t)).toLong() and 0xFFFFFFFFL, t)) }, label = { Text(t) })
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches) { c ->
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color(c.toInt()))
                        .border(if (value.token.isBlank() && value.argb == c) 3.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onChange(ColorRef(c)) },
                )
            }
        }
        OutlinedTextField(
            hex, { h ->
                hex = h.uppercase().filter { it in "0123456789ABCDEF" }.take(8)
                if (hex.length == 8) hex.toLongOrNull(16)?.let { onChange(ColorRef(it)) }
                else if (hex.length == 6) hex.toLongOrNull(16)?.let { onChange(ColorRef(0xFF000000L or it)) }
            },
            label = { Text("ARGB hex") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ActionEditor(label: String, action: ClickAction, onChange: (ClickAction) -> Unit) {
    val ctx = LocalContext.current
    var appPicker by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChipRow(listOf("none", "open_aura", "app", "settings", "url", "refresh"), action.kind, { k ->
            when (k) {
                "app" -> { onChange(ClickAction("app", action.target.takeIf { action.kind == "app" } ?: "")); appPicker = true }
                "settings" -> onChange(ClickAction("settings", SettingsCatalog.all.first().action))
                "url" -> onChange(ClickAction("url", "https://"))
                else -> onChange(ClickAction(k))
            }
        }, label)
        when (action.kind) {
            "app" -> OutlinedButton(onClick = { appPicker = true }) { Text(action.target.ifBlank { "Choose app" }) }
            "settings" -> ChipRow(SettingsCatalog.all.map { it.title }, SettingsCatalog.byAction(action.target)?.title.orEmpty(), { t ->
                SettingsCatalog.all.firstOrNull { it.title == t }?.let { onChange(ClickAction("settings", it.action)) }
            }, "Settings screen")
            "url" -> OutlinedTextField(action.target, { onChange(ClickAction("url", it)) }, label = { Text("https:// link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
    if (appPicker) AppPickerDialog(ctx, onDismiss = { appPicker = false }) { onChange(ClickAction("app", it.pkg)); appPicker = false }
}

@Composable
fun AppPickerDialog(ctx: Context, onDismiss: () -> Unit, onPick: (AppEntry) -> Unit) {
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var q by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { apps = InstalledApps.load(ctx) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose app") },
        text = {
            Column {
                OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search") }, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.height(360.dp)) {
                    items(apps.filter { q.isBlank() || it.label.contains(q, ignoreCase = true) }, key = { it.pkg }) { a ->
                        Row(Modifier.fillMaxWidth().clickable { onPick(a) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIconImage(a.pkg, 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(a.label)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
