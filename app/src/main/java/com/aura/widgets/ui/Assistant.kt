package com.aura.widgets.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.widgets.AuraApp
import com.aura.widgets.ai.AiClient
import com.aura.widgets.ai.AiPrompt
import com.aura.widgets.ai.AiProtocol
import com.aura.widgets.ai.RuleBasedGenerator
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.data.SecretStore
import com.aura.widgets.widget.Pinning
import kotlinx.coroutines.launch

class AssistantViewModel(private val app: AuraApp) : ViewModel() {
    private val c = app.container
    var prompt by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var result by mutableStateOf<WidgetDesign?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var saved by mutableStateOf(false)
        private set
    var aiConfigured by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val s = c.settings.current()
            aiConfigured = c.secrets.has(SecretStore.AI_KEY) && s.aiModel.isNotBlank()
        }
    }

    fun run(refine: Boolean) {
        val text = prompt.trim()
        if (text.isEmpty() || busy) return
        val base = if (refine) result else null
        busy = true; error = null; notice = null; saved = false
        viewModelScope.launch {
            val s = c.settings.current()
            val configured = c.secrets.has(SecretStore.AI_KEY) && s.aiModel.isNotBlank()
            aiConfigured = configured
            try {
                if (configured) {
                    val reply = AiClient().complete(s.aiProvider, s.aiEndpoint, s.aiModel, c.secrets.get(SecretStore.AI_KEY), AiPrompt.SYSTEM, AiPrompt.user(text, base))
                    result = AiProtocol.toDesign(reply, base?.id ?: newDesignId()).let { if (base != null) it.copy(id = base.id) else it }
                } else {
                    val r = if (base != null) RuleBasedGenerator.refine(base, text) else RuleBasedGenerator.generate(text, newDesignId())
                    result = r.design
                    notice = "Generated offline by the built-in rule engine (no AI provider configured). " + r.notes.joinToString(" ")
                }
            } catch (e: Exception) {
                error = e.message ?: "Generation failed"
                if (configured) notice = "The AI service failed. You can still build manually in the Studio, or clear the key in Settings to use the offline generator."
            } finally { busy = false }
        }
    }

    fun save(done: (WidgetDesign) -> Unit) {
        val d = result ?: return
        viewModelScope.launch { done(c.repo.save(d)); saved = true }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(onBack: () -> Unit, onOpenStudio: (String) -> Unit) {
    val vm = auraViewModel { app, _ -> AssistantViewModel(app) }
    val ctx = LocalContext.current
    val examples = listOf(
        "Create a transparent digital clock with date and battery percentage",
        "Nothing-style monochrome widget with clock, date and network",
        "A dashboard with battery ring, storage bar and wifi",
        "Minimal widget using my phone's dynamic theme",
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { TopAppBar(title = { Text("AI widget assistant") }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }) },
    ) { inner ->
        Column(Modifier.padding(inner).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                if (vm.aiConfigured) "Using your configured AI provider." else "No AI provider configured: the built-in offline generator is used. Add a provider in Settings for free-form results.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(vm.prompt, { vm.prompt = it }, label = { Text("Describe the widget you want") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(examples) { e -> AssistChip(onClick = { vm.prompt = e }, label = { Text(e.take(34) + "…") }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.run(refine = false) }, enabled = !vm.busy && vm.prompt.isNotBlank()) { Text("Generate") }
                OutlinedButton(onClick = { vm.run(refine = true) }, enabled = !vm.busy && vm.prompt.isNotBlank() && vm.result != null) { Text("Refine current") }
            }
            if (vm.busy) CircularProgressIndicator()
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            vm.notice?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            vm.result?.let { d ->
                DesignPreview(d, Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large))
                Text("${d.name} · ${d.elements.size} elements", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.save { onOpenStudio(it.id) } }) { Text("Edit in Studio") }
                    OutlinedButton(onClick = { vm.save { saved -> if (!Pinning.request(ctx, saved)) toast(ctx, "Saved to Explore. Add it from there.") } }) { Text("Add to home") }
                    OutlinedButton(onClick = { vm.save { toast(ctx, "Saved to your library") } }) { Text("Save") }
                }
            }
        }
    }
}

private fun toast(ctx: Context, m: String) = Toast.makeText(ctx, m, Toast.LENGTH_LONG).show()
