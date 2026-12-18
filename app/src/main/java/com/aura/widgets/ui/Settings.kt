package com.aura.widgets.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aura.widgets.system.SystemState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val accents = listOf(0xFF6C4CFFL, 0xFF1FD1C4L, 0xFFFF2B5EL, 0xFFFF8A00L, 0xFF2E7DFFL, 0xFF22C55EL, 0xFFE11D9AL, 0xFF8B5CF6L)

@Composable
fun SettingsScreen(onPermissions: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val vm = auraViewModel { app, _ -> SettingsViewModel(app) }
    val s by vm.settings.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    val toast = { m: String -> Toast.makeText(ctx, m, Toast.LENGTH_LONG).show() }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> if (uri != null) vm.export(ctx, uri, toast) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.import(ctx, uri, toast) }

    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = LocalAuraStyle.current.spacing),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        SectionTitle("Appearance")
        AuraCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Theme", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system", "light", "dark").forEach { m -> FilterChip(s.themeMode == m, { vm.update { it.copy(themeMode = m) } }, { Text(m.replaceFirstChar { c -> c.uppercase() }) }) }
                }
                SwitchRow("Dynamic colour (wallpaper)", s.dynamicColor) { v -> vm.update { it.copy(dynamicColor = v) } }
                if (!s.dynamicColor) {
                    Text("Accent", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(accents) { c ->
                            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(c.toInt()))
                                .border(if (s.accent == c) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable { vm.update { it.copy(accent = c) } })
                        }
                    }
                }
                SliderRow("Corner radius", s.cornerScale, 0.5f..1.5f) { v -> vm.update { it.copy(cornerScale = v) } }
                SliderRow("Spacing", s.spacingScale, 0.75f..1.5f) { v -> vm.update { it.copy(spacingScale = v) } }
                SliderRow("Surface transparency", s.transparency, 0f..1f) { v -> vm.update { it.copy(transparency = v) } }
                SliderRow("Animation intensity", s.animationIntensity, 0f..1f) { v -> vm.update { it.copy(animationIntensity = v) } }
                SwitchRow("Haptic feedback", s.haptics) { v -> vm.update { it.copy(haptics = v) } }
            }
        }

        SectionTitle("Widgets")
        AuraCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Background refresh (battery vs freshness)", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15 to "15 min", 30 to "30 min", 60 to "1 h", 180 to "3 h").forEach { (m, l) ->
                        FilterChip(s.refreshMinutes == m, { vm.setRefresh(ctx, m) }, { Text(l) })
                    }
                }
                Text("Clocks and dates tick on their own. Battery events refresh instantly; this interval covers everything else.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SectionTitle("Weather")
        WeatherSettingsCard(vm, s)

        SectionTitle("AI assistant")
        AiSettingsCard(vm, s)

        SectionTitle("Privacy & data")
        AuraCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPermissions, Modifier.fillMaxWidth()) { Text("Permissions") }
                OutlinedButton(onClick = { exportLauncher.launch("aura-widgets-backup.json") }, Modifier.fillMaxWidth()) { Text("Export backup") }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }, Modifier.fillMaxWidth()) { Text("Import backup") }
                OutlinedButton(onClick = { vm.clearImageCache(ctx, toast) }, Modifier.fillMaxWidth()) { Text("Clear unused image cache") }
                Button(onClick = { confirmDelete = true }, Modifier.fillMaxWidth()) { Text("Delete all my data") }
                Text("Backups contain your designs and appearance settings only. API keys are never exported.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SectionTitle("About")
        Text("Aura Widgets 0.1.0 · Android 12+ · No analytics, no accounts.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete all data?") },
        text = { Text("Removes your designs, settings and stored keys. Widgets on your home screen revert to default templates.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteAll(ctx) { toast("All data deleted") } }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun SwitchRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f)); Switch(value, onChange)
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value, onChange, valueRange = range)
    }
}

private data class PermRow(val title: String, val why: String, val granted: Boolean, val enable: () -> Unit, val revokeHint: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    fun launch(i: Intent) { try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { Toast.makeText(ctx, "Unavailable on this device", Toast.LENGTH_SHORT).show() } }
    val pkg = Uri.parse("package:${ctx.packageName}")
    val rows = remember(tick) {
        listOf(
            PermRow("Bluetooth state", "Shows whether Bluetooth is on in System controls.", SystemState.hasPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT),
                { btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT) }, "App info > Permissions > Nearby devices"),
            PermRow("Calendar (read-only)", "Optional: shows upcoming events in Agenda widgets. Events stay on your device.", com.aura.widgets.data.CalendarData.granted(ctx),
                { calLauncher.launch(Manifest.permission.READ_CALENDAR) }, "App info > Permissions > Calendar"),
            PermRow("Notification access", "Optional: required by Android to read the playing track for media widgets. Aura never reads notification text.", com.aura.widgets.media.MediaState.hasAccess(ctx),
                { launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }, "Same screen: switch it off"),
            PermRow("Modify system settings", "Optional: lets the brightness slider and auto-rotate switch work directly.", SystemState.canWriteSettings(ctx),
                { launch(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkg)) }, "Same screen: switch it off"),
            PermRow("Do Not Disturb access", "Optional: lets Aura switch Do Not Disturb on and off.", SystemState.hasDndAccess(ctx),
                { launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }, "Same screen: switch it off"),
            PermRow("Usage access", "Optional: ranks recently and frequently used apps.", com.aura.widgets.system.UsageApps.granted(ctx),
                { launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }, "Same screen: switch it off"),
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TopAppBar(title = { Text("Permissions") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }) },
    ) { inner ->
        Column(Modifier.padding(inner).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Aura installs and runs without any of these. Each one only unlocks the feature described.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            rows.forEach { r ->
                AuraCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            AssistChip(onClick = {}, label = { Text(if (r.granted) "Granted" else "Not granted") })
                        }
                        Text(r.why, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!r.granted) Button(onClick = r.enable) { Text("Enable") }
                        else Text("To revoke: ${r.revokeHint}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            OutlinedButton(onClick = { launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)) }) { Text("Open app info") }
        }
    }
}


@Composable
private fun AiSettingsCard(vm: SettingsViewModel, s: com.aura.widgets.data.AppSettings) {
    var key by remember { mutableStateOf("") }
    var hasKey by remember { mutableStateOf(vm.hasAiKey()) }
    var endpoint by remember(s.aiEndpoint) { mutableStateOf(s.aiEndpoint) }
    var model by remember(s.aiModel) { mutableStateOf(s.aiModel) }
    AuraCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bring your own provider. Requests go straight from your phone to the endpoint below; nothing passes through Aura servers.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("openai" to "OpenAI-compatible", "anthropic" to "Anthropic").forEach { (p, l) ->
                    FilterChip(s.aiProvider == p, { vm.update { it.copy(aiProvider = p, aiEndpoint = com.aura.widgets.ai.AiProtocol.defaultEndpoint(p)) } }, { Text(l) })
                }
            }
            androidx.compose.material3.OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Endpoint (https)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            androidx.compose.material3.OutlinedTextField(model, { model = it }, label = { Text("Model name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            androidx.compose.material3.OutlinedTextField(
                key, { key = it }, label = { Text(if (hasKey) "API key saved (enter a new one to replace)" else "API key") }, singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    vm.update { it.copy(aiEndpoint = endpoint.trim(), aiModel = model.trim()) }
                    if (key.isNotBlank()) { vm.saveAiKey(key); key = ""; hasKey = true }
                }) { Text("Save") }
                OutlinedButton(onClick = { vm.resetAi(); hasKey = false; key = "" }) { Text("Reset") }
            }
            Text("The key is encrypted with the Android Keystore, never logged, and excluded from backups.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


@Composable
private fun WeatherSettingsCard(vm: SettingsViewModel, s: com.aura.widgets.data.AppSettings) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<com.aura.widgets.data.GeoResult>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    AuraCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (s.weatherName.isBlank()) "No location set. Weather widgets show “Set weather location” until you pick one." else "Location: ${s.weatherName}", style = MaterialTheme.typography.bodyMedium)
            androidx.compose.material3.OutlinedTextField(q, { q = it }, label = { Text("Search city") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    scope.launch {
                        status = "Searching…"
                        com.aura.widgets.data.WeatherRepository.search(q).onSuccess { results = it; status = if (it.isEmpty()) "No matches" else "" }.onFailure { status = "Search failed: ${it.message}" }
                    }
                }, enabled = q.isNotBlank()) { Text("Search") }
                OutlinedButton(onClick = {
                    scope.launch {
                        status = "Refreshing…"
                        com.aura.widgets.data.WeatherRepository.refresh(ctx, force = true)
                            .onSuccess { status = if (it == null) "Pick a location first" else "Updated ${it.temp.toInt()}${it.unit}, ${com.aura.widgets.core.weather.WeatherParser.describe(it.code)}"; com.aura.widgets.widget.WidgetUpdater.updateAll(ctx.applicationContext) }
                            .onFailure { status = "Refresh failed: ${it.message}" }
                    }
                }) { Text("Refresh now") }
            }
            results.forEach { r ->
                TextButton(onClick = {
                    vm.update { it.copy(weatherName = r.name, weatherLat = r.lat, weatherLon = r.lon) }
                    results = emptyList(); q = ""
                    scope.launch {
                        com.aura.widgets.data.WeatherRepository.clear(ctx)
                        vm.settings.first { it.weatherName == r.name }
                        com.aura.widgets.data.WeatherRepository.refresh(ctx, force = true)
                        com.aura.widgets.widget.WidgetUpdater.updateAll(ctx.applicationContext)
                        status = "Location saved"
                    }
                }) { Text(r.name) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Use °C", Modifier.weight(1f)); Switch(s.weatherUnitsCelsius, { v -> vm.update { it.copy(weatherUnitsCelsius = v) } })
            }
            if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Data by Open-Meteo (no API key). Cached for 30 minutes; widgets never poll the network while drawing. No location permission is used.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
