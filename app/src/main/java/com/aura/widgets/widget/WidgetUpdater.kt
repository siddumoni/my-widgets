package com.aura.widgets.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.os.BundleCompat
import com.aura.widgets.AuraApp
import com.aura.widgets.R
import com.aura.widgets.core.model.ElementType
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.render.LiveText
import com.aura.widgets.core.render.WidgetRenderer
import kotlin.math.sqrt

object WidgetUpdater {
    private val providers: List<Class<out BaseAuraProvider>> = listOf(
        AuraWidget2x2::class.java, AuraWidget4x2::class.java, AuraWidget4x1::class.java, AuraWidget4x4::class.java,
    )

    private const val GRID = 6
    private const val MAX_PIXELS = 900_000f

    fun allIds(ctx: Context): Map<Int, Class<out BaseAuraProvider>> {
        val awm = AppWidgetManager.getInstance(ctx)
        val out = LinkedHashMap<Int, Class<out BaseAuraProvider>>()
        providers.forEach { cls -> awm.getAppWidgetIds(ComponentName(ctx, cls)).forEach { out[it] = cls } }
        return out
    }

    fun hasAnyWidgets(ctx: Context) = allIds(ctx).isNotEmpty()

    suspend fun updateAll(ctx: Context, forceWeather: Boolean = false) {
        val ids = allIds(ctx)
        if (ids.isNotEmpty() && usesWeather(ctx, ids.keys)) com.aura.widgets.data.WeatherRepository.refresh(ctx, force = forceWeather)
        ids.forEach { (id, cls) -> updateOne(ctx, id, cls) }
    }

    private suspend fun usesWeather(ctx: Context, ids: Set<Int>): Boolean {
        val repo = (ctx.applicationContext as AuraApp).container.repo
        return ids.any { id ->
            repo.boundDesignId(id)?.let { repo.get(it) }?.design?.elements?.any { it.type.name.startsWith("WEATHER") } == true
        }
    }

    suspend fun updateIds(ctx: Context, ids: IntArray) {
        val map = allIds(ctx)
        ids.forEach { id -> map[id]?.let { updateOne(ctx, id, it) } }
    }

    suspend fun updateForDesign(ctx: Context, designId: String) {
        val repo = (ctx.applicationContext as AuraApp).container.repo
        val bound = repo.allBindings().filter { it.designId == designId }.map { it.appWidgetId }.toSet()
        allIds(ctx).filterKeys { it in bound }.forEach { (id, cls) -> updateOne(ctx, id, cls) }
    }

    private suspend fun updateOne(ctx: Context, id: Int, cls: Class<out BaseAuraProvider>) {
        try {
            val awm = AppWidgetManager.getInstance(ctx)
            awm.updateAppWidget(id, build(ctx, awm, id, cls))
        } catch (_: Exception) {
            // A failed render keeps the previous widget content visible.
        }
    }

    private suspend fun build(ctx: Context, awm: AppWidgetManager, id: Int, cls: Class<out BaseAuraProvider>): RemoteViews {
        val repo = (ctx.applicationContext as AuraApp).container.repo
        var designId = repo.boundDesignId(id)
        var design = designId?.let { repo.get(it) }?.design
        if (design == null) {
            repo.seedTemplates()
            val pick = Pinning.consumePending(ctx)?.takeIf { repo.get(it) != null }
                ?: cls.getDeclaredConstructor().newInstance().defaultTemplateId
            design = repo.get(pick)?.design
            if (design != null) repo.bind(id, pick)
        }
        val d = design ?: return RemoteViews(ctx.packageName, R.layout.widget_loading)

        val sizes = sizesFor(awm.getAppWidgetOptions(id), d)
        return if (sizes.size == 1) {
            buildFor(ctx, d, id, sizes[0])
        } else {
            RemoteViews(sizes.associateWith { buildFor(ctx, d, id, it) })
        }
    }

    private fun sizesFor(options: Bundle, d: WidgetDesign): List<SizeF> {
        val list = BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        if (!list.isNullOrEmpty()) {
            val sorted = list.sortedBy { it.width * it.height }
            val picks = if (sorted.size == 1) sorted else listOf(sorted.first(), sorted.last())
            return picks.distinct().filter { it.width > 0 && it.height > 0 }.ifEmpty { listOf(SizeF(d.widthDp.toFloat(), d.heightDp.toFloat())) }
        }
        val w = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val h = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return if (w > 0 && h > 0) listOf(SizeF(w.toFloat(), h.toFloat())) else listOf(SizeF(d.widthDp.toFloat(), d.heightDp.toFloat()))
    }

    private fun buildFor(ctx: Context, d: WidgetDesign, id: Int, size: SizeF): RemoteViews {
        val dm = ctx.resources.displayMetrics
        var density = dm.density
        var wPx = size.width * density
        var hPx = size.height * density
        val px = wPx * hPx
        if (px > MAX_PIXELS) {
            val s = sqrt(MAX_PIXELS / px)
            density *= s; wPx *= s; hPx *= s
        }
        val res = WidgetRenderer.render(ctx, d, wPx.toInt(), hPx.toInt(), density, drawLive = false)
        val rv = RemoteViews(ctx.packageName, R.layout.widget_root)
        rv.setImageViewBitmap(R.id.bg, res.bitmap)

        res.live.forEach { rv.addView(R.id.overlay, liveView(ctx, it)) }

        Actions.pendingIntent(ctx, d.action, id * 100)?.let { rv.setOnClickPendingIntent(R.id.root, it) }

        // Per-element click targets: a 6x6 grid of transparent cells; the topmost element wins.
        res.hits.forEachIndexed { n, hit ->
            val pi = Actions.pendingIntent(ctx, hit.element.action, id * 100 + 1 + n) ?: return@forEachIndexed
            for (r in 0 until GRID) for (c in 0 until GRID) {
                val cx = (c + 0.5f) / GRID
                val cy = (r + 0.5f) / GRID
                if (cx in hit.left..hit.right && cy in hit.top..hit.bottom) {
                    rv.setOnClickPendingIntent(cellId(ctx, r, c), pi)
                }
            }
        }
        return rv
    }

    private fun cellId(ctx: Context, r: Int, c: Int): Int =
        ctx.resources.getIdentifier("cell_${r}_$c", "id", ctx.packageName)

    private fun liveView(ctx: Context, l: LiveText): RemoteViews {
        val e = l.element
        val layout = when {
            e.family == "mono" -> R.layout.widget_clock_mono
            e.family == "serif" -> R.layout.widget_clock_serif
            e.family == "condensed" -> R.layout.widget_clock_condensed
            e.weight <= 300 -> R.layout.widget_clock_light
            e.weight >= 800 -> R.layout.widget_clock_black
            e.weight >= 500 -> R.layout.widget_clock_medium
            else -> R.layout.widget_clock_sans
        }
        val tv = RemoteViews(ctx.packageName, layout)
        tv.setCharSequence(R.id.tc, "setFormat12Hour", l.pattern)
        tv.setCharSequence(R.id.tc, "setFormat24Hour", l.pattern)
        if (l.tz.isNotBlank()) tv.setString(R.id.tc, "setTimeZone", l.tz)
        tv.setTextViewTextSize(R.id.tc, TypedValue.COMPLEX_UNIT_DIP, l.sizeDp)
        tv.setTextColor(R.id.tc, l.color)
        tv.setViewLayoutMargin(R.id.tc, RemoteViews.MARGIN_START, l.xDp, TypedValue.COMPLEX_UNIT_DIP)
        tv.setViewLayoutMargin(R.id.tc, RemoteViews.MARGIN_TOP, l.yDp, TypedValue.COMPLEX_UNIT_DIP)
        return tv
    }

    /** True when the design contains an element type that needs live data. */
    fun needsPeriodicRefresh(d: WidgetDesign) = d.elements.any { it.type != ElementType.TEXT && it.type != ElementType.SHAPE && it.type != ElementType.ICON }
}
