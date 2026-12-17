package com.aura.widgets.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.aura.widgets.MainActivity
import com.aura.widgets.core.model.ClickAction

object Actions {
    const val ACTION_REFRESH = "com.aura.widgets.action.REFRESH"
    private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

    /** Builds the intent for an action, or null when nothing sensible can be launched. */
    fun intentFor(ctx: Context, a: ClickAction): Intent? = when (a.kind) {
        "open_aura" -> Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        "app" -> ctx.packageManager.getLaunchIntentForPackage(a.target)
        "settings" -> settingsIntent(ctx, a.target)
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
        else -> intentFor(ctx, a)?.let { PendingIntent.getActivity(ctx, requestCode, it, FLAGS) }
    }
}
