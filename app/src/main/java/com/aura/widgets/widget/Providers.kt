package com.aura.widgets.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aura.widgets.AuraApp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private fun BroadcastReceiver.async(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

abstract class BaseAuraProvider : AppWidgetProvider() {
    abstract val defaultTemplateId: String

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext
        async { WidgetUpdater.updateIds(app, appWidgetIds) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        val app = context.applicationContext
        async { WidgetUpdater.updateIds(app, intArrayOf(appWidgetId)) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val app = context.applicationContext as AuraApp
        async { appWidgetIds.forEach { app.container.repo.unbind(it) } }
    }

    override fun onEnabled(context: Context) {
        val app = context.applicationContext as AuraApp
        async { RefreshScheduler.schedule(app, app.container.settings.current().refreshMinutes) }
    }

    override fun onDisabled(context: Context) {
        if (!WidgetUpdater.hasAnyWidgets(context)) RefreshScheduler.cancel(context)
    }
}

class AuraWidget2x2 : BaseAuraProvider() { override val defaultTemplateId = "tpl_minimal_clock" }
class AuraWidget4x2 : BaseAuraProvider() { override val defaultTemplateId = "tpl_glass_dash" }
class AuraWidget4x1 : BaseAuraProvider() { override val defaultTemplateId = "tpl_gradient_wide" }
class AuraWidget4x4 : BaseAuraProvider() { override val defaultTemplateId = "tpl_data_rings" }

/** Battery / power events (allowed in the manifest) and manual refresh taps refresh widgets without polling. */
class EventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        async { WidgetUpdater.updateAll(app, forceWeather = intent.action == Actions.ACTION_REFRESH) }
    }
}

object RefreshScheduler {
    private const val NAME = "aura_widget_refresh"

    fun schedule(ctx: Context, minutes: Int) {
        val every = minutes.coerceAtLeast(15).toLong()
        val req = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(every, TimeUnit.MINUTES).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(NAME)
    }
}

class WidgetRefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}

/** Tick a checklist item from the home screen. */
class TodoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ref = intent.getStringExtra("ref") ?: return
        val parts = ref.split("|")
        if (parts.size != 3) return
        val app = context.applicationContext as AuraApp
        async {
            val repo = app.container.repo
            val item = repo.get(parts[0]) ?: return@async
            val idx = parts[2].toIntOrNull() ?: return@async
            val updated = item.design.copy(elements = item.design.elements.map {
                if (it.id == parts[1]) it.copy(text = com.aura.widgets.core.model.Todo.toggle(it.text, idx)) else it
            })
            repo.save(updated, builtIn = item.builtIn, favorite = item.favorite)
            WidgetUpdater.updateForDesign(app, updated.id)
        }
    }
}

/** Transport buttons on media widgets. */
class MediaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val cmd = intent.getStringExtra("cmd") ?: return
        val app = context.applicationContext as AuraApp
        async {
            com.aura.widgets.media.MediaState.send(app, cmd)
            kotlinx.coroutines.delay(400)
            WidgetUpdater.updateAll(app)
        }
    }
}
