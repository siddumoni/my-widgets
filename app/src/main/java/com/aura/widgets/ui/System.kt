package com.aura.widgets.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aura.widgets.AuraApp
import com.aura.widgets.R
import com.aura.widgets.core.templates.SettingsWidgetFactory
import com.aura.widgets.system.Api
import com.aura.widgets.system.Capabilities
import com.aura.widgets.system.Capability
import com.aura.widgets.system.SettingEntry
import com.aura.widgets.system.SettingsCatalog
import com.aura.widgets.system.SystemState
import com.aura.widgets.system.TileConfig
import com.aura.widgets.system.TileInstaller
import com.aura.widgets.system.Torch
import com.aura.widgets.widget.Actions
import com.aura.widgets.widget.Pinning
import kotlinx.coroutines.launch

private fun open(ctx: Context, action: String) {
    try { ctx.startActivity(Actions.settingsIntent(ctx, action)) } catch (_: Exception) {
        Toast.makeText(ctx, "This screen isn't available on your device", Toast.LENGTH_SHORT).show()
    }
}

private fun apiLabel(a: Api) = when (a) {
    Api.PUBLIC_API -> "Direct control"
    Api.SETTINGS_PANEL -> "Settings panel"
    Api.SETTINGS_INTENT -> "Opens settings"
    Api.TILE_SERVICE -> "Quick Settings tile"
    Api.READ_ONLY -> "Read-only"
    Api.UNSUPPORTED -> "Not controllable"
}

@Composable
fun SystemScreen(onExplorer: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    var torchOn by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val cb = if (Torch.available(ctx)) Torch.register(ctx) { torchOn = it } else null
        onDispose { cb?.let { Torch.unregister(ctx, it) } }
    }
    var appPicker by remember { mutableStateOf(false) }
    var settingPick by remember { mutableStateOf(TileConfig.setting(ctx)) }
    var tileApp by remember { mutableStateOf(TileConfig.app(ctx)) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = LocalAuraStyle.current.spacing),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("System controls", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Only what Android genuinely allows apps to do. Everything else opens the right settings screen.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onExplorer, Modifier.fillMaxWidth()) { Text("Settings explorer") }

        Capabilities.all.groupBy { it.category }.forEach { (cat, caps) ->
            SectionTitle(cat)
            caps.forEach { cap -> CapabilityCard(cap, tick, torchOn) { tick++ } }
        }

        SectionTitle("Quick Settings tiles")
        Text(
            if (TileInstaller.canPrompt) "Android shows a confirmation when you add a tile; apps can't add tiles silently."
            else "Your Android version can't prompt for tiles. Open Quick Settings, tap the pencil and drag the Aura tiles in.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
        )
        TileInstaller.entries.forEach { e ->
            AuraCard {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.title, style = MaterialTheme.typography.titleMedium)
                        Text(e.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { TileInstaller.request(ctx, e) { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() } }) { Text("Add") }
                }
            }
        }
        AuraCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tile targets", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { appPicker = true }) { Text(if (tileApp.isEmpty()) "Favourite app: choose" else "Favourite app: $tileApp") }
                Text("Settings shortcut tile", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SettingsCatalog.all) { s ->
                        FilterChip(selected = settingPick == s.action && SettingsCatalog.byAction(settingPick)?.key == s.key, onClick = { settingPick = s.action; TileConfig.setSetting(ctx, s.action) }, label = { Text(s.title) })
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    if (appPicker) AppPickerDialog(ctx, onDismiss = { appPicker = false }) { TileConfig.setApp(ctx, it.pkg); tileApp = it.label; appPicker = false }
}

@Composable
private fun CapabilityCard(cap: Capability, tick: Int, torchOn: Boolean, refresh: () -> Unit) {
    val ctx = LocalContext.current
    val state = remember(tick, torchOn) { if (cap.id == "flashlight") (if (!Torch.available(ctx)) "No flash" else if (torchOn) "On" else "Off") else SystemState.state(ctx, cap.id) }
    val btPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }
    AuraCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(cap.title, style = MaterialTheme.typography.titleMedium)
                    Text(state ?: "State not exposed by Android", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                AssistChip(onClick = {}, label = { Text(apiLabel(cap.api)) })
            }
            when (cap.id) {
                "flashlight" -> Switch(torchOn, { Torch.set(ctx, it) }, enabled = Torch.available(ctx))
                "brightness" -> if (SystemState.canWriteSettings(ctx)) {
                    var v by remember(tick) { mutableStateOf(SystemState.brightnessRaw(ctx).toFloat()) }
                    Slider(v, { v = it; SystemState.setBrightness(ctx, it.toInt()) }, valueRange = 1f..255f)
                } else GrantButton("Allow brightness control") { grantWriteSettings(ctx) }
                "rotation" -> if (SystemState.canWriteSettings(ctx)) {
                    Switch(state == "On", { SystemState.setRotation(ctx, it); refresh() })
                } else GrantButton("Allow rotation control") { grantWriteSettings(ctx) }
                "volume" -> SystemState.streams.forEach { (name, stream) ->
                    var cur by remember(tick) { mutableStateOf(SystemState.volume(ctx, stream).first.toFloat()) }
                    val max = SystemState.volume(ctx, stream).second
                    Text(name, style = MaterialTheme.typography.labelMedium)
                    Slider(cur, { cur = it; if (!SystemState.setVolume(ctx, stream, it.toInt())) Toast.makeText(ctx, "Blocked by Do Not Disturb or system policy", Toast.LENGTH_SHORT).show() }, valueRange = 0f..max.toFloat(), steps = (max - 1).coerceAtLeast(0))
                }
                "dnd" -> if (SystemState.hasDndAccess(ctx)) {
                    Switch(state == "On", { SystemState.setDnd(ctx, it); refresh() })
                } else GrantButton("Grant Do Not Disturb access") { open(ctx, "android.settings.NOTIFICATION_POLICY_ACCESS_SETTINGS") }
                "bluetooth" -> if (state == "Permission needed") GrantButton("Allow Bluetooth state") { btPerm.launch(Manifest.permission.BLUETOOTH_CONNECT) }
            }
            if (cap.fallback.isNotEmpty()) Text(cap.fallback, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { open(ctx, SettingsCatalog.byKey(cap.settingKey)?.action ?: "android.settings.SETTINGS") }) { Text("Open settings") }
        }
    }
}

@Composable
private fun GrantButton(label: String, onClick: () -> Unit) = OutlinedButton(onClick = onClick) { Text(label) }

private fun grantWriteSettings(ctx: Context) {
    try {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) { open(ctx, "android.settings.SETTINGS") }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsExplorerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    val items = SettingsCatalog.all.filter { q.isBlank() || it.title.contains(q, true) || it.category.contains(q, true) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TopAppBar(title = { Text("Settings explorer") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }) },
    ) { inner ->
        Column(Modifier.padding(inner).padding(horizontal = 16.dp)) {
            OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search settings") }, modifier = Modifier.fillMaxWidth())
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(items, key = { it.key }) { s ->
                    AuraCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium)
                            Text(s.category + if (s.note.isNotEmpty()) " · ${s.note}" else "", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { open(ctx, s.action) }) { Text("Open") }
                                TextButton(onClick = {
                                    scope.launch {
                                        val repo = (ctx.applicationContext as AuraApp).container.repo
                                        val d = repo.save(SettingsWidgetFactory.create(s, newDesignId()))
                                        if (!Pinning.request(ctx, d)) Toast.makeText(ctx, "Saved “${d.name}” to Explore. Add it from there or from your launcher's widget list.", Toast.LENGTH_LONG).show()
                                    }
                                }) { Text("Widget") }
                                TextButton(onClick = { pinShortcut(ctx, s) }) { Text("Shortcut") }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun pinShortcut(ctx: Context, s: SettingEntry) {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) {
        Toast.makeText(ctx, "Your launcher doesn't support pinned shortcuts", Toast.LENGTH_LONG).show(); return
    }
    val info = ShortcutInfoCompat.Builder(ctx, "setting_${s.key}")
        .setShortLabel(s.title)
        .setIcon(IconCompat.createWithResource(ctx, R.drawable.ic_tile_settings))
        .setIntent(Actions.settingsIntent(ctx, s.action))
        .build()
    ShortcutManagerCompat.requestPinShortcut(ctx, info, null)
}
