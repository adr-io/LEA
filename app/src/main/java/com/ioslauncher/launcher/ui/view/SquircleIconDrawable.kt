package com.ioslauncher.launcher.ui.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Matrix
import android.graphics.SweepGradient
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Draws an app icon inside an iOS-style squircle (superellipse) mask.
 *
 * Icon packs and legacy icons are often delivered as full-bleed squares, while
 * adaptive icons are masked to the system shape (a circle on many devices).
 * Both are re-shaped here so the launcher shows one consistent iOS look.
 */
class SquircleIconDrawable(
    private val source: Drawable,
    private val style: String = STYLE_CLASSIC
) : Drawable() {

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sweepMatrix = Matrix()
    private val path = Path()

    private var cachedBitmap: Bitmap? = null
    private var cachedWidth = 0
    private var cachedHeight = 0

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val width = bounds.width()
        val height = bounds.height()
        if (width <= 0 || height <= 0) return

        val bitmap = obtainBitmap(width, height)
        canvas.drawBitmap(bitmap, null, bounds, bitmapPaint)
    }

    private fun obtainBitmap(width: Int, height: Int): Bitmap {
        val cached = cachedBitmap
        if (cached != null && cachedWidth == width && cachedHeight == height) {
            return cached
        }
        cachedBitmap?.recycle()

        // Render at 2x and scale down again: software clip paths are not
        // anti-aliased, so supersampling keeps the squircle edges smooth.
        val scale = 2
        val wideWidth = width * scale
        val wideHeight = height * scale
        val wide = Bitmap.createBitmap(wideWidth, wideHeight, Bitmap.Config.ARGB_8888)
        val wideCanvas = Canvas(wide)
        buildSquircle(path, wideWidth.toFloat(), wideHeight.toFloat())
        wideCanvas.save()
        wideCanvas.clipPath(path)
        if (style == STYLE_MATERIAL) {
            drawSource(wideCanvas, wideWidth, wideHeight)
        } else {
            drawSourceFilled(wideCanvas, wideWidth, wideHeight)
        }
        drawMaterial(wideCanvas, wideWidth, wideHeight)
        wideCanvas.restore()

        val bitmap = Bitmap.createScaledBitmap(wide, width, height, true)
        if (bitmap !== wide) wide.recycle()

        cachedBitmap = bitmap
        cachedWidth = width
        cachedHeight = height
        return bitmap
    }

    /**
     * Edge material drawn from the Icon Composer 27.2 highlight tables that
     * liquid-composer (MIT) documents: light from above, white highlights at
     * the top and bottom edge, dark edges on the sides. Three styles:
     *
     *  - classic: only the thin inner rim (saturated artwork stays vivid)
     *  - glass:   rim + specular sweep + inner bottom shadow (Liquid Glass)
     *  - frosted: desaturated artwork under a milky white pane with a cool
     *             corner glow (inspired by frosted-glass icon packs)
     *  - gloss:   skeuomorphic sheen with a diagonal streak (Droppy-inspired)
     *  - material: flat Material U look — tonal container tile, icon glyph
     *              inset, thin outline rim, no gloss at all
     */
    private fun drawMaterial(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        when (style) {
            STYLE_GLASS -> {
                shadePaint.shader = LinearGradient(
                    0f, 0f, 0f, h * 0.45f,
                    intArrayOf(0x21FFFFFF, 0x08FFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h * 0.45f, shadePaint)

                shadePaint.shader = LinearGradient(
                    0f, h * 0.55f, 0f, h,
                    intArrayOf(0x00000000, 0x26000000),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, h * 0.55f, w, h, shadePaint)
            }
            STYLE_GLOSS -> {
                // Skeuomorphic sheen: a soft, edge-free glass highlight across
                // the upper half and a gentle inner shadow at the bottom.
                glossPaint.shader = LinearGradient(
                    0f, 0f, 0f, h * 0.5f,
                    intArrayOf(0x40FFFFFF, 0x14FFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h * 0.5f, glossPaint)

                // Diagonal specular streak (Droppy-style glossy finish).
                glossPaint.shader = LinearGradient(
                    w * -0.15f, h * 0.7f, w * 0.8f, h * -0.05f,
                    intArrayOf(0x00FFFFFF, 0x2EFFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, glossPaint)

                shadePaint.shader = LinearGradient(
                    0f, h * 0.5f, 0f, h,
                    intArrayOf(0x00000000, 0x30000000),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, h * 0.5f, w, h, shadePaint)
            }
            STYLE_FROSTED -> {
                // Milky frosted-glass pane: soft white gradient, a cool corner
                // glow and a gentle bottom shadow so the icon reads as a tile
                // of glass rather than a flat sticker.
                shadePaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    intArrayOf(0x45FFFFFF, 0x24FFFFFF, 0x18FFFFFF),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, shadePaint)

                glossPaint.shader = RadialGradient(
                    w * 0.24f, h * 0.16f, w * 0.8f,
                    intArrayOf(0x3DBFD9FF.toInt(), 0x00000000),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, glossPaint)

                shadePaint.shader = LinearGradient(
                    0f, h * 0.58f, 0f, h,
                    intArrayOf(0x00000000, 0x24000000),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, h * 0.58f, w, h, shadePaint)
            }
        }

        // Angle-dependent rim. A sweep gradient rotates so 0° = top edge:
        // white highlights above/below, darker edges on both sides.
        sweepMatrix.setRotate(-90f, cx, cy)

        rimPaint.shader = when (style) {
            STYLE_GLOSS -> SweepGradient(
                cx, cy,
                intArrayOf(
                    0xB3FFFFFF.toInt(), 0x40FFFFFF, 0x26FFFFFF, 0x80FFFFFF.toInt(), 0xB3FFFFFF.toInt()
                ),
                floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
            )
            STYLE_GLASS -> SweepGradient(
                cx, cy,
                intArrayOf(
                    0xE6FFFFFF.toInt(), 0x00FFFFFF, 0x40000000, 0x00FFFFFF,
                    0xD9FFFFFF.toInt(), 0x00FFFFFF, 0x40000000, 0x00FFFFFF, 0xE6FFFFFF.toInt()
                ),
                floatArrayOf(0f, 0.11f, 0.25f, 0.39f, 0.5f, 0.61f, 0.75f, 0.89f, 1f)
            )
            STYLE_FROSTED -> SweepGradient(
                cx, cy,
                intArrayOf(
                    0xFFFFFFFF.toInt(), 0x2EFFFFFF, 0x52000000, 0x1AFFFFFF,
                    0xCCFFFFFF.toInt(), 0x2EFFFFFF, 0x52000000, 0x1AFFFFFF, 0xFFFFFFFF.toInt()
                ),
                floatArrayOf(0f, 0.11f, 0.25f, 0.39f, 0.5f, 0.61f, 0.75f, 0.89f, 1f)
            )
            STYLE_MATERIAL -> SweepGradient(
                cx, cy, 0x4D44474F.toInt(), 0x4D44474F.toInt()
            )
            else -> SweepGradient(
                cx, cy,
                intArrayOf(
                    0xCCFFFFFF.toInt(), 0x00FFFFFF, 0x33000000, 0x00FFFFFF,
                    0xB3FFFFFF.toInt(), 0x00FFFFFF, 0x33000000, 0x00FFFFFF, 0xCCFFFFFF.toInt()
                ),
                floatArrayOf(0f, 0.11f, 0.25f, 0.39f, 0.5f, 0.61f, 0.75f, 0.89f, 1f)
            )
        }
        rimPaint.shader?.setLocalMatrix(sweepMatrix)

        rimPaint.strokeWidth = when (style) {
            STYLE_MATERIAL -> (w * 0.02f).coerceAtLeast(2f)
            STYLE_GLOSS -> (w * 0.028f).coerceAtLeast(2.5f)
            STYLE_FROSTED -> (w * 0.026f).coerceAtLeast(2.5f)
            else -> (w * 0.024f).coerceAtLeast(2.5f)
        }
        canvas.drawPath(path, rimPaint)

        // Second, wider highlight band (Icon Composer: distance 16/1024).
        if (style == STYLE_GLASS || style == STYLE_FROSTED) {
            rimPaint.strokeWidth = (w * 0.045f).coerceAtLeast(4f)
            rimPaint.shader = SweepGradient(
                cx, cy,
                intArrayOf(
                    0x73FFFFFF, 0x00FFFFFF, 0x22000000, 0x00FFFFFF,
                    0x59FFFFFF, 0x00FFFFFF, 0x22000000, 0x00FFFFFF, 0x73FFFFFF
                ),
                floatArrayOf(0f, 0.11f, 0.25f, 0.39f, 0.5f, 0.61f, 0.75f, 0.89f, 1f)
            )
            rimPaint.shader?.setLocalMatrix(sweepMatrix)
            canvas.drawPath(path, rimPaint)
        }
    }

    private fun drawSource(canvas: Canvas, width: Int, height: Int) {
        if (style == STYLE_MATERIAL) {
            // Tonal M3 container tile behind the glyph (surfaceContainerHigh).
            val container = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF232632.toInt() }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), container)
            // Themed icons (Android 13+): when the app ships a monochrome
            // layer, tint it with the Material U primary on the container —
            // the glyph already sits in the adaptive safe zone, so it draws
            // full-canvas. Apps without a monochrome layer keep their
            // color glyph, inset on the container as before.
            val monochrome =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    source is AdaptiveIconDrawable
                ) {
                    try {
                        (source as AdaptiveIconDrawable).monochrome
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
            if (monochrome != null) {
                monochrome.setBounds(0, 0, width, height)
                monochrome.mutate()
                    .setColorFilter(0xFFA8C7FA.toInt(), PorterDuff.Mode.SRC_IN)
                monochrome.draw(canvas)
                monochrome.setColorFilter(null)
                return
            }
            // No monochrome layer: adapt the artwork itself so that every
            // icon takes the Material U look instead of keeping its
            // original colours. Adaptive icons contribute their foreground
            // layer as a tinted silhouette (the layer is a glyph on
            // transparency by design); legacy, pack and custom icons are
            // desaturated and washed with the primary colour, inset on the
            // container, which keeps their internal detail readable.
            val foreground =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    source is AdaptiveIconDrawable
                ) {
                    try {
                        (source as AdaptiveIconDrawable).foreground
                    } catch (_: Exception) {
                        null
                    }
                } else {
                    null
                }
            if (foreground != null) {
                val temp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                try {
                    foreground.setBounds(0, 0, width, height)
                    foreground.draw(Canvas(temp))
                    val tintPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = PorterDuffColorFilter(
                            0xFFA8C7FA.toInt(), PorterDuff.Mode.SRC_IN
                        )
                    }
                    canvas.drawBitmap(temp, 0f, 0f, tintPaint)
                } finally {
                    temp.recycle()
                }
            } else {
                drawMaterialMuted(canvas, width, height)
            }
            return
        }
        drawSourceDirect(canvas, width, height)
    }

    /**
     * Material U treatment for legacy/pack/custom artwork: render the icon
     * inset on the container, desaturate it and wash it with the primary
     * colour (SRC_ATOP keeps transparent areas transparent), so the whole
     * set shares the Material U tonal palette while staying readable.
     */
    private fun drawMaterialMuted(canvas: Canvas, width: Int, height: Int) {
        val inset = (width * 0.12f).toInt()
        val contentW = (width - 2 * inset).coerceAtLeast(1)
        val contentH = (height - 2 * inset).coerceAtLeast(1)
        val temp = Bitmap.createBitmap(contentW, contentH, Bitmap.Config.ARGB_8888)
        try {
            drawSourceDirect(Canvas(temp), contentW, contentH)
            if (alphaCoverage(temp) < 0.6f) {
                // Sparse glyph on transparency (e.g. the PhoneBox robot):
                // a desaturated wash would leave it washed out on the dark
                // container, so tint the silhouette itself instead.
                val tintPaint =
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = PorterDuffColorFilter(
                            0xFFA8C7FA.toInt(), PorterDuff.Mode.SRC_IN
                        )
                    }
                canvas.drawBitmap(temp, inset.toFloat(), inset.toFloat(), tintPaint)
                return
            }
            val muted = Bitmap.createBitmap(contentW, contentH, Bitmap.Config.ARGB_8888)
            try {
                val mutedCanvas = Canvas(muted)
                val satPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix().apply { setSaturation(0.5f) }
                    )
                }
                mutedCanvas.drawBitmap(temp, 0f, 0f, satPaint)
                val wash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFA8C7FA.toInt()
                    alpha = 56
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
                mutedCanvas.drawRect(0f, 0f, contentW.toFloat(), contentH.toFloat(), wash)
                canvas.drawBitmap(muted, inset.toFloat(), inset.toFloat(), bitmapPaint)
            } finally {
                muted.recycle()
            }
        } finally {
            temp.recycle()
        }
    }

    /** Fraction of sampled pixels that are (mostly) opaque. */
    private fun alphaCoverage(bitmap: Bitmap): Float {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0f
        val step = maxOf(1, minOf(w, h) / 24)
        var opaque = 0
        var total = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                total++
                if (android.graphics.Color.alpha(bitmap.getPixel(x, y)) >= 128) opaque++
                x += step
            }
            y += step
        }
        return if (total == 0) 0f else opaque.toFloat() / total.toFloat()
    }

    /**
     * Renders the source offscreen, then (per the adaptive-icon design
     * guidance that the background layer must fill the mask) fills the
     * squircle with the artwork's own edge colour when its edges are
     * transparent — icons whose background does not bleed to the canvas
     * edge otherwise show the wallpaper through the mask corners. Fully
     * opaque artwork is composited unchanged.
     */
    private fun drawSourceFilled(canvas: Canvas, width: Int, height: Int) {
        val temp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            drawSourceDirect(Canvas(temp), width, height)
            val fill = edgeFillColor(temp)
            if (fill != null && fill.second < 0.999f) {
                fillPaint.shader = null
                fillPaint.color = fill.first
                canvas.drawPath(path, fillPaint)
            }
            if (style == STYLE_FROSTED) {
                // Desaturate first: adaptive icon layers do not reliably
                // inherit a color filter. The muted artwork under the milky
                // pane is what gives frosted-glass packs their look.
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix().apply { setSaturation(0.42f) }
                    )
                    alpha = 238
                }
                canvas.drawBitmap(temp, 0f, 0f, paint)
            } else {
                canvas.drawBitmap(temp, 0f, 0f, bitmapPaint)
            }
        } finally {
            temp.recycle()
        }
    }

    /** Average opaque edge colour and edge coverage of [bitmap], or null. */
    private fun edgeFillColor(bitmap: Bitmap): Pair<Int, Float>? {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 4 || h <= 4) return null
        val step = maxOf(1, minOf(w, h) / 32)
        val insetX = (w * 0.2f).toInt()
        val insetY = (h * 0.2f).toInt()
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var opaque = 0
        var total = 0
        fun sample(x: Int, y: Int) {
            val pixel = bitmap.getPixel(x.coerceIn(0, w - 1), y.coerceIn(0, h - 1))
            total++
            if (android.graphics.Color.alpha(pixel) >= 128) {
                opaque++
                rSum += android.graphics.Color.red(pixel)
                gSum += android.graphics.Color.green(pixel)
                bSum += android.graphics.Color.blue(pixel)
            }
        }
        var x = insetX
        while (x < w - insetX) {
            sample(x, 1)
            sample(x, h - 2)
            x += step
        }
        var y = insetY
        while (y < h - insetY) {
            sample(1, y)
            sample(w - 2, y)
            y += step
        }
        if (opaque == 0 || total == 0) return null
        val color = android.graphics.Color.rgb(
            (rSum / opaque).toInt(),
            (gSum / opaque).toInt(),
            (bSum / opaque).toInt()
        )
        return color to opaque.toFloat() / total.toFloat()
    }

    private fun drawSourceDirect(canvas: Canvas, width: Int, height: Int) {
        // Material U themed icons keep a margin of container around the glyph.
        val inset = if (style == STYLE_MATERIAL) (width * 0.06f).toInt() else 0
        val target = Rect(inset, inset, width - inset, height - inset)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source is AdaptiveIconDrawable) {
            val background = source.background
            val foreground = source.foreground
            if (background != null && foreground != null) {
                // Draw the layers ourselves: the system would otherwise clip them
                // to its own (often circular) shape before we can re-mask them.
                background.setBounds(target)
                background.draw(canvas)
                foreground.setBounds(target)
                foreground.draw(canvas)
                return
            }
        }
        source.setBounds(target)
        source.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        source.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        source.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = source.intrinsicWidth

    override fun getIntrinsicHeight(): Int = source.intrinsicHeight

    override fun mutate(): Drawable {
        source.mutate()
        return this
    }

    override fun getConstantState(): ConstantState? = source.constantState

    override fun isStateful(): Boolean = source.isStateful

    override fun setState(state: IntArray): Boolean = source.setState(state)

    override fun jumpToCurrentState() {
        source.jumpToCurrentState()
    }

    companion object {
        const val STEPS = 96
        const val EXPONENT = 5f

        const val STYLE_CLASSIC = "classic"
        const val STYLE_GLASS = "glass"
        const val STYLE_FROSTED = "frosted"
        const val STYLE_GLOSS = "gloss"
        const val STYLE_MATERIAL = "material"

        /** Builds a superellipse (`|x|^n + |y|^n = 1`) that approximates the iOS icon shape. */
        fun buildSquircle(path: Path, width: Float, height: Float) {
            path.reset()
            val a = width / 2f
            val b = height / 2f
            val cx = a
            val cy = b
            val power = 2f / EXPONENT
            for (i in 0 until STEPS) {
                val t = 2.0 * Math.PI * i / STEPS
                val c = cos(t).toFloat()
                val s = sin(t).toFloat()
                val x = cx + a * sign(c) * abs(c).pow(power)
                val y = cy + b * sign(s) * abs(s).pow(power)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
    }
}
