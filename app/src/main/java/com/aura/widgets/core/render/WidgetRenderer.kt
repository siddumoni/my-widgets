package com.aura.widgets.core.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import com.aura.widgets.core.model.ColorRef
import com.aura.widgets.core.model.Element
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A CLOCK/DATE element that is drawn live by the launcher (TextClock) instead of baked into the bitmap. */
class LiveText(
    val element: Element,
    val xDp: Float,
    val yDp: Float,
    val sizeDp: Float,
    val color: Int,
    val pattern: String,
    val tz: String = "",
)

/** Click region as fractions of the whole widget. */
class Hit(val element: Element, val left: Float, val top: Float, val right: Float, val bottom: Float)

class RenderResult(val bitmap: Bitmap, val live: List<LiveText>, val hits: List<Hit>)

object Fonts {
    fun typeface(family: String, weight: Int, italic: Boolean): Typeface {
        val name = when (family) {
            "serif" -> "serif"
            "mono" -> "monospace"
            "condensed" -> "sans-serif-condensed"
            "cursive" -> "cursive"
            else -> "sans-serif"
        }
        return Typeface.create(Typeface.create(name, Typeface.NORMAL), weight.coerceIn(1, 1000), italic)
    }
}

/**
 * Single rendering path for home-screen widgets and in-app previews.
 * Home-screen output is a bitmap plus live TextClock overlays (so clocks tick with no wake-ups).
 */
object WidgetRenderer {

    fun render(
        ctx: Context,
        d: WidgetDesign,
        wPx: Int,
        hPx: Int,
        density: Float,
        drawLive: Boolean,
        now: Long = System.currentTimeMillis(),
    ): RenderResult {
        val w = wPx.coerceAtLeast(2)
        val h = hPx.coerceAtLeast(2)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val full = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val corner = min(d.cornerDp * density, min(w, h) / 2f)
        c.clipPath(Path().apply { addRoundRect(full, corner, corner, Path.Direction.CW) })

        drawBackground(ctx, c, d, full)
        if (d.borderDp > 0f) {
            val bw = d.borderDp * density
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = bw; color = Palette.resolve(ctx, d.border)
            }
            c.drawRoundRect(RectF(bw / 2, bw / 2, w - bw / 2, h - bw / 2), corner, corner, p)
        }

        val pad = d.paddingDp * density
        val content = RectF(pad, pad, w - pad, h - pad)
        val live = ArrayList<LiveText>()
        val hits = ArrayList<Hit>()
        val is24 = DateFormat.is24HourFormat(ctx)

        for (e in d.elements) {
            if (!e.visible) continue
            val r = RectF(
                content.left + e.x * content.width(),
                content.top + e.y * content.height(),
                content.left + (e.x + e.w) * content.width(),
                content.top + (e.y + e.h) * content.height(),
            )
            try {
                drawElement(ctx, c, e, r, density, drawLive, is24, now, live)
            } catch (_: Exception) {
                // One broken element must never blank the whole widget.
            }
            if (e.type == ElementType.TODO) {
                val n = com.aura.widgets.core.model.Todo.parse(e.text).size.coerceIn(1, 6)
                for (i in 0 until n) {
                    val rowH = r.height() / n
                    hits += Hit(e.copy(action = com.aura.widgets.core.model.ClickAction("todo", "${d.id}|${e.id}|$i")),
                        r.left / w, (r.top + i * rowH) / h, r.right / w, (r.top + (i + 1) * rowH) / h)
                }
            } else if (e.action.kind != "none") {
                hits += Hit(e, r.left / w, r.top / h, r.right / w, r.bottom / h)
            }
        }
        return RenderResult(bmp, live, hits)
    }

    private fun drawBackground(ctx: Context, c: Canvas, d: WidgetDesign, full: RectF) {
        val bg = d.background
        val a = (bg.alpha * 255).toInt().coerceIn(0, 255)
        if (a > 0) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            when {
                bg.kind == "image" && bg.imageFile.isNotBlank() -> {
                    val f = File(File(ctx.filesDir, "bg"), bg.imageFile)
                    val src = if (f.exists()) BitmapFactory.decodeFile(f.path) else null
                    if (src != null) {
                        val scale = maxOf(full.width() / src.width, full.height() / src.height)
                        val dw = src.width * scale
                        val dh = src.height * scale
                        val dst = RectF(
                            full.centerX() - dw / 2, full.centerY() - dh / 2,
                            full.centerX() + dw / 2, full.centerY() + dh / 2,
                        )
                        p.alpha = a
                        c.drawBitmap(src, null, dst, p)
                        src.recycle()
                    } else {
                        p.color = Palette.resolve(ctx, bg.colors.first()); p.alpha = a
                        c.drawRect(full, p)
                    }
                }
                bg.kind == "gradient" && bg.colors.size >= 2 -> {
                    val rad = Math.toRadians(bg.angle.toDouble())
                    val dx = (cos(rad) * full.width() / 2).toFloat()
                    val dy = (sin(rad) * full.height() / 2).toFloat()
                    val colors = bg.colors.map { Palette.resolve(ctx, it) }.toIntArray()
                    p.shader = LinearGradient(
                        full.centerX() - dx, full.centerY() - dy, full.centerX() + dx, full.centerY() + dy,
                        colors, null, Shader.TileMode.CLAMP,
                    )
                    p.alpha = a
                    c.drawRect(full, p)
                }
                else -> {
                    p.color = Palette.resolve(ctx, bg.colors.first()); p.alpha = a
                    c.drawRect(full, p)
                }
            }
        }
        val ov = Palette.resolve(ctx, bg.overlay)
        if ((ov ushr 24) > 0) c.drawRect(full, Paint().apply { color = ov })
    }

    fun patternFor(e: Element, is24: Boolean): String = when {
        e.format.isNotBlank() -> e.format
        e.type == ElementType.CLOCK -> if (is24) "HH:mm" else "h:mm"
        else -> "EEE, d MMM"
    }

    private fun textFor(ctx: Context, e: Element): String? = when (e.type) {
        ElementType.TEXT -> e.text
        ElementType.BATTERY_PERCENT -> "${DeviceData.battery(ctx).percent}%"
        ElementType.BATTERY_STATUS -> DeviceData.battery(ctx).let {
            val s = when {
                it.full -> "Full"
                it.charging -> "Charging"
                else -> "On battery"
            }
            if (it.tempC != null) "$s · ${it.tempC.toInt()}°C" else s
        }
        ElementType.STORAGE_TEXT -> DeviceData.storage().let {
            "${DeviceData.formatBytes(it.freeBytes)} free"
        }
        ElementType.NETWORK -> DeviceData.network(ctx)
        ElementType.DEVICE_MODEL -> DeviceData.deviceModel()
        ElementType.ANDROID_VERSION -> DeviceData.androidVersion()
        ElementType.RAM_TEXT -> DeviceData.memory(ctx).let {
            "${DeviceData.formatBytes(it.totalBytes - it.availBytes)} / ${DeviceData.formatBytes(it.totalBytes)}"
        }
        ElementType.UPTIME -> DeviceData.uptime()
        ElementType.CPU_ABI -> DeviceData.cpuAbi()
        ElementType.COUNTDOWN -> com.aura.widgets.core.model.Countdown.text(e.text, java.time.LocalDate.now())
        ElementType.CALENDAR_NEXT -> com.aura.widgets.data.CalendarData.upcoming(ctx, 1).let { if (it == null) "Allow calendar access in Aura" else it.firstOrNull() ?: "No upcoming events" }
        ElementType.MEDIA_TITLE -> com.aura.widgets.media.MediaState.read(ctx).title.ifBlank { "Nothing playing" }
        ElementType.MEDIA_ARTIST -> com.aura.widgets.media.MediaState.read(ctx).artist
        ElementType.WEATHER_TEMP -> com.aura.widgets.data.WeatherRepository.cached(ctx)?.let { "${it.temp.toInt()}°" } ?: "--°"
        ElementType.WEATHER_CONDITION -> com.aura.widgets.data.WeatherRepository.cached(ctx)?.let { com.aura.widgets.core.weather.WeatherParser.describe(it.code) } ?: "Set weather location"
        ElementType.WEATHER_DETAIL -> com.aura.widgets.data.WeatherRepository.cached(ctx)?.let { "${it.humidity}% humidity · ${it.wind.toInt()} ${it.windUnit}" } ?: ""
        ElementType.WEATHER_FORECAST -> com.aura.widgets.data.WeatherRepository.cached(ctx)?.let { com.aura.widgets.core.weather.WeatherParser.forecastLine(it) } ?: ""
        ElementType.WEATHER_PLACE -> com.aura.widgets.data.WeatherRepository.cached(ctx)?.place?.substringBefore(",") ?: ""
        else -> null
    }

    private fun drawElement(
        ctx: Context, c: Canvas, e: Element, r: RectF, density: Float,
        drawLive: Boolean, is24: Boolean, now: Long, live: MutableList<LiveText>,
    ) {
        val color = withAlpha(Palette.resolve(ctx, e.color), e.alpha)
        val color2 = withAlpha(Palette.resolve(ctx, e.color2), e.alpha)
        when (e.type) {
            ElementType.CLOCK, ElementType.DATE -> {
                val pattern = patternFor(e, is24)
                val sample = try { SimpleDateFormat(pattern, Locale.getDefault()).also { f -> if (e.tz.isNotBlank()) f.timeZone = java.util.TimeZone.getTimeZone(e.tz) }.format(Date(now)) } catch (_: Exception) { "" }
                if (drawLive) {
                    drawText(c, sample, r, e, color)
                } else {
                    val size = r.height() * e.fontScale
                    val paint = textPaint(e, size, color)
                    val widest = sample.let { paint.measureText(if (e.type == ElementType.CLOCK) "00:00" else it) }
                    val fitted = if (widest > r.width() && widest > 0f) size * r.width() / widest else size
                    paint.textSize = fitted
                    val tw = paint.measureText(sample)
                    val fm = paint.fontMetrics
                    val th = fm.descent - fm.ascent
                    val x = r.left + when (e.align) { "center" -> (r.width() - tw) / 2f; "end" -> r.width() - tw; else -> 0f }
                    val y = r.centerY() - th / 2f
                    live += LiveText(e, x / density, y / density, fitted / density, color, pattern, e.tz)
                }
            }
            ElementType.BATTERY_BAR -> drawBar(c, r, e, DeviceData.battery(ctx).percent / 100f, color, color2, density)
            ElementType.STORAGE_BAR -> drawBar(c, r, e, DeviceData.storage().usedFraction, color, color2, density)
            ElementType.BATTERY_RING -> drawRing(c, r, e, DeviceData.battery(ctx).percent / 100f, color, color2)
            ElementType.STORAGE_RING -> drawRing(c, r, e, DeviceData.storage().usedFraction, color, color2)
            ElementType.NOTE -> drawLines(c, e.text.lines().filter { it.isNotBlank() }.ifEmpty { listOf("Tap to edit in Studio") }, r, e, color)
            ElementType.CALENDAR_AGENDA -> drawLines(c, com.aura.widgets.data.CalendarData.upcoming(ctx, 3).let { it ?: listOf("Allow calendar access in Aura") }.ifEmpty { listOf("No upcoming events") }, r, e, color)
            ElementType.TODO -> drawTodo(c, r, e, color, color2)
            ElementType.MEDIA_ART -> drawMediaArt(ctx, c, r, e)
            ElementType.SHAPE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                if (e.shape == "circle") c.drawOval(r, p)
                else c.drawRoundRect(r, e.radiusDp * density, e.radiusDp * density, p)
            }
            ElementType.ICON -> IconPainter.draw(c, e.text, r, color)
            ElementType.APP_ICON -> drawAppIcon(ctx, c, e, r, density)
            else -> textFor(ctx, e)?.let { drawText(c, it, r, e, color) }
        }
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        if (alpha >= 1f) return color
        val a = ((color ushr 24) * alpha).toInt().coerceIn(0, 255)
        return (a shl 24) or (color and 0x00FFFFFF)
    }

    private fun textPaint(e: Element, size: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Fonts.typeface(e.family, e.weight, e.italic)
        letterSpacing = e.letterSpacing
    }

    private fun drawText(c: Canvas, raw: String, r: RectF, e: Element, color: Int) {
        if (raw.isEmpty()) return
        val text = if (e.caps) raw.uppercase() else raw
        val paint = textPaint(e, r.height() * e.fontScale, color)
        val width = paint.measureText(text)
        if (width > r.width() && width > 0f) paint.textSize = (paint.textSize * r.width() / width).coerceAtLeast(6f)
        val tw = paint.measureText(text)
        val x = when (e.align) { "center" -> r.left + (r.width() - tw) / 2f; "end" -> r.right - tw; else -> r.left }
        val fm = paint.fontMetrics
        val baseline = r.centerY() - (fm.ascent + fm.descent) / 2f
        c.drawText(text, x, baseline, paint)
    }

    private fun drawBar(c: Canvas, r: RectF, e: Element, fraction: Float, color: Int, track: Int, density: Float) {
        val radius = if (e.radiusDp > 0f) e.radiusDp * density else r.height() / 2f
        c.drawRoundRect(r, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = track })
        val fw = r.width() * fraction.coerceIn(0f, 1f)
        if (fw > 0f) {
            val fill = RectF(r.left, r.top, r.left + maxOf(fw, minOf(r.height(), r.width())), r.bottom)
            if (fraction <= 0.001f) return
            c.drawRoundRect(fill.also { if (it.right > r.right) it.right = r.right }, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        }
    }

    private fun drawRing(c: Canvas, r: RectF, e: Element, fraction: Float, color: Int, track: Int) {
        val side = min(r.width(), r.height())
        val sw = side * 0.13f
        val box = RectF(r.centerX() - side / 2 + sw / 2, r.centerY() - side / 2 + sw / 2, r.centerX() + side / 2 - sw / 2, r.centerY() + side / 2 - sw / 2)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
        p.color = track
        c.drawArc(box, 0f, 360f, false, p)
        p.color = color
        c.drawArc(box, -90f, 360f * fraction.coerceIn(0f, 1f), false, p)
        if (e.text != "nolabel") {
            val label = "${(fraction * 100).toInt()}"
            val tp = textPaint(e, side * 0.34f * (e.fontScale / 0.7f), color)
            val tw = tp.measureText(label)
            val fm = tp.fontMetrics
            c.drawText(label, r.centerX() - tw / 2, r.centerY() - (fm.ascent + fm.descent) / 2, tp)
        }
    }

    private fun drawAppIcon(ctx: Context, c: Canvas, e: Element, r: RectF, density: Float) {
        val side = min(r.width(), r.height())
        val box = RectF(r.centerX() - side / 2, r.centerY() - side / 2, r.centerX() + side / 2, r.centerY() + side / 2)
        val drawable = if (e.text.isBlank()) null else try { ctx.packageManager.getApplicationIcon(e.text) } catch (_: Exception) { null }
        if (drawable == null) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
            c.drawRoundRect(box, side * 0.28f, side * 0.28f, p)
            IconPainter.draw(c, "apps", RectF(box.left + side * 0.2f, box.top + side * 0.2f, box.right - side * 0.2f, box.bottom - side * 0.2f), 0x99FFFFFF.toInt())
            return
        }
        c.save()
        val rad = if (e.radiusDp > 0f) e.radiusDp * density else 0f
        if (rad > 0f) c.clipPath(Path().apply { addRoundRect(box, rad, rad, Path.Direction.CW) })
        drawable.setBounds(box.left.toInt(), box.top.toInt(), box.right.toInt(), box.bottom.toInt())
        drawable.alpha = (e.alpha * 255).toInt().coerceIn(0, 255)
        drawable.draw(c)
        c.restore()
    }

    private fun drawLines(c: Canvas, lines: List<String>, r: RectF, e: Element, color: Int) {
        val rowH = r.height() / lines.size.coerceAtLeast(1)
        lines.forEachIndexed { i, l -> drawText(c, l, RectF(r.left, r.top + i * rowH, r.right, r.top + (i + 1) * rowH), e, color) }
    }

    private fun drawTodo(c: Canvas, r: RectF, e: Element, color: Int, track: Int) {
        val items = com.aura.widgets.core.model.Todo.parse(e.text).ifEmpty { listOf(com.aura.widgets.core.model.Todo.Item(false, "Add items in Studio")) }.take(6)
        val rowH = r.height() / items.size.coerceAtLeast(1)
        items.forEachIndexed { i, it ->
            val row = RectF(r.left, r.top + i * rowH, r.right, r.top + (i + 1) * rowH)
            val box = rowH * e.fontScale * 0.8f
            val bx = row.left + box / 2
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = box * 0.12f; this.color = if (it.done) color else track }
            c.drawCircle(bx, row.centerY(), box / 2, ring)
            if (it.done) c.drawCircle(bx, row.centerY(), box * 0.26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
            val textRect = RectF(row.left + box * 1.5f, row.top, row.right, row.bottom)
            val dim = if (it.done) withAlpha(color, 0.5f) else color
            val p = textPaint(e, rowH * e.fontScale, dim).apply { if (it.done) flags = flags or Paint.STRIKE_THRU_TEXT_FLAG }
            val tw = p.measureText(it.text)
            if (tw > textRect.width() && tw > 0f) p.textSize = (p.textSize * textRect.width() / tw).coerceAtLeast(6f)
            val fm = p.fontMetrics
            c.drawText(it.text, textRect.left, textRect.centerY() - (fm.ascent + fm.descent) / 2f, p)
        }
    }

    private fun drawMediaArt(ctx: Context, c: Canvas, r: RectF, e: Element) {
        val side = min(r.width(), r.height())
        val box = RectF(r.centerX() - side / 2, r.centerY() - side / 2, r.centerX() + side / 2, r.centerY() + side / 2)
        val bmp = com.aura.widgets.media.MediaState.art(ctx)
        c.save()
        c.clipPath(Path().apply { addRoundRect(box, e.radiusDp * 3f, e.radiusDp * 3f, Path.Direction.CW) })
        if (bmp != null) c.drawBitmap(bmp, null, box, Paint(Paint.ANTI_ALIAS_FLAG)) else {
            c.drawRect(box, Paint().apply { color = 0x33FFFFFF })
            IconPainter.draw(c, "volume", RectF(box.left + side * 0.25f, box.top + side * 0.25f, box.right - side * 0.25f, box.bottom - side * 0.25f), 0x99FFFFFF.toInt())
        }
        c.restore()
    }
}
