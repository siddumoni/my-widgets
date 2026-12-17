package com.aura.widgets.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.aura.widgets.AuraApp
import com.aura.widgets.data.AppSettings
import com.aura.widgets.ui.AuraTheme
import com.aura.widgets.ui.DesignCard
import kotlinx.coroutines.launch

/** Lets the user pick which saved design a widget instance shows (also used for reconfiguring). */
class ConfigureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        val c = (application as AuraApp).container
        lifecycleScope.launch { c.repo.seedTemplates() }
        setContent {
            val s by c.settings.flow.collectAsState(AppSettings())
            val designs by c.repo.observeAll().collectAsState(emptyList())
            AuraTheme(s) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Choose a design", style = MaterialTheme.typography.headlineMedium)
                        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(designs, key = { it.id }) { item ->
                                DesignCard(item, onClick = {
                                    lifecycleScope.launch {
                                        c.repo.bind(id, item.id)
                                        WidgetUpdater.updateIds(applicationContext, intArrayOf(id))
                                        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                                        finish()
                                    }
                                }, onFavorite = { lifecycleScope.launch { c.repo.setFavorite(item.id, !item.favorite) } })
                            }
                        }
                    }
                }
            }
        }
    }
}
