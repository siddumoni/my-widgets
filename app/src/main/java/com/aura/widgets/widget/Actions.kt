package com.aura.widgets.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import com.aura.widgets.MainActivity
import com.aura.widgets.core.model.ClickAction

object Actions {
    const val ACTION_REFRESH = "com.aura.widgets.action.REFRESH"
    const val ACTION_TODO = "com.aura.widgets.action.TODO"
    const val ACTION_MEDIA = "com.aura.widgets.action.MEDIA"
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    /** Builds the intent for an action, or null when nothing sensible can be launched. */
    fun intentFor(ctx: Context, a: ClickAction): Intent? = when (a.kind) {
        "open_aura" -> Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        "app" -> ctx.packageManager.getLaunchIntentForPackage(a.target)
        "settings" -> settingsIntent(ctx, a.target)
        "clock" -> Intent(if (a.target == "alarms") AlarmClock.ACTION_SHOW_ALARMS else AlarmClock.ACTION_SHOW_TIMERS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        "calculator" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        "url" -> if (a.target.startsWith("https://") || a.target.startsWith("http://")) {
            Intent(Intent.ACTION_VIEW, Uri.parse(a.target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else null
        else -> null
    }

    /** Verifies the settings screen exists on this device; falls back to main Settings. */
    fun settingsIntent(ctx: Context, action: String): Intent {
        val i = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (i.resolveActivity(ctx.packageManager) != null) i
        else Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun pendingIntent(ctx: Context, a: ClickAction, requestCode: Int): PendingIntent? = when (a.kind) {
        "none" -> null
        "refresh" -> PendingIntent.getBroadcast(
            ctx, requestCode,
            Intent(ACTION_REFRESH).setPackage(ctx.packageName),
            FLAGS,
        )
        "todo" -> PendingIntent.getBroadcast(
            ctx, requestCode,
            Intent(ACTION_TODO).setPackage(ctx.packageName).putExtra("ref", a.target),
            FLAGS,
        )
        "media" -> PendingIntent.getBroadcast(
            ctx, requestCode,
            Intent(ACTION_MEDIA).setPackage(ctx.packageName).putExtra("cmd", a.target),
            FLAGS,
        )
        else -> intentFor(ctx, a)?.let { PendingIntent.getActivity(ctx, requestCode, it, FLAGS) }
    }
}
