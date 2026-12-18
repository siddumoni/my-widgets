package com.aura.widgets.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.aura.widgets.AuraApp
import com.aura.widgets.widget.WidgetUpdater
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class MediaInfo(val title: String = "", val artist: String = "", val playing: Boolean = false, val hasAccess: Boolean = false)

/** Reads the active media session. Needs the user to grant Notification access (official MediaSessionManager requirement). */
object MediaState {
    private fun listener(ctx: Context) = ComponentName(ctx, AuraNotificationListener::class.java)

    fun hasAccess(ctx: Context): Boolean =
        Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")
            ?.split(":")?.any { ComponentName.unflattenFromString(it) == listener(ctx) } == true

    private fun controller(ctx: Context): MediaController? {
        if (!hasAccess(ctx)) return null
        return try {
            val msm = ctx.getSystemService(MediaSessionManager::class.java)
            val all = msm.getActiveSessions(listener(ctx))
            all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull()
        } catch (_: SecurityException) { null }
    }

    fun read(ctx: Context): MediaInfo {
        if (!hasAccess(ctx)) return MediaInfo(title = "Allow notification access in Aura")
        val c = controller(ctx) ?: return MediaInfo(hasAccess = true)
        val m = c.metadata
        return MediaInfo(
            title = m?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = (m?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)).orEmpty(),
            playing = c.playbackState?.state == PlaybackState.STATE_PLAYING,
            hasAccess = true,
        )
    }

    fun art(ctx: Context): Bitmap? {
        val m = controller(ctx)?.metadata ?: return null
        return m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART)
    }

    /** cmd: play_pause | next | prev. Returns false if there is no controllable session. */
    fun send(ctx: Context, cmd: String): Boolean {
        val c = controller(ctx) ?: return false
        val t = c.transportControls
        when (cmd) {
            "next" -> t.skipToNext()
            "prev" -> t.skipToPrevious()
            else -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) t.pause() else t.play()
        }
        return true
    }
}

/**
 * Exists so the user can grant Notification access, which Android requires to read media sessions.
 * Notification contents are never read or stored; posts/removals of media notifications only trigger a widget refresh.
 */
class AuraNotificationListener : NotificationListenerService() {
    private var pending: Job? = null

    private fun poke(sbn: StatusBarNotification) {
        if (sbn.notification.category != android.app.Notification.CATEGORY_TRANSPORT) return
        val app = applicationContext as AuraApp
        pending?.cancel()
        pending = app.container.appScope.launch {
            delay(600)
            WidgetUpdater.updateAll(app)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = poke(sbn)
    override fun onNotificationRemoved(sbn: StatusBarNotification) = poke(sbn)
}
