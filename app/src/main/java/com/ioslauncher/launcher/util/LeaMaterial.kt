package com.ioslauncher.launcher.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.random.Random

/**
 * Cached skeuomorphic surfaces for LEA: top light, inner shade, bevel rim,
 * ambient + key shadow, and a shared grain tile. No per-frame blur.
 */
object LeaMaterial {

    @Volatile
    private var noise: Bitmap? = null
    private val shadows = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 24
    }

    fun clearShadowCache() {
        shadows.clear()
    }

    fun noiseBitmap(): Bitmap {
        noise?.let { return it }
        synchronized(this) {
            noise?.let { return it }
            val size = 96
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val random = Random(17)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val n = 118 + random.nextInt(22)
                    bitmap.setPixel(x, y, Color.argb(28, n, n, n))
                }
            }
            noise = bitmap
            return bitmap
        }
    }

    fun panel(
        fillTop: Int,
        fillBottom: Int,
        radiusPx: Float,
        pressed: Boolean = false,
        elevationPx: Float = 10f,
        inset: Boolean = false,
        stroke: Int? = null,
        glow: Int? = null
    ): LeaMaterialDrawable = LeaMaterialDrawable(
        fillTop = fillTop,
        fillBottom = fillBottom,
        radiusPx = radiusPx,
        pressed = pressed,
        elevationPx = if (pressed || inset) 0f else elevationPx,
        inset = inset || pressed,
        stroke = stroke,
        glow = glow
    )

    fun panel(context: Context, fillTop: Int, fillBottom: Int, radiusDp: Float, pressed: Boolean = false): LeaMaterialDrawable {
        val density = context.resources.displayMetrics.density
        return panel(fillTop, fillBottom, radiusDp * density, pressed, 10f * density, glow = 0x663D7CFF)
    }

    internal fun shadowBitmap(width: Int, height: Int, radius: Float, elevation: Float): Bitmap {
        val key = "$width:$height:${radius.toInt()}:${elevation.toInt()}"
        shadows[key]?.let { return it }
        val pad = max(8, elevation.toInt() * 2)
        val bitmap = Bitmap.createBitmap(width + pad * 2, height + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // Stacked rounded rects instead of setShadowLayer: the JVM renderer
        // draws that API as a hard offset card, which looked like a second panel.
        val layers = 7
        for (i in layers downTo 1) {
            val spread = elevation * i / layers
            val alpha = (18 + (layers - i) * 8).coerceAtMost(70)
            paint.color = Color.argb(alpha, 0, 0, 0)
            val rect = RectF(
                pad - spread * 0.35f,
                pad + spread * 0.55f,
                pad + width + spread * 0.35f,
                pad + height + spread * 0.85f
            )
            canvas.drawRoundRect(rect, radius + spread * 0.2f, radius + spread * 0.2f, paint)
        }
        shadows[key] = bitmap
        return bitmap
    }
}

class LeaMaterialDrawable(
    private val fillTop: Int,
    private val fillBottom: Int,
    private val radiusPx: Float,
    private val pressed: Boolean,
    private val elevationPx: Float,
    private val inset: Boolean,
    private val stroke: Int? = null,
    private val glow: Int? = null
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
    }
    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(LeaMaterial.noiseBitmap(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        alpha = 70
    }
    private val path = Path()
    private val rect = RectF()

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        rect.set(bounds)
        val insetPx = if (elevationPx > 0f) elevationPx * 0.35f else 0f
        rect.inset(insetPx, insetPx)
        path.reset()
        path.addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        val top = if (pressed || inset) darken(fillTop, 0.88f) else fillTop
        val bottom = if (pressed || inset) darken(fillBottom, 0.82f) else fillBottom
        fillPaint.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(top, bottom),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        highlightPaint.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.50f,
            intArrayOf(
                if (inset) 0x22000000 else 0xB8FFFFFF.toInt(),
                if (inset) 0x08000000 else 0x33FFFFFF,
                0x00FFFFFF
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        shadePaint.shader = LinearGradient(
            0f, rect.bottom - rect.height() * 0.38f, 0f, rect.bottom,
            intArrayOf(0x00000000, if (inset) 0x66000000 else 0x3D000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        if (stroke != null) {
            rimPaint.shader = null
            rimPaint.color = stroke
        } else {
            rimPaint.shader = LinearGradient(
                0f, rect.top, 0f, rect.bottom,
                intArrayOf(0x99FFFFFF.toInt(), 0x22FFFFFF, 0x66000000),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        applyAlpha()
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        if (elevationPx > 0f && rect.width() > 2f && rect.height() > 2f) {
            val shadow = LeaMaterial.shadowBitmap(
                rect.width().toInt().coerceAtLeast(2),
                rect.height().toInt().coerceAtLeast(2),
                radiusPx,
                elevationPx
            )
            val pad = max(8, elevationPx.toInt() * 2)
            canvas.drawBitmap(shadow, rect.left - pad, rect.top - pad, null)
        }
        if (glow != null && elevationPx > 0f) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = elevationPx * 0.9f
                color = glow
                alpha = ((glow ushr 24) * drawableAlpha) / 255
            }
            canvas.drawRoundRect(rect, radiusPx, radiusPx, glowPaint)
        }
        canvas.drawPath(path, fillPaint)
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(rect, highlightPaint)
        canvas.drawRect(rect, shadePaint)
        canvas.drawRect(rect, grainPaint)
        canvas.restoreToCount(save)
        canvas.drawPath(path, rimPaint)
    }

    private var drawableAlpha = 255

    override fun setAlpha(alpha: Int) {
        drawableAlpha = alpha.coerceIn(0, 255)
        applyAlpha()
        invalidateSelf()
    }

    override fun getAlpha(): Int = drawableAlpha

    private fun applyAlpha() {
        fillPaint.alpha = drawableAlpha
        highlightPaint.alpha = drawableAlpha
        shadePaint.alpha = drawableAlpha
        rimPaint.alpha = drawableAlpha
        grainPaint.alpha = (70 * drawableAlpha) / 255
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        highlightPaint.colorFilter = colorFilter
        shadePaint.colorFilter = colorFilter
        rimPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private fun darken(color: Int, factor: Float): Int {
        return Color.argb(
            Color.alpha(color),
            (Color.red(color) * factor).toInt().coerceIn(0, 255),
            (Color.green(color) * factor).toInt().coerceIn(0, 255),
            (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        )
    }
}

object HomeReorder {
    /** How far a neighbour should slide, in slots, while [from] hovers over [hover]. */
    fun shift(from: Int, hover: Int, index: Int): Int {
        if (from == hover || index == from) return 0
        return when {
            from < hover && index in (from + 1)..hover -> -1
            from > hover && index in hover until from -> 1
            else -> 0
        }
    }
}
