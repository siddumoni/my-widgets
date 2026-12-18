package com.aura.widgets.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.widgets.AuraApp
import com.aura.widgets.data.AppSettings
import com.aura.widgets.data.applyBackupMap
import com.aura.widgets.data.toBackupMap
import com.aura.widgets.widget.RefreshScheduler
import com.aura.widgets.widget.WidgetUpdater
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(app: AuraApp) : ViewModel() {
    private val c = app.container

    fun hasAiKey() = c.secrets.has(com.aura.widgets.data.SecretStore.AI_KEY)
    fun saveAiKey(key: String) = c.secrets.put(com.aura.widgets.data.SecretStore.AI_KEY, key.trim())
    fun resetAi() {
        c.secrets.put(com.aura.widgets.data.SecretStore.AI_KEY, "")
        update { it.copy(aiProvider = "openai", aiEndpoint = com.aura.widgets.ai.AiProtocol.defaultEndpoint("openai"), aiModel = "") }
    }

    val settings: StateFlow<AppSettings> =
        c.settings.flow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun update(f: (AppSettings) -> AppSettings) = viewModelScope.launch { c.settings.update(f) }

    fun setRefresh(ctx: Context, minutes: Int) {
        update { it.copy(refreshMinutes = minutes) }
        if (WidgetUpdater.hasAnyWidgets(ctx)) RefreshScheduler.schedule(ctx.applicationContext, minutes)
    }

    fun export(ctx: Context, uri: Uri, done: (String) -> Unit) = viewModelScope.launch {
        val msg = withContext(Dispatchers.IO) {
            try {
                val json = c.repo.exportJson(c.settings.current().toBackupMap())
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } ?: error("Cannot open file")
                "Backup saved"
            } catch (e: Exception) { "Export failed: ${e.message}" }
        }
        done(msg)
    }

    fun import(ctx: Context, uri: Uri, done: (String) -> Unit) = viewModelScope.launch {
        val msg = try {
            val text = withContext(Dispatchers.IO) {
                ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } ?: error("Cannot open file")
            }
            val (n, map) = c.repo.importFull(text)
            if (map.isNotEmpty()) c.settings.update { it.applyBackupMap(map) }
            WidgetUpdater.updateAll(ctx.applicationContext)
            "Restored $n designs" + if (map.isNotEmpty()) " and settings" else ""
        } catch (e: Exception) { "Import failed: ${e.message}" }
        done(msg)
    }

    /** Deletes background images no design references any more. */
    fun clearImageCache(ctx: Context, done: (String) -> Unit) = viewModelScope.launch {
        val used = c.repo.observeAll().first().map { it.design.background.imageFile }.toSet()
        val n = withContext(Dispatchers.IO) {
            File(ctx.filesDir, "bg").listFiles()?.filter { it.name !in used }?.count { it.delete() } ?: 0
        }
        done("Removed $n unused images")
    }

    fun deleteAll(ctx: Context, done: () -> Unit) = viewModelScope.launch {
        c.repo.deleteAllUserData()
        c.settings.reset()
        c.secrets.clear()
        withContext(Dispatchers.IO) { File(ctx.filesDir, "bg").deleteRecursively() }
        WidgetUpdater.updateAll(ctx.applicationContext)
        done()
    }
}
