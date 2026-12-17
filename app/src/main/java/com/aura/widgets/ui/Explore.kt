package com.aura.widgets.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aura.widgets.data.DesignItem
import com.aura.widgets.data.filterDesigns

val ExploreCategories = listOf(
    "All", "Favourites", "Recent", "Clocks", "Weather", "Calendar", "Productivity", "Battery", "Network", "Wi-Fi",
    "Bluetooth", "Volume", "Brightness", "Storage", "Device information", "System settings",
    "Installed applications", "Media controls", "Notes", "Reminders", "Calculator", "AI widgets", "Custom",
)

@Composable
fun ExploreScreen(
    vm: LibraryViewModel,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val all by vm.designs.collectAsState()
    val items = remember(all, vm.query, vm.category) { filterDesigns(all, vm.query, vm.category) }
    var selected by remember { mutableStateOf<DesignItem?>(null) }
    val ctx = LocalContext.current

    Column(modifier.padding(horizontal = LocalAuraStyle.current.spacing)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = vm.query, onValueChange = { vm.query = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search widgets, styles, categories") },
                singleLine = true, shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { vm.gridMode = !vm.gridMode }) {
                Icon(if (vm.gridMode) Icons.Default.ViewAgenda else Icons.Default.ViewModule, "Toggle layout")
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            items(ExploreCategories) { cat ->
                FilterChip(selected = vm.category == cat, onClick = { vm.category = cat }, label = { Text(cat) })
            }
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (vm.category in listOf("Weather", "Calendar", "Productivity", "Media controls", "Notes", "Reminders", "Calculator", "AI widgets", "Bluetooth", "Wi-Fi", "Volume", "Brightness", "Network", "Battery"))
                        "No designs in “${vm.category}” yet. Build one in the Studio or ask the AI assistant."
                    else "Nothing matches your filters.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (vm.gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(items, key = { it.id }) { item -> DesignCard(item, onClick = { selected = item }, onFavorite = { vm.toggleFavorite(item) }) }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.id }) { item -> DesignCard(item, onClick = { selected = item }, onFavorite = { vm.toggleFavorite(item) }) }
            }
        }
    }

    selected?.let { item ->
        DesignActionsDialog(
            item = item,
            onDismiss = { selected = null },
            onAdd = { vm.addToHome(ctx, item); selected = null },
            onEdit = { onEdit(item.id); selected = null },
            onDuplicate = { vm.duplicate(item); selected = null },
            onDelete = if (item.builtIn) null else ({ vm.delete(item, ctx); selected = null }),
        )
    }
}

@Composable
fun DesignCard(item: DesignItem, onClick: () -> Unit, onFavorite: () -> Unit, modifier: Modifier = Modifier) {
    AuraCard(modifier, onClick = onClick) {
        Column {
            DesignPreview(item.design, Modifier.fillMaxWidth().clip(RoundedCornerShape((item.design.cornerDp * 0.6f).dp)))
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.design.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(item.design.style, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onFavorite) {
                    Icon(
                        if (item.favorite) Icons.Default.Star else Icons.Default.StarBorder,
                        if (item.favorite) "Remove favourite" else "Favourite",
                        tint = if (item.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun DesignActionsDialog(
    item: DesignItem,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.design.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DesignPreview(item.design, Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium))
                Text(
                    "Add it to your home screen, or customise it in the Studio. Built-in designs are copied when you edit them.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onEdit) { Text("Customise") }
                    TextButton(onClick = onDuplicate) { Text("Duplicate") }
                    if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAdd) { Text("Add to home screen") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

