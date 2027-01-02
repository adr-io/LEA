package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/** Recessed battery gauge with a lit fill. */
class BatteryGaugeView(context: Context) : View(context) {

    var percent: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            invalidate()
        }

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1A2230.toInt() }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = 0x66D7E6FF
    }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val pad = 4f * resources.displayMetrics.density
        rect.set(pad, height * 0.28f, width - pad, height * 0.72f)
        val radius = rect.height() / 2f
        canvas.drawRoundRect(rect, radius, radius, track)
        val fillRect = RectF(rect.left + 3f, rect.top + 3f, rect.left + 3f + (rect.width() - 6f) * (percent / 100f), rect.bottom - 3f)
        val glow = when {
            percent <= 20 -> 0xFFFFB020.toInt()
            percent <= 45 -> 0xFFE8D24A.toInt()
            else -> 0xFF5CFF9A.toInt()
        }
        fill.shader = android.graphics.LinearGradient(
            fillRect.left, fillRect.top, fillRect.left, fillRect.bottom,
            intArrayOf(0xFFFFFFFF.toInt(), glow),
            floatArrayOf(0f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        rim.color = glow
        if (percent > 0) canvas.drawRoundRect(fillRect, radius, radius, fill)
        canvas.drawRoundRect(rect, radius, radius, rim)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = (28 * resources.displayMetrics.density).toInt()
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }
}
