package com.aura.widgets.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.DateFormat
import java.util.Date

/** Reads upcoming instances from the on-device calendar provider; only when the user granted READ_CALENDAR. */
object CalendarData {
    fun granted(ctx: Context) = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun upcoming(ctx: Context, limit: Int): List<String>? {
        if (!granted(ctx)) return null
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now); ContentUris.appendId(it, now + 7 * 86_400_000L)
        }.build()
        val out = ArrayList<String>()
        try {
            ctx.contentResolver.query(
                uri, arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY),
                null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                val tf = DateFormat.getTimeInstance(DateFormat.SHORT)
                val df = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
                val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(Date(now))
                while (c.moveToNext() && out.size < limit) {
                    val title = c.getString(0)?.takeIf { it.isNotBlank() } ?: "(No title)"
                    val begin = c.getLong(1)
                    val allDay = c.getInt(2) == 1
                    val sameDay = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(Date(begin)) == today
                    val whenText = if (allDay) (if (sameDay) "All day" else df.format(Date(begin))) else (if (sameDay) tf.format(Date(begin)) else df.format(Date(begin)) + " " + tf.format(Date(begin)))
                    out += "$whenText · $title"
                }
            }
        } catch (_: SecurityException) { return null }
        return out
    }
}
