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
import android.graphics.RectF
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
    private val style: String = STYLE_GLASS,
    private val tintColor: Int = DEFAULT_TINT,
    private val backplate: Boolean = false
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
        if (style == STYLE_PLAIN) {
            // Android Legacy pack: shape-true artwork with no imposed
            // frame at all — no clip, no gloss, no rim. The motive keeps
            // its own silhouette on transparency (see drawPlain).
            drawSourceDirect(wideCanvas, wideWidth, wideHeight)
        } else {
            wideCanvas.clipPath(path)
            if (style == STYLE_MATERIAL) {
                drawSource(wideCanvas, wideWidth, wideHeight)
            } else {
                // Liquid Glass over the artwork. Probe the edges on a tiny
                // render first: only icons whose edges are transparent get
                // the mask filled with their own edge colour. Fully opaque
                // artwork draws directly — no second full-size bitmap,
                // which keeps low-memory tablets safe.
                if (backplate) {
                    // Unthemed third-party artwork sits on one shared glass
                    // plate so mixed system icons still read as one set.
                    drawUnthemedPlate(wideCanvas, wideWidth, wideHeight)
                    drawSourceInset(wideCanvas, wideWidth, wideHeight, 0.18f)
                } else {
                    val fill = probeEdgeFill()
                    if (fill != null && fill.second < 0.999f) {
                        fillPaint.shader = null
                        fillPaint.color = fill.first
                        wideCanvas.drawPath(path, fillPaint)
                    }
                    drawSourceDirect(wideCanvas, wideWidth, wideHeight)
                }
            }
            drawMaterial(wideCanvas, wideWidth, wideHeight)
        }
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
     *     *  - glass:   rim + specular sweep + inner bottom shadow (Liquid Glass)
     *  - frosted: desaturated artwork under a milky white pane with a cool
     *             corner glow (inspired by frosted-glass icon packs)
     *     *  - material: flat Material U look — tonal container tile, icon glyph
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
        }

        // Angle-dependent rim. A sweep gradient rotates so 0° = top edge:
        // white highlights above/below, darker edges on both sides.
        sweepMatrix.setRotate(-90f, cx, cy)

        rimPaint.shader = when (style) {
            STYLE_MATERIAL -> SweepGradient(
                cx, cy, 0x4D44474F.toInt(), 0x4D44474F.toInt()
            )
            else -> SweepGradient(
                cx, cy,
                intArrayOf(
                    0xE6FFFFFF.toInt(), 0x00FFFFFF, 0x40000000, 0x00FFFFFF,
                    0xD9FFFFFF.toInt(), 0x00FFFFFF, 0x40000000, 0x00FFFFFF, 0xE6FFFFFF.toInt()
                ),
                floatArrayOf(0f, 0.11f, 0.25f, 0.39f, 0.5f, 0.61f, 0.75f, 0.89f, 1f)
            )
        }
        rimPaint.shader?.setLocalMatrix(sweepMatrix)

        rimPaint.strokeWidth = when (style) {
            STYLE_MATERIAL -> (w * 0.02f).coerceAtLeast(2f)
            else -> (w * 0.024f).coerceAtLeast(2.5f)
        }
        canvas.drawPath(path, rimPaint)

        // Second, wider highlight band (Icon Composer: distance 16/1024).
        if (style == STYLE_GLASS) {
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
                    .setColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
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
                val glyph = unwrapAdaptive(foreground)
                val temp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                try {
                    glyph.setBounds(0, 0, width, height)
                    glyph.draw(Canvas(temp))
                    if (alphaCoverage(temp) < 0.05f) {
                        // Nested adaptive foreground rendered empty (see
                        // drawPlain): silhouette the complete artwork.
                        drawAdaptiveComposite(Canvas(temp), width, height)
                    }
                    val tintPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = PorterDuffColorFilter(
                            tintColor, PorterDuff.Mode.SRC_IN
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
            if (alphaCoverage(temp) < 0.35f) {
                // Sparse glyph on transparency (e.g. the PhoneBox robot):
                // a desaturated wash would leave it washed out on the dark
                // container, so tint the silhouette itself instead.
                val tintPaint =
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = PorterDuffColorFilter(
                            tintColor, PorterDuff.Mode.SRC_IN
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
                    color = tintColor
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
     * Renders the source at 24px and samples its edge coverage/colour.
     * Cheap stand-in for a full-size render when deciding whether the
     * mask needs filling (see the adaptive-icon background guidance).
     */
    private fun probeEdgeFill(): Pair<Int, Float>? {
        val probe = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        return try {
            drawSourceDirect(Canvas(probe), 24, 24)
            edgeFillColor(probe)
        } catch (_: Throwable) {
            null
        } finally {
            probe.recycle()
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

    private fun drawUnthemedPlate(canvas: Canvas, width: Int, height: Int) {
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(0xFF3A3D46.toInt(), 0xFF1C1E24.toInt()),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fillPaint)
        fillPaint.shader = null
    }

    private fun drawSourceInset(canvas: Canvas, width: Int, height: Int, insetFraction: Float) {
        val insetX = (width * insetFraction).toInt()
        val insetY = (height * insetFraction).toInt()
        val checkpoint = canvas.save()
        canvas.translate(insetX.toFloat(), insetY.toFloat())
        drawSourceDirect(canvas, width - insetX * 2, height - insetY * 2)
        canvas.restoreToCount(checkpoint)
    }

    private fun drawSourceDirect(canvas: Canvas, width: Int, height: Int) {
        if (style == STYLE_PLAIN) {
            drawPlain(canvas, width, height)
            return
        }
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
                if (style == STYLE_GLASS) {
                    // Adaptive assets keep their glyph inside a safe zone
                    // (66/108 of the canvas), which reads small next to
                    // full-bleed icons. Expand the foreground by ~30% so
                    // glyphs fill the tile uniformly, iOS-style; the
                    // squircle clip keeps everything inside the mask.
                    val grow = (target.width() * 0.15f).toInt()
                    foreground.setBounds(
                        target.left - grow, target.top - grow,
                        target.right + grow, target.bottom + grow
                    )
                } else {
                    foreground.setBounds(target)
                }
                foreground.draw(canvas)
                return
            }
        }
        source.setBounds(target)
        source.draw(canvas)
    }

    /**
     * Draws the complete adaptive artwork (background + foreground at
     * tile bounds, no mask of our own). Used as the fallback when a
     * foreground layer paints nothing on its own (nested adaptive icons)
     * and for the legacy composite case.
     */
    private fun drawAdaptiveComposite(canvas: Canvas, width: Int, height: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            source !is AdaptiveIconDrawable
        ) {
            source.setBounds(0, 0, width, height)
            source.draw(canvas)
            return
        }
        val adaptive = source as AdaptiveIconDrawable
        val background = try {
            adaptive.background
        } catch (_: Exception) {
            null
        }
        val fg = try {
            adaptive.foreground
        } catch (_: Exception) {
            null
        }
        if (background != null && fg != null) {
            background.setBounds(0, 0, width, height)
            background.draw(canvas)
            fg.setBounds(0, 0, width, height)
            fg.draw(canvas)
        } else {
            source.setBounds(0, 0, width, height)
            source.draw(canvas)
        }
    }

    /**
     * Android Legacy rendering, oriented at old Android (Galaxy S3/S4/S5
     * era) and the classic shape-true app icons: no squircle, no box, no
     * circle forced around the artwork. Adaptive icons contribute only
     * their foreground layer, scaled up so the glyph fills the tile;
     * legacy bitmaps keep their aspect on transparency. Dark grey/black
     * glyphs that would vanish on dark wallpapers are tinted light.
     */
    private fun drawPlain(canvas: Canvas, width: Int, height: Int) {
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
            val glyph = unwrapAdaptive(foreground)
            val grow = (width * 0.22f).toInt()
            // Probe first: it renders the drawable at 24px and leaves its
            // bounds there, so the grown bounds are applied afterwards.
            val (lum, spread) = foregroundProbe(glyph)
            // Render offscreen at positive bounds: some foregrounds are
            // nested adaptive icons (e.g. Vanadium/Chrome) whose draw
            // produces nothing at negative origins.
            val grownSize = width + 2 * grow
            val temp = Bitmap.createBitmap(grownSize, grownSize, Bitmap.Config.ARGB_8888)
            try {
                glyph.setBounds(0, 0, grownSize, grownSize)
                glyph.draw(Canvas(temp))
                if (alphaCoverage(temp) < 0.05f) {
                    // Nested adaptive foregrounds (Vanadium/Chrome) paint
                    // nothing on their own: fall back to the complete
                    // artwork at tile bounds.
                    drawAdaptiveComposite(canvas, width, height)
                    return
                }
                if (lum < 0.38f && spread < 48f) {
                    val tintPaint =
                        Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                            colorFilter = PorterDuffColorFilter(
                                0xFFE8ECF5.toInt(), PorterDuff.Mode.SRC_IN
                            )
                        }
                    canvas.drawBitmap(temp, (-grow).toFloat(), (-grow).toFloat(), tintPaint)
                } else {
                    canvas.drawBitmap(temp, (-grow).toFloat(), (-grow).toFloat(), bitmapPaint)
                }
            } finally {
                temp.recycle()
            }
            return
        }
        val intrinsicW = source.intrinsicWidth
        val intrinsicH = source.intrinsicHeight
        if (intrinsicW <= 0 || intrinsicH <= 0) {
            source.setBounds(0, 0, width, height)
            source.draw(canvas)
            return
        }
        val scale = minOf(
            width.toFloat() / intrinsicW,
            height.toFloat() / intrinsicH
        )
        val drawW = (intrinsicW * scale).toInt().coerceAtLeast(1)
        val drawH = (intrinsicH * scale).toInt().coerceAtLeast(1)
        val left = (width - drawW) / 2
        val top = (height - drawH) / 2
        val temp = Bitmap.createBitmap(drawW, drawH, Bitmap.Config.ARGB_8888)
        try {
            source.setBounds(left, top, left + drawW, top + drawH)
            val tempCanvas = Canvas(temp)
            tempCanvas.translate(-left.toFloat(), -top.toFloat())
            source.draw(tempCanvas)
            if (alphaCoverage(temp) < 0.6f && bitmapLuminance(temp) < 0.42f) {
                val tintPaint =
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                        colorFilter = PorterDuffColorFilter(
                            0xFFE8ECF5.toInt(), PorterDuff.Mode.SRC_IN
                        )
                    }
                canvas.drawBitmap(temp, left.toFloat(), top.toFloat(), tintPaint)
            } else {
                canvas.drawBitmap(temp, left.toFloat(), top.toFloat(), bitmapPaint)
            }
        } finally {
            temp.recycle()
        }
    }

    /**
     * Some apps (Vanadium/Chrome) nest an adaptive icon inside the
     * foreground layer. Drawing that nested adaptive icon itself paints
     * nothing in our offscreen renders, so unwrap to the actual glyph
     * layer underneath.
     */
    private fun unwrapAdaptive(drawable: Drawable): Drawable {
        var current: Drawable = drawable
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            while (current is AdaptiveIconDrawable) {
                current = try {
                    (current as AdaptiveIconDrawable).foreground
                } catch (_: Exception) {
                    null
                } ?: break
            }
        }
        return current
    }

    /** Mean luminance (0..1) and channel spread of a 24px probe render. */
    private fun foregroundProbe(drawable: Drawable): Pair<Float, Float> {
        val probe = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        return try {
            drawable.setBounds(0, 0, 24, 24)
            drawable.draw(Canvas(probe))
            var lumSum = 0f
            var spreadSum = 0f
            var count = 0
            for (y in 0 until 24) {
                for (x in 0 until 24) {
                    val pixel = probe.getPixel(x, y)
                    if (android.graphics.Color.alpha(pixel) >= 128) {
                        val r = android.graphics.Color.red(pixel)
                        val g = android.graphics.Color.green(pixel)
                        val b = android.graphics.Color.blue(pixel)
                        lumSum += 0.2126f * r + 0.7152f * g + 0.0722f * b
                        spreadSum += (maxOf(r, g, b) - minOf(r, g, b)).toFloat()
                        count++
                    }
                }
            }
            if (count == 0) {
                1f to 255f
            } else {
                (lumSum / count) / 255f to spreadSum / count
            }
        } catch (_: Throwable) {
            1f to 255f
        } finally {
            probe.recycle()
        }
    }

    /** Mean relative luminance over opaque pixels (1f when none/too small). */
    private fun bitmapLuminance(bitmap: Bitmap): Float {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 1f
        val step = maxOf(1, minOf(w, h) / 24)
        var sum = 0f
        var count = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val pixel = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(pixel) >= 128) {
                    sum += 0.2126f * android.graphics.Color.red(pixel) +
                        0.7152f * android.graphics.Color.green(pixel) +
                        0.0722f * android.graphics.Color.blue(pixel)
                    count++
                }
                x += step
            }
            y += step
        }
        return if (count == 0) 1f else (sum / count) / 255f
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
        /** Fallback Material U tint when no explicit colour is passed. */
        const val DEFAULT_TINT: Int = 0xFFA8C7FA.toInt()

        const val STEPS = 96
        const val EXPONENT = 5f

        const val STYLE_GLASS = "glass"
        const val STYLE_MATERIAL = "material"
        const val STYLE_PLAIN = "plain"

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
