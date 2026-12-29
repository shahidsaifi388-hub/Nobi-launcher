package com.nobi.launcher.clock.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.nobi.launcher.clock.ClockText
import com.nobi.launcher.data.ClockAlign
import com.nobi.launcher.data.ClockSettings
import com.nobi.launcher.data.ClockStyle
import kotlin.math.cos
import kotlin.math.sin

/** Where the clock sits, in pixels. It never leaves the given area. */
data class ClockLayout(val left: Float, val top: Float, val width: Float, val height: Float, val unit: Float)

object ClockRenderer {
    private const val DIGIT_W = 4f
    private const val DIGIT_H = 7f
    private const val COLON_W = 1f

    private fun units(time: String, gap: Float) =
        time.sumOf { (if (it == ':') COLON_W else DIGIT_W).toDouble() }.toFloat() + gap * (time.length - 1)

    fun layout(text: ClockText, s: ClockSettings, areaW: Float, areaH: Float): ClockLayout {
        val gap = 0.4f + s.spacing * 3f
        val margin = if (s.style == ClockStyle.ORBITAL) 1.45f else 1.1f
        var unit = areaW * s.scale / (units(text.time, gap) * margin)
        fun heightFor(u: Float, w: Float): Float =
            if (s.style == ClockStyle.ORBITAL) w else u * (DIGIT_H + 6f)
        var width = units(text.time, gap) * unit * margin
        var height = heightFor(unit, width)
        if (height > areaH) {
            val k = areaH / height
            unit *= k; width *= k; height = areaH
        }
        return ClockLayout((areaW - width) * s.x, (areaH - height) * s.y, width, height, unit)
    }

    fun DrawScope.drawClock(text: ClockText, s: ClockSettings, l: ClockLayout, second: Int, reveal: Float) {
        val alpha = s.opacity
        val main = Color(s.primary).copy(alpha = alpha)
        val faint = Color(s.secondary).copy(alpha = alpha * 0.8f)
        val u = l.unit
        val gap = 0.4f + s.spacing * 3f
        val stroke = s.thickness * density
        val timeW = units(text.time, gap) * u
        val x0 = l.left + (l.width - timeW) / 2
        val timeH = DIGIT_H * u
        val y0 = if (s.style == ClockStyle.ORBITAL) l.top + (l.height - timeH) / 2 else l.top + 1.5f * u

        if (s.panel > 0f) {
            drawRoundRect(
                Color.Black.copy(alpha = s.panel), Offset(l.left, l.top), Size(l.width, l.height),
                CornerRadius(2 * u, 2 * u),
            )
        }

        fun line(a: Offset, b: Offset, color: Color, width: Float) {
            if (s.boostContrast) drawLine(Color.Black.copy(alpha = alpha * 0.7f), a, b, width + 3 * density, StrokeCap.Round)
            drawLine(color, a, b, width, StrokeCap.Round)
        }

        // Reference marks
        val thin = density
        when (s.style) {
            ClockStyle.LINEAR -> {
                for (y in listOf(y0 - 0.8f * u, y0 + timeH + 0.8f * u)) {
                    line(Offset(l.left, y), Offset(l.left + l.width, y), faint, thin)
                }
                var x = x0
                for (ch in text.time) {
                    line(Offset(x, y0 + timeH + 0.8f * u), Offset(x, y0 + timeH + 1.5f * u), faint, thin)
                    x += ((if (ch == ':') COLON_W else DIGIT_W) + gap) * u
                }
            }
            ClockStyle.ORBITAL -> {
                val c = Offset(l.left + l.width / 2, l.top + l.height / 2)
                val r = l.width / 2 - stroke * 2
                drawCircle(faint, r, c, style = Stroke(thin))
                for (i in 0 until 60) {
                    val a = Math.toRadians(i * 6.0 - 90)
                    val inner = r - if (i % 5 == 0) 1.2f * u else 0.5f * u
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    drawLine(faint, c + dir * inner, c + dir * r, thin)
                }
                val a = Math.toRadians(second * 6.0 - 90)
                drawCircle(main, stroke * 1.4f, c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r)
            }
            else -> Unit
        }

        var x = x0
        for (ch in text.time) {
            val w = (if (ch == ':') COLON_W else DIGIT_W) * u
            val origin = Offset(x, y0 + (1f - reveal) * u)
            val color = main.copy(alpha = main.alpha * (0.3f + 0.7f * reveal))
            fun at(px: Float, py: Float) = origin + Offset(px * u, py * u)
            when {
                ch == ':' -> {
                    drawCircle(color, stroke, at(0.5f, 2.3f))
                    drawCircle(color, stroke, at(0.5f, 4.7f))
                }
                s.readableDigits -> label(ch.toString(), at(2f, 7f), DIGIT_H * u * 1.35f, color, Paint.Align.CENTER, s)
                s.style == ClockStyle.GRID -> {
                    val pattern = Glyphs.dots.getValue(ch)
                    for (row in 0 until 5) for (col in 0 until 3) {
                        val on = pattern[row * 3 + col] == '1'
                        val centre = at(0.5f + col * 1.5f, 0.5f + row * 1.5f)
                        if (on && s.boostContrast) drawCircle(Color.Black.copy(alpha = alpha * 0.7f), u * 0.6f + stroke / 3, centre)
                        drawCircle(if (on) color else faint.copy(alpha = alpha * 0.25f), if (on) u * 0.45f + stroke / 4 else thin * 1.5f, centre)
                    }
                }
                else -> {
                    val set = if (s.style == ClockStyle.SEGMENT) Glyphs.segment else Glyphs.geometric
                    set.getValue(ch).forEach { points ->
                        points.zipWithNext().forEach { (a, b) -> line(at(a.first, a.second), at(b.first, b.second), color, stroke) }
                    }
                }
            }
            x += w + gap * u
        }

        val (anchor, paintAlign) = when (s.align) {
            ClockAlign.LEFT -> x0 to Paint.Align.LEFT
            ClockAlign.CENTER -> x0 + timeW / 2 to Paint.Align.CENTER
            ClockAlign.RIGHT -> x0 + timeW to Paint.Align.RIGHT
        }
        val caption = listOf(text.suffix, text.date).filter { it.isNotEmpty() }.joinToString("  ·  ")
        if (caption.isNotEmpty()) {
            val size = (u * 1.5f).coerceAtLeast(12 * density)
            label(caption, Offset(anchor, y0 + timeH + 3.2f * u), size, faint, paintAlign, s, maxWidth = l.width)
        }
    }

    private fun DrawScope.label(
        value: String, at: Offset, size: Float, color: Color, align: Paint.Align, s: ClockSettings, maxWidth: Float = 0f,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            textAlign = align
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            this.color = color.toArgb()
            if (s.boostContrast) setShadowLayer(4 * density, 0f, 0f, android.graphics.Color.BLACK)
        }
        if (maxWidth > 0f) {
            val measured = paint.measureText(value)
            if (measured > maxWidth) paint.textSize *= maxWidth / measured
        }
        drawContext.canvas.nativeCanvas.drawText(value, at.x, at.y, paint)
    }
}
