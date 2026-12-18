package com.aura.widgets.core.render

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/** Procedural glyphs so one renderer serves both home-screen widgets and Compose previews. */
object IconPainter {
    val keys = listOf(
        "wifi", "bluetooth", "battery", "flashlight", "settings", "volume", "brightness",
        "storage", "location", "moon", "apps", "clock", "phone", "rotate", "airplane",
        "play", "next", "prev", "calculator",
    )

    fun draw(c: Canvas, key: String, r: RectF, color: Int) {
        val s = minOf(r.width(), r.height())
        val cx = r.centerX()
        val cy = r.centerY()
        val l = cx - s / 2
        val t = cy - s / 2
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; style = Paint.Style.STROKE; strokeWidth = s * 0.09f
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }
        fun px(f: Float) = l + f * s
        fun py(f: Float) = t + f * s
        when (key) {
            "wifi" -> {
                for (i in 1..3) {
                    val rad = s * 0.16f * i + s * 0.04f
                    c.drawArc(RectF(cx - rad, py(0.82f) - rad, cx + rad, py(0.82f) + rad), 225f, 90f, false, stroke)
                }
                c.drawCircle(cx, py(0.8f), s * 0.05f, fill)
            }
            "bluetooth" -> {
                val p = Path().apply {
                    moveTo(px(0.25f), py(0.3f)); lineTo(px(0.75f), py(0.7f)); lineTo(px(0.5f), py(0.9f))
                    lineTo(px(0.5f), py(0.1f)); lineTo(px(0.75f), py(0.3f)); lineTo(px(0.25f), py(0.7f))
                }
                c.drawPath(p, stroke)
            }
            "battery" -> {
                val body = RectF(px(0.12f), py(0.3f), px(0.82f), py(0.7f))
                c.drawRoundRect(body, s * 0.08f, s * 0.08f, stroke)
                c.drawRect(RectF(px(0.85f), py(0.43f), px(0.92f), py(0.57f)), fill)
                c.drawRoundRect(RectF(px(0.2f), py(0.38f), px(0.55f), py(0.62f)), s * 0.03f, s * 0.03f, fill)
            }
            "flashlight" -> {
                c.drawRoundRect(RectF(px(0.32f), py(0.08f), px(0.68f), py(0.3f)), s * 0.05f, s * 0.05f, stroke)
                val p = Path().apply {
                    moveTo(px(0.32f), py(0.3f)); lineTo(px(0.68f), py(0.3f)); lineTo(px(0.62f), py(0.9f))
                    lineTo(px(0.38f), py(0.9f)); close()
                }
                c.drawPath(p, stroke)
            }
            "settings" -> {
                c.drawCircle(cx, cy, s * 0.17f, stroke)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    c.drawLine(
                        cx + (s * 0.3f * cos(a)).toFloat(), cy + (s * 0.3f * sin(a)).toFloat(),
                        cx + (s * 0.42f * cos(a)).toFloat(), cy + (s * 0.42f * sin(a)).toFloat(), stroke,
                    )
                }
                c.drawCircle(cx, cy, s * 0.3f, stroke)
            }
            "volume" -> {
                val p = Path().apply {
                    moveTo(px(0.12f), py(0.4f)); lineTo(px(0.3f), py(0.4f)); lineTo(px(0.5f), py(0.22f))
                    lineTo(px(0.5f), py(0.78f)); lineTo(px(0.3f), py(0.6f)); lineTo(px(0.12f), py(0.6f)); close()
                }
                c.drawPath(p, fill)
                c.drawArc(RectF(px(0.35f), py(0.33f), px(0.7f), py(0.67f)), -50f, 100f, false, stroke)
                c.drawArc(RectF(px(0.28f), py(0.2f), px(0.86f), py(0.8f)), -50f, 100f, false, stroke)
            }
            "brightness" -> {
                c.drawCircle(cx, cy, s * 0.17f, fill)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    c.drawLine(
                        cx + (s * 0.28f * cos(a)).toFloat(), cy + (s * 0.28f * sin(a)).toFloat(),
                        cx + (s * 0.4f * cos(a)).toFloat(), cy + (s * 0.4f * sin(a)).toFloat(), stroke,
                    )
                }
            }
            "storage" -> {
                c.drawOval(RectF(px(0.2f), py(0.15f), px(0.8f), py(0.38f)), stroke)
                c.drawLine(px(0.2f), py(0.27f), px(0.2f), py(0.73f), stroke)
                c.drawLine(px(0.8f), py(0.27f), px(0.8f), py(0.73f), stroke)
                c.drawArc(RectF(px(0.2f), py(0.62f), px(0.8f), py(0.85f)), 0f, 180f, false, stroke)
                c.drawArc(RectF(px(0.2f), py(0.38f), px(0.8f), py(0.62f)), 0f, 180f, false, stroke)
            }
            "location" -> {
                val p = Path().apply {
                    moveTo(cx, py(0.9f))
                    cubicTo(px(0.15f), py(0.55f), px(0.2f), py(0.1f), cx, py(0.1f))
                    cubicTo(px(0.8f), py(0.1f), px(0.85f), py(0.55f), cx, py(0.9f))
                }
                c.drawPath(p, stroke)
                c.drawCircle(cx, py(0.42f), s * 0.09f, fill)
            }
            "moon" -> {
                val p = Path().apply {
                    addArc(RectF(px(0.15f), py(0.15f), px(0.85f), py(0.85f)), 60f, 260f)
                    addArc(RectF(px(0.35f), py(0.1f), px(0.95f), py(0.7f)), 270f, -200f)
                }
                c.drawPath(p, stroke)
            }
            "apps" -> {
                val g = s * 0.2f
                for (i in 0..2) for (j in 0..2) {
                    val x = px(0.2f) + i * (g + s * 0.08f)
                    val y = py(0.2f) + j * (g + s * 0.08f)
                    c.drawRoundRect(RectF(x, y, x + g, y + g), g * 0.3f, g * 0.3f, fill)
                }
            }
            "clock" -> {
                c.drawCircle(cx, cy, s * 0.38f, stroke)
                c.drawLine(cx, cy, cx, py(0.28f), stroke)
                c.drawLine(cx, cy, px(0.68f), cy, stroke)
            }
            "phone" -> {
                c.drawRoundRect(RectF(px(0.3f), py(0.08f), px(0.7f), py(0.92f)), s * 0.1f, s * 0.1f, stroke)
                c.drawLine(px(0.44f), py(0.8f), px(0.56f), py(0.8f), stroke)
            }
            "rotate" -> {
                c.drawArc(RectF(px(0.18f), py(0.18f), px(0.82f), py(0.82f)), -30f, 270f, false, stroke)
                val p = Path().apply { moveTo(px(0.62f), py(0.1f)); lineTo(px(0.82f), py(0.2f)); lineTo(px(0.7f), py(0.38f)) }
                c.drawPath(p, stroke)
            }
            "airplane" -> {
                val p = Path().apply {
                    moveTo(px(0.1f), py(0.55f)); lineTo(px(0.45f), py(0.45f)); lineTo(px(0.55f), py(0.12f))
                    lineTo(px(0.65f), py(0.12f)); lineTo(px(0.62f), py(0.45f)); lineTo(px(0.9f), py(0.52f))
                    lineTo(px(0.9f), py(0.6f)); lineTo(px(0.6f), py(0.6f)); lineTo(px(0.66f), py(0.88f))
                    lineTo(px(0.56f), py(0.88f)); lineTo(px(0.42f), py(0.62f)); lineTo(px(0.1f), py(0.62f)); close()
                }
                c.drawPath(p, fill)
            }
            "play" -> c.drawPath(Path().apply { moveTo(px(0.3f), py(0.15f)); lineTo(px(0.85f), py(0.5f)); lineTo(px(0.3f), py(0.85f)); close() }, fill)
            "next" -> {
                c.drawPath(Path().apply { moveTo(px(0.15f), py(0.2f)); lineTo(px(0.68f), py(0.5f)); lineTo(px(0.15f), py(0.8f)); close() }, fill)
                c.drawRect(RectF(px(0.74f), py(0.2f), px(0.85f), py(0.8f)), fill)
            }
            "prev" -> {
                c.drawPath(Path().apply { moveTo(px(0.85f), py(0.2f)); lineTo(px(0.32f), py(0.5f)); lineTo(px(0.85f), py(0.8f)); close() }, fill)
                c.drawRect(RectF(px(0.15f), py(0.2f), px(0.26f), py(0.8f)), fill)
            }
            "calculator" -> {
                c.drawRoundRect(RectF(px(0.2f), py(0.1f), px(0.8f), py(0.9f)), s * 0.1f, s * 0.1f, stroke)
                c.drawLine(px(0.32f), py(0.3f), px(0.68f), py(0.3f), stroke)
                for (i in 0..2) for (j in 0..1) c.drawCircle(px(0.36f + j * 0.28f), py(0.5f + i * 0.14f), s * 0.03f, fill)
            }
            else -> c.drawCircle(cx, cy, s * 0.3f, stroke)
        }
    }
}
