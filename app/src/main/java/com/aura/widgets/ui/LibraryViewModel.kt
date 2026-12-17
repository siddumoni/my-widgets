package com.aura.widgets.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.widgets.AuraApp
import com.aura.widgets.data.AppSettings
import com.aura.widgets.data.DesignItem
import com.aura.widgets.widget.Pinning
import com.aura.widgets.widget.WidgetUpdater
import java.util.UUID
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(app: AuraApp) : ViewModel() {
    private val c = app.container

    val designs: StateFlow<List<DesignItem>> =
        c.repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val settings: StateFlow<AppSettings> =
        c.settings.flow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    // Explore filters shared with Home category shortcuts.
    var query by mutableStateOf("")
    var category by mutableStateOf("All")
    var gridMode by mutableStateOf(true)

    fun toggleFavorite(item: DesignItem) = viewModelScope.launch { c.repo.setFavorite(item.id, !item.favorite) }

    fun delete(item: DesignItem, ctx: Context) = viewModelScope.launch {
        c.repo.delete(item.id)
        WidgetUpdater.updateAll(ctx.applicationContext)
    }

    fun duplicate(item: DesignItem) = viewModelScope.launch {
        c.repo.save(item.design.copy(id = "user_" + UUID.randomUUID().toString().take(8), name = item.design.name + " copy"))
    }

    fun addToHome(ctx: Context, item: DesignItem) {
        val ok = Pinning.request(ctx, item.design)
        if (!ok) {
            Toast.makeText(
                ctx,
                "This launcher can't pin widgets directly. Long-press your home screen > Widgets > Aura Widgets, then pick “${item.design.name}” when asked.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
