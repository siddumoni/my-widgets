package com.aura.widgets.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aura.widgets.AuraApp
import com.aura.widgets.core.templates.AppWidgetFactory
import com.aura.widgets.system.AppEntry
import com.aura.widgets.system.InstalledApps
import com.aura.widgets.system.UsageApps
import com.aura.widgets.widget.Pinning
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val container = (ctx.applicationContext as AuraApp).container
    val scope = rememberCoroutineScope()
    val settings by container.settings.flow.collectAsState(com.aura.widgets.data.AppSettings())
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("All") }
    var tick by remember { mutableIntStateOf(0) }
    val selected = remember { mutableStateListOf<String>() }
    var dialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { apps = InstalledApps.load(ctx) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    val usage = remember(tick) { UsageApps.granted(ctx) }
    val recent = remember(tick, apps) { UsageApps.recent(ctx) }
    val frequent = remember(tick, apps) { UsageApps.frequent(ctx) }
    val byPkg = remember(apps) { apps.associateBy { it.pkg } }
    val cats = remember(apps) { listOf("All", "Favourites") + apps.map { it.category }.distinct().sorted() }
    val shown = apps.filter {
        (q.isBlank() || it.label.contains(q, true) || it.pkg.contains(q, true)) &&
            when (cat) { "All" -> true; "Favourites" -> it.pkg in settings.favoriteApps; else -> it.category == cat }
    }

    fun create(entries: List<AppEntry>, name: String, labels: Boolean) {
        scope.launch {
            val d = AppWidgetFactory.build(newDesignId(), name, entries.map { AppWidgetFactory.App(it.pkg, it.label) }, labels)
            container.repo.save(d)
            if (!Pinning.request(ctx, d)) Toast.makeText(ctx, "Saved “$name” in Explore. Add it from there.", Toast.LENGTH_LONG).show()
        }
    }

    Column(modifier.padding(horizontal = LocalAuraStyle.current.spacing)) {
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search apps") }, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(cats) { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) }) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                AssistChip(onClick = {
                    val fav = apps.filter { it.pkg in settings.favoriteApps }
                    if (fav.isEmpty()) Toast.makeText(ctx, "Star some apps first", Toast.LENGTH_SHORT).show() else create(fav, "Favourite apps", true)
                }, label = { Text("Favourites panel") })
            }
            item {
                AssistChip(onClick = {
                    val f = frequent.mapNotNull { byPkg[it] }.take(8)
                    if (!usage) ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    else if (f.isEmpty()) Toast.makeText(ctx, "No usage data yet", Toast.LENGTH_SHORT).show()
                    else create(f, "Frequent apps", true)
                }, label = { Text(if (usage) "Frequent apps panel" else "Enable usage access") })
            }
        }
        if (usage && recent.isNotEmpty()) {
            Text("Recently used", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(recent.mapNotNull { byPkg[it] }, key = { it.pkg }) { a -> AppIconImage(a.pkg, 44.dp) }
            }
        }
        if (selected.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${selected.size} selected", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { selected.clear() }) { Text("Clear") }
                Button(onClick = { dialog = true }) { Text("Create widget") }
            }
        } else {
            Text("Tap to launch · long-press to select apps for a widget", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.pkg }) { a ->
                val fav = a.pkg in settings.favoriteApps
                Row(
                    Modifier.fillMaxWidth().combinedClickable(
                        onClick = {
                            if (selected.isNotEmpty()) { if (a.pkg in selected) selected.remove(a.pkg) else selected.add(a.pkg) }
                            else ctx.packageManager.getLaunchIntentForPackage(a.pkg)?.let { ctx.startActivity(it) }
                        },
                        onLongClick = { if (a.pkg !in selected) selected.add(a.pkg) },
                    ).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconImage(a.pkg, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text("${a.category} · ${a.pkg}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    if (selected.isNotEmpty()) Checkbox(a.pkg in selected, { c -> if (c) selected.add(a.pkg) else selected.remove(a.pkg) })
                    IconButton(onClick = {
                        scope.launch { container.settings.update { it.copy(favoriteApps = if (fav) it.favoriteApps - a.pkg else it.favoriteApps + a.pkg) } }
                    }) { Icon(if (fav) Icons.Default.Star else Icons.Default.StarBorder, "Favourite", tint = if (fav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }

    if (dialog) {
        var name by remember { mutableStateOf(if (selected.size == 1) byPkg[selected.first()]?.label ?: "App" else "My apps") }
        var labels by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text("Create app widget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) { Switch(labels, { labels = it }); Spacer(Modifier.width(8.dp)); Text("Show labels") }
                    Text(
                        when { selected.size == 1 -> "A single shortcut widget."; selected.size <= 4 -> "A dock-style widget."; else -> "A grid widget (up to 16 apps)." },
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Customise icons, labels, spacing and colours later in the Studio.", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = { Button(onClick = { create(selected.mapNotNull { byPkg[it] }, name.ifBlank { "My apps" }, labels); selected.clear(); dialog = false }) { Text("Create") } },
            dismissButton = { OutlinedButton(onClick = { dialog = false }) { Text("Cancel") } },
        )
    }
}
