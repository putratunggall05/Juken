package com.simpletuner.juken

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Tachometer arc 0-12,000 RPM. SHIFT is a visual alert only; it does not
 * change the ECU limiter or ignition behavior.
 */
class ArcRpmView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var rpm: Int = 0
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    private val arcRect = RectF()

    fun setRpm(value: Int) {
        val next = value.coerceIn(0, 16000)
        if (next != rpm) {
            rpm = next
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cx = w / 2f
        val cy = h * 0.91f
        val radius = min(w * 0.43f, h * 0.82f)
        val stroke = (h * 0.055f).coerceIn(7f, 15f)
        val start = 150f
        val sweep = 240f
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)

        // Full arc track and permanent warning zones.
        trackPaint.strokeWidth = stroke
        trackPaint.color = 0xFF273244.toInt()
        canvas.drawArc(arcRect, start, sweep, false, trackPaint)

        drawZone(canvas, start, 120f, 20f, 0xFFFFC247.toInt(), stroke) // 7-8k
        drawZone(canvas, start, 160f, 80f, 0xFFEF476F.toInt(), stroke) // 8-12k

        // Active section follows live RPM, with cyan / amber / red sections.
        val activeSweep = sweep * (rpm.coerceIn(0, 12000) / 12000f)
        drawActiveSegment(canvas, start, min(activeSweep, 120f), 0xFF64D8FF.toInt(), stroke)
        if (activeSweep > 120f) {
            drawActiveSegment(canvas, start + 120f, min(activeSweep - 120f, 40f), 0xFFFFC247.toInt(), stroke)
        }
        if (activeSweep > 160f) {
            drawActiveSegment(canvas, start + 160f, activeSweep - 160f, 0xFFFF4268.toInt(), stroke)
        }

        // Tick marks and numbered scale 1-12 (each number = 1,000 RPM).
        for (i in 0..12) {
            val angle = Math.toRadians((start + sweep * i / 12f).toDouble())
            val outer = radius + stroke * 0.95f
            val inner = outer - if (i % 3 == 0) stroke * 1.15f else stroke * 0.72f
            val x1 = cx + cos(angle).toFloat() * inner
            val y1 = cy + sin(angle).toFloat() * inner
            val x2 = cx + cos(angle).toFloat() * outer
            val y2 = cy + sin(angle).toFloat() * outer
            tickPaint.strokeWidth = if (i % 3 == 0) 2.5f else 1.5f
            tickPaint.color = if (i >= 8) 0xFFFF647D.toInt() else 0xFFE7EDF7.toInt()
            canvas.drawLine(x1, y1, x2, y2, tickPaint)

            if (i > 0) {
                val labelRadius = radius - stroke * 1.8f
                val lx = cx + cos(angle).toFloat() * labelRadius
                val ly = cy + sin(angle).toFloat() * labelRadius + textPaint.textSize * 0.35f
                textPaint.textSize = (h * 0.064f).coerceIn(10f, 16f)
                textPaint.color = if (i >= 8) 0xFFFF647D.toInt() else 0xFFD9E2EF.toInt()
                canvas.drawText(i.toString(), lx, ly, textPaint)
            }
        }

        // Central RPM readout.
        textPaint.textSize = (h * 0.205f).coerceIn(29f, 54f)
        textPaint.color = if (rpm >= 8000) 0xFFFF647D.toInt() else 0xFFF4F7FC.toInt()
        canvas.drawText(String.format("%,d", rpm), cx, h * 0.59f, textPaint)

        textPaint.textSize = (h * 0.055f).coerceIn(10f, 14f)
        textPaint.color = 0xFF9AA9BD.toInt()
        canvas.drawText("ENGINE RPM", cx, h * 0.68f, textPaint)

        if (rpm >= 8000) {
            val visible = (SystemClock.uptimeMillis() / 420L) % 2L == 0L
            if (visible) {
                textPaint.textSize = (h * 0.095f).coerceIn(15f, 23f)
                textPaint.color = 0xFFFF365F.toInt()
                canvas.drawText("SHIFT", cx, h * 0.81f, textPaint)
            }
            postInvalidateDelayed(100)
        }
    }

    private fun drawZone(canvas: Canvas, start: Float, offset: Float, sweep: Float, color: Int, stroke: Float) {
        trackPaint.color = color
        trackPaint.strokeWidth = stroke
        canvas.drawArc(arcRect, start + offset, sweep, false, trackPaint)
    }

    private fun drawActiveSegment(canvas: Canvas, start: Float, sweep: Float, color: Int, stroke: Float) {
        if (sweep <= 0f) return
        trackPaint.color = color
        trackPaint.strokeWidth = stroke
        canvas.drawArc(arcRect, start, sweep, false, trackPaint)
    }
}
