package com.aura.widgets.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aura.widgets.core.render.DeviceData
import com.aura.widgets.core.templates.Templates
import com.aura.widgets.widget.Pinning
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun rememberNow(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        delay(60_000L - value % 60_000L + 50L)
        value = System.currentTimeMillis()
    }
}

fun greeting(hour: Int) = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}

@Composable
fun HomeScreen(
    vm: LibraryViewModel,
    onCreate: () -> Unit,
    onAssistant: () -> Unit,
    onExplore: () -> Unit,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val all by vm.designs.collectAsState()
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val favs = all.filter { it.favorite }
    val recent = all.filter { it.lastUsedAt > 0 }.sortedByDescending { it.lastUsedAt }.take(8)
    val suggested = all.filter { it.builtIn && it.lastUsedAt == 0L }.take(6)

    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = LocalAuraStyle.current.spacing), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Spacer(Modifier.height(8.dp))
        Column {
            Text(greeting(cal.get(Calendar.HOUR_OF_DAY)), style = MaterialTheme.typography.headlineMedium)
            Text(
                SimpleDateFormat("EEEE, d MMMM · HH:mm", Locale.getDefault()).format(Date(now)),
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(Color(0xFF6C4CFF), Color(0xFF1FD1C4))))
            .padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Design your home screen", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("Build a widget from scratch or start from a template.", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onCreate) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Create") }
                    FilledTonalButton(onClick = onAssistant) { Icon(Icons.Default.AutoAwesome, null); Spacer(Modifier.width(6.dp)); Text("AI") }
                }
            }
        }

        DeviceOverview(ctx, now)

        if (favs.isNotEmpty()) DesignRow("Favourites", favs.map { it }, onEdit)
        if (recent.isNotEmpty()) DesignRow("Recently used", recent, onEdit)

        SectionTitle("Categories")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Templates.categories) { cat ->
                SuggestionChip(onClick = { vm.category = cat; onExplore() }, label = { Text(cat) })
            }
        }

        if (suggested.isNotEmpty()) DesignRow("Suggested designs", suggested, onEdit)

        AuraCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Adding widgets", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (Pinning.isSupported(ctx)) "Open Explore, tap a design and choose “Add to home screen”. Your launcher will ask where to place it."
                    else "Your launcher can't pin widgets directly: long-press the home screen, open Widgets and pick Aura Widgets.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DesignRow(title: String, items: List<com.aura.widgets.data.DesignItem>, onEdit: (String) -> Unit) {
    SectionTitle(title)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items, key = { it.id }) { item ->
            Column(Modifier.width(150.dp).clickableNoRipple { onEdit(item.id) }) {
                DesignPreview(item.design, Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium))
                Text(item.design.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun DeviceOverview(ctx: Context, tick: Long) {
    val data = remember(tick) { Triple(DeviceData.battery(ctx), DeviceData.storage(), DeviceData.memory(ctx)) }
    val (bat, sto, mem) = data
    AuraCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Device", style = MaterialTheme.typography.titleMedium)
            Text("${DeviceData.deviceModel()} · ${DeviceData.androidVersion()} · ${DeviceData.network(ctx)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Meter("Battery ${bat.percent}%" + if (bat.charging) " · charging" else "", bat.percent / 100f)
            Meter("Storage ${DeviceData.formatBytes(sto.freeBytes)} free of ${DeviceData.formatBytes(sto.totalBytes)}", sto.usedFraction)
            Meter("Memory ${DeviceData.formatBytes(mem.availBytes)} free of ${DeviceData.formatBytes(mem.totalBytes)}", mem.usedFraction)
        }
    }
}

@Composable
private fun Meter(label: String, fraction: Float) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}
