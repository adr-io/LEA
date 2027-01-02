package com.ioslauncher.launcher.ui.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import androidx.dynamicanimation.animation.FloatPropertyCompat
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.util.LeaGlassBackdrop
import com.ioslauncher.launcher.util.Motion

/**
 * Signature LEA dock glass. Android 13+ draws a RuntimeShader over a cached,
 * blurred wallpaper crop. Older devices and JVM screenshots draw the same
 * lens on the CPU so the rim still bends the wallpaper.
 */
class DockLiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var cornerRadiusPx: Float = 22f * resources.displayMetrics.density
        set(value) {
            field = value
            invalidateLens()
        }

    private val path = Path()
    private val rect = RectF()
    private val shadowRect = RectF()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val specPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        maskFilter = BlurMaskFilter(26f, BlurMaskFilter.Blur.NORMAL)
    }

    private var snapshot: Bitmap? = null
    private var refracted: Bitmap? = null
    private var snapshotKey = 0
    private var padPx = 0
    private var localLuma = LeaGlassBackdrop.averageLuma
    private var localColor = LeaGlassBackdrop.averageColor
    private var lightX = 0f
    private var lightY = -0.35f
    private var pressX = 0f
    private var pressY = 0f
    private var pressAmt = 0f
    private var settle = 0f
    private var shader: RuntimeShader? = null
    private var shaderFailed = false
    private var pressSpring: SpringAnimation? = null
    private val tilt = DockTiltSensor(context) { x, y ->
        lightX = x
        lightY = y
        invalidate()
    }

    init {
        setWillNotDraw(false)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setMotionEnabled(enabled: Boolean) {
        if (enabled && isShown) tilt.start(reducedMotion = false) else tilt.stop()
    }

    fun pressAt(rawX: Float, rawY: Float, pressed: Boolean) {
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        pressX = rawX - loc[0]
        pressY = rawY - loc[1]
        if (pressed) {
            if (pressAmt < 0.98f) springPress(1f) else invalidate()
        } else {
            springPress(0f)
        }
    }

    fun settleIn() {
        if (Motion.systemReduced(context)) {
            settle = 0f
            return
        }
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 280L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                settle = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun invalidateLens() {
        snapshotKey = 0
        refracted?.recycle()
        refracted = null
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!Motion.systemReduced(context)) tilt.start(reducedMotion = false)
        settleIn()
    }

    override fun onDetachedFromWindow() {
        tilt.stop()
        pressSpring?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible && !Motion.systemReduced(context)) tilt.start(false) else tilt.stop()
    }

    override fun onDraw(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        layoutGlassRect()
        path.reset()
        val radius = glassRadius()
        path.addRoundRect(rect, radius, radius, Path.Direction.CW)
        shadowRect.set(rect.left + 6f, rect.top + 10f, rect.right - 6f, rect.bottom + 8f)
        shadowPaint.color = DockLiquidGlass.shadowColor(localColor)
        canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)

        ensureLens()
        val drewShader = canvas.isHardwareAccelerated && drawRuntimeShader(canvas)
        if (!drewShader) {
            val lens = refracted
            if (lens != null && !lens.isRecycled) {
                canvas.drawBitmap(lens, 0f, 0f, bitmapPaint)
            }
            veilPaint.color = DockLiquidGlass.adaptiveVeil(localLuma, localColor)
            canvas.drawPath(path, veilPaint)
            drawCpuSpecular(canvas)
        } else if (pressAmt > 0.01f) {
            drawPressGlow(canvas)
        }

        rimPaint.strokeWidth = 0.9f * resources.displayMetrics.density
        rimPaint.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(0x88FFFFFF.toInt(), 0x44C8F4FF, 0x2288A8FF),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, rimPaint)
    }

    private fun layoutGlassRect() {
        val density = resources.displayMetrics.density
        rect.set(4f * density, 2f * density, width - 4f * density, height - 10f * density)
    }

    private fun glassRadius(): Float =
        cornerRadiusPx.coerceAtMost((rect.height() / 2f).coerceAtLeast(1f))

    private fun drawRuntimeShader(canvas: Canvas): Boolean {
        if (Build.VERSION.SDK_INT < 33 || shaderFailed) return false
        val source = snapshot ?: return false
        return try {
            val runtime = shader ?: RuntimeShader(DockLiquidGlass.AGSL).also { shader = it }
            runtime.setInputShader(
                "content",
                BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            )
            val density = resources.displayMetrics.density
            runtime.setFloatUniform("origin", rect.left, rect.top)
            runtime.setFloatUniform("size", rect.width(), rect.height())
            runtime.setFloatUniform("pad", padPx.toFloat())
            runtime.setFloatUniform("radius", glassRadius())
            runtime.setFloatUniform("edgePx", 12f * density)
            runtime.setFloatUniform("refractPx", 20f * density)
            runtime.setFloatUniform("dispersion", 3.4f * density)
            runtime.setFloatUniform("light", lightX, lightY)
            runtime.setFloatUniform("highlight", 0.72f)
            runtime.setFloatUniform(
                "tint",
                android.graphics.Color.red(localColor) / 255f,
                android.graphics.Color.green(localColor) / 255f,
                android.graphics.Color.blue(localColor) / 255f
            )
            runtime.setFloatUniform("tintMix", if (localLuma > 140) 0.14f else 0.07f)
            runtime.setFloatUniform("press", pressX, pressY)
            runtime.setFloatUniform("pressAmt", pressAmt)
            runtime.setFloatUniform("settle", settle)
            shaderPaint.shader = runtime
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shaderPaint)
            true
        } catch (_: Throwable) {
            shaderFailed = true
            shaderPaint.shader = null
            false
        }
    }

    private fun drawCpuSpecular(canvas: Canvas) {
        val specCx = rect.centerX() + lightX * rect.width() * 0.28f
        val specCy = rect.centerY() + lightY * rect.height() * 0.22f
        specPaint.shader = android.graphics.RadialGradient(
            specCx, specCy, rect.height() * 0.55f,
            intArrayOf(0x33FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawCircle(specCx, specCy, rect.height() * 0.55f, specPaint)
        canvas.restoreToCount(save)
        if (pressAmt > 0.01f) drawPressGlow(canvas)
    }

    private fun drawPressGlow(canvas: Canvas) {
        specPaint.shader = android.graphics.RadialGradient(
            pressX, pressY, 46f * resources.displayMetrics.density,
            intArrayOf(((pressAmt * 64).toInt() shl 24) or 0x00FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawCircle(pressX, pressY, 46f * resources.displayMetrics.density, specPaint)
        canvas.restoreToCount(save)
    }

    private fun ensureLens() {
        val key = width * 31 + height * 17 + LeaGlassBackdrop.averageLuma + cornerRadiusPx.toInt()
        if (key == snapshotKey && snapshot != null && refracted != null) return
        val density = resources.displayMetrics.density
        val pad = ((12f + 20f) * density).toInt().coerceAtLeast(8)
        val crop = captureWallpaper(pad) ?: return
        val blurred = DockLiquidGlass.blur(crop, (3f * density).toInt().coerceAtLeast(2))
        if (blurred !== crop) crop.recycle()
        snapshot?.recycle()
        snapshot = blurred
        padPx = pad
        val sampled = DockLiquidGlass.sampleAverage(blurred)
        localLuma = sampled.first
        localColor = sampled.second
        refracted?.recycle()
        layoutGlassRect()
        // Keep the CPU lens even on API 33+: screenshots and a failed
        // RuntimeShader both fall back to it, and the dock crop is small.
        refracted = DockLiquidGlass.refract(
            source = blurred,
            pad = pad,
            glassLeft = rect.left,
            glassTop = rect.top,
            glassRight = rect.right,
            glassBottom = rect.bottom,
            radiusPx = glassRadius(),
            edgePx = 12f * density,
                refractPx = 20f * density,
                dispersionPx = 3.4f * density
        )
        snapshotKey = key
    }

    private fun captureWallpaper(pad: Int): Bitmap? {
        val wallpaper = rootView.findViewById<ImageView>(R.id.wallpaper) ?: return null
        if (wallpaper.width <= 0 || wallpaper.height <= 0 || width <= 0 || height <= 0) return null
        val drawable = wallpaper.drawable
        val full = Bitmap.createBitmap(wallpaper.width, wallpaper.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(full)
        if (drawable != null) {
            drawable.setBounds(0, 0, wallpaper.width, wallpaper.height)
            drawable.draw(canvas)
        } else {
            LeaGlassBackdrop.drawCrop(
                canvas,
                wallpaper,
                Path().apply { addRect(0f, 0f, wallpaper.width.toFloat(), wallpaper.height.toFloat(), Path.Direction.CW) },
                RectF(0f, 0f, wallpaper.width.toFloat(), wallpaper.height.toFloat())
            )
        }
        val hostLoc = IntArray(2)
        val wallLoc = IntArray(2)
        getLocationInWindow(hostLoc)
        wallpaper.getLocationInWindow(wallLoc)
        val padded = Bitmap.createBitmap(width + pad * 2, height + pad * 2, Bitmap.Config.ARGB_8888)
        val padCanvas = Canvas(padded)
        padCanvas.drawBitmap(
            full,
            (pad - (hostLoc[0] - wallLoc[0])).toFloat(),
            (pad - (hostLoc[1] - wallLoc[1])).toFloat(),
            bitmapPaint
        )
        full.recycle()
        return padded
    }

    private fun springPress(target: Float) {
        if (Motion.systemReduced(context)) {
            pressAmt = target
            invalidate()
            return
        }
        val spring = pressSpring ?: SpringAnimation(this, PRESS_AMOUNT).also { pressSpring = it }
        spring.spring = SpringForce(target)
            .setStiffness(SpringForce.STIFFNESS_MEDIUM)
            .setDampingRatio(SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY)
        spring.animateToFinalPosition(target)
    }

    companion object {
        private val PRESS_AMOUNT = object : FloatPropertyCompat<DockLiquidGlassView>("pressAmt") {
            override fun getValue(view: DockLiquidGlassView): Float = view.pressAmt
            override fun setValue(view: DockLiquidGlassView, value: Float) {
                view.pressAmt = value
                view.invalidate()
            }
        }
    }
}
