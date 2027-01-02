package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.View
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Physical LEA clock dial: recessed face, raised rim, lit hands. */
class AnalogClockView(context: Context) : View(context) {

    private val handler = Handler(Looper.getMainLooper())
    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        color = 0x88D7E6FF.toInt()
    }
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6FFFFFF.toInt()
        strokeWidth = 2.4f
        strokeCap = Paint.Cap.ROUND
    }
    private val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF4F7FF.toInt()
        strokeWidth = 5.2f
        strokeCap = Paint.Cap.ROUND
    }
    private val minutePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xF2FFFFFF.toInt()
        strokeWidth = 3.4f
        strokeCap = Paint.Cap.ROUND
    }
    private val secondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6FFFFFF.toInt()
        strokeWidth = 1.8f
        strokeCap = Paint.Cap.ROUND
    }
    private val hub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4F7FF.toInt() }
    private val tickRunnable = object : Runnable {
        override fun run() {
            invalidate()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.post(tickRunnable)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tickRunnable)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val radius = size * 0.46f
        face.shader = android.graphics.RadialGradient(
            cx, cy - radius * 0.25f, radius,
            intArrayOf(0x66FFFFFF, 0x22FFFFFF),
            floatArrayOf(0f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, face)
        val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            color = 0x33000000
        }
        canvas.drawCircle(cx, cy, radius - 2f, shade)
        rim.color = 0xCCFFFFFF.toInt()
        rim.strokeWidth = 4.2f
        canvas.drawCircle(cx, cy, radius - 1.5f, rim)
        val crystal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                cx, cy - radius, cx, cy,
                intArrayOf(0x66FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy - radius * 0.08f, radius * 0.92f, crystal)
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val inner = if (i % 3 == 0) radius * 0.72f else radius * 0.80f
            canvas.drawLine(
                cx + cos(angle).toFloat() * inner,
                cy + sin(angle).toFloat() * inner,
                cx + cos(angle).toFloat() * radius * 0.90f,
                cy + sin(angle).toFloat() * radius * 0.90f,
                tick
            )
        }
        val now = Calendar.getInstance()
        val seconds = now.get(Calendar.SECOND) + now.get(Calendar.MILLISECOND) / 1000f
        val minutes = now.get(Calendar.MINUTE) + seconds / 60f
        val hours = (now.get(Calendar.HOUR) + minutes / 60f)
        drawHand(canvas, cx, cy, hours * 30f, radius * 0.48f, hourPaint)
        drawHand(canvas, cx, cy, minutes * 6f, radius * 0.68f, minutePaint)
        drawHand(canvas, cx, cy, seconds * 6f, radius * 0.74f, secondPaint)
        canvas.drawCircle(cx, cy, 4.2f, hub)
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, degrees: Float, length: Float, paint: Paint) {
        val angle = Math.toRadians((degrees - 90).toDouble())
        canvas.drawLine(
            cx, cy,
            cx + cos(angle).toFloat() * length,
            cy + sin(angle).toFloat() * length,
            paint
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
            .coerceAtLeast(suggestedMinimumWidth)
        setMeasuredDimension(
            resolveSize(size, widthMeasureSpec),
            resolveSize(size, heightMeasureSpec)
        )
    }

    init {
        // Keep a square hit area even when the parent is a wide widget.
        minimumWidth = (96 * resources.displayMetrics.density).toInt()
        minimumHeight = minimumWidth
        contentDescription = context.getString(com.ioslauncher.launcher.R.string.widget_clock_dial)
    }
}
