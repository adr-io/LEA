package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import java.lang.ref.WeakReference
import kotlin.math.min

/**
 * Registry for everything that carries the moving liquid-glass sheen. The
 * launcher rotates one shared angle while the pages scroll and every
 * registered surface (icon squircles, glass panels) sweeps its rim highlight
 * along with it, like the specular reflection on tilted real glass.
 */
object GlassSheen {
    interface Target {
        fun setSheenAngle(angleDegrees: Float)
    }

    private val targets = ArrayList<WeakReference<Target>>()

    fun register(target: Target) {
        targets.removeAll { it.get() == null || it.get() === target }
        targets.add(WeakReference(target))
    }

    fun unregister(target: Target) {
        targets.removeAll { it.get() === target || it.get() == null }
    }

    /**
     * @param positionFraction pager position plus scroll offset, e.g. 1.0 = page 1.
     */
    fun updateFromScroll(positionFraction: Float) {
        targets.removeAll { it.get() == null }
        val angle = positionFraction * 110f
        targets.forEach { it.get()?.setSheenAngle(angle) }
    }
}

/**
 * Fallback rim for Android < 13, where the liquid-glass library has no shader
 * pipeline and draws no specular edge at all: a rounded-rect rim with a sweep
 * gradient whose bright lobe glides together with the page scroll (or the
 * angle pushed from [GlassSheen]).
 */
class GlassSheenView(context: Context) : View(context), GlassSheen.Target {

    private val path = Path()
    private val rect = RectF()
    private val matrix = Matrix()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 2.4f
    }
    private var sheenAngle = Float.NaN
    private var cornerRadius = 0f

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setCornerRadius(px: Float) {
        cornerRadius = px
        rebuild()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        GlassSheen.register(this)
    }

    override fun onDetachedFromWindow() {
        GlassSheen.unregister(this)
        super.onDetachedFromWindow()
    }

    override fun setSheenAngle(angleDegrees: Float) {
        if (sheenAngle == angleDegrees) return
        sheenAngle = angleDegrees
        updateShader()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (path.isEmpty) return
        canvas.drawPath(path, paint)
    }

    private fun rebuild() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = if (cornerRadius > 0f) min(cornerRadius, min(w, h) / 2f) else min(w, h) / 2f
        // Inset by half the stroke so the rim stays fully visible.
        val inset = paint.strokeWidth / 2f
        rect.set(inset, inset, w - inset, h - inset)
        path.reset()
        path.addRoundRect(rect, r, r, Path.Direction.CW)
        updateShader()
        invalidate()
    }

    private fun updateShader() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        paint.shader = SweepGradient(
            cx, cy,
            intArrayOf(
                0x10FFFFFF, 0x2EFFFFFF, 0x80FFFFFF.toInt(), 0xE6FFFFFF.toInt(),
                0x80FFFFFF.toInt(), 0x30FFFFFF, 0x1A000000, 0x5CFFFFFF, 0x10FFFFFF
            ),
            floatArrayOf(0f, 0.07f, 0.18f, 0.32f, 0.44f, 0.6f, 0.78f, 0.9f, 1f)
        )
        // p=0.32 carries the bright lobe; +106° moves it to the top-left corner
        // on a fresh layout, then it glides with the shared scroll angle.
        matrix.setRotate(106f + (if (sheenAngle.isNaN()) 0f else sheenAngle), cx, cy)
        paint.shader.setLocalMatrix(matrix)
    }
}
