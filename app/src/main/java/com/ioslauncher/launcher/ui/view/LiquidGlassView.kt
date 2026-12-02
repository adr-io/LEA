package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.drawable.DrawableCompat
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPxF

class LiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cornerRadius = 28f
    private var glassAlpha = 0.12f
    private var borderAlpha = 0.3f
    private var tintColor = Color.WHITE
    private var blurRadius = 20f
    private val rectF = RectF()
    private var backgroundDrawable: Drawable? = null
    private var isPressed = false
    private var pressAlpha = 0f
    private val pressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var scale = 1f

    init {
        setupPaints()
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    private fun setupPaints() {
        paint.style = Paint.Style.FILL
        paint.isAntiAlias = true
        
        borderPaint.style = Paint.Style.STROKE
        borderPaint.strokeWidth = 1.5f
        borderPaint.isAntiAlias = true
        
        shadowPaint.style = Paint.Style.FILL
        shadowPaint.isAntiAlias = true
        shadowPaint.color = Color.argb(60, 0, 0, 0)
        
        highlightPaint.style = Paint.Style.FILL
        highlightPaint.isAntiAlias = true
        
        pressPaint.style = Paint.Style.FILL
        pressPaint.isAntiAlias = true
        pressPaint.color = Color.WHITE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        rectF.set(2f, 2f, width.toFloat() - 2f, height.toFloat() - 2f)
        
        // Draw shadow
        drawShadow(canvas)
        
        // Draw blurred background simulation
        drawGlassBackground(canvas)
        
        // Draw glass surface with gradient
        drawGlassSurface(canvas)
        
        // Draw inner highlight (top edge reflection)
        drawInnerHighlight(canvas)
        
        // Draw border highlight
        drawBorderHighlight(canvas)
        
        // Draw press state
        if (isPressed || pressAlpha > 0) {
            drawPressState(canvas)
        }
    }

    private fun drawShadow(canvas: Canvas) {
        val shadowRect = RectF(
            rectF.left + 4, rectF.top + 6,
            rectF.right - 4, rectF.bottom - 4
        )
        shadowPaint.color = Color.argb(40, 0, 0, 0)
        canvas.drawRoundRect(shadowRect, cornerRadius - 2, cornerRadius - 2, shadowPaint)
    }

    private fun drawGlassBackground(canvas: Canvas) {
        // Base frosted glass layer
        paint.color = Color.argb((255 * glassAlpha).toInt(), 
            Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor))
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint)
    }

    private fun drawGlassSurface(canvas: Canvas) {
        // Multi-stop gradient for realistic glass
        val gradient = LinearGradient(
            0f, 0f,
            0f, height.toFloat(),
            intArrayOf(
                Color.argb(46, 255, 255, 255),
                Color.argb(30, 255, 255, 255),
                Color.argb(26, 255, 255, 255),
                Color.argb(30, 255, 255, 255),
                Color.argb(40, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint)
        paint.shader = null
    }

    private fun drawInnerHighlight(canvas: Canvas) {
        // Thin top edge reflection instead of a big bright band.
        highlightPaint.style = Paint.Style.STROKE
        highlightPaint.strokeWidth = 1.5f
        highlightPaint.color = Color.argb((255 * borderAlpha * 0.5f).toInt(), 255, 255, 255)
        canvas.drawLine(
            rectF.left + cornerRadius, rectF.top + 1.5f,
            rectF.right - cornerRadius, rectF.top + 1.5f,
            highlightPaint
        )
    }

    private fun drawBorderHighlight(canvas: Canvas) {
        // Full border with subtle color shift
        borderPaint.color = Color.argb((255 * borderAlpha).toInt(), 255, 255, 255)
        canvas.drawRoundRect(
            RectF(rectF.left + 0.75f, rectF.top + 0.75f, rectF.right - 0.75f, rectF.bottom - 0.75f),
            cornerRadius - 0.75f, cornerRadius - 0.75f, borderPaint
        )
        
        // Bottom subtle shadow line
        borderPaint.color = Color.argb(25, 0, 0, 0)
        canvas.drawLine(
            rectF.left + cornerRadius, rectF.bottom - 1,
            rectF.right - cornerRadius, rectF.bottom - 1,
            borderPaint
        )
    }

    private fun drawPressState(canvas: Canvas) {
        pressPaint.alpha = (pressAlpha * 80).toInt()
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, pressPaint)
    }

    private fun animatePress(press: Boolean) {
        val targetAlpha = if (press) 1f else 0f
        val animator = android.animation.ValueAnimator.ofFloat(pressAlpha, targetAlpha).apply {
            duration = if (press) 50 else 150
            addUpdateListener { animation ->
                pressAlpha = animation.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun animateScale(targetScale: Float) {
        val animator = android.animation.ValueAnimator.ofFloat(scale, targetScale).apply {
            duration = 100
            interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener { animation ->
                scale = animation.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun draw(canvas: Canvas) {
        canvas.save()
        canvas.scale(scale, scale, width / 2f, height / 2f)
        super.draw(canvas)
        canvas.restore()
    }

    fun setCornerRadius(radius: Float) {
        cornerRadius = radius
        invalidate()
    }

    fun setGlassAlpha(alpha: Float) {
        glassAlpha = alpha.coerceIn(0f, 0.3f)
        invalidate()
    }

    fun setBorderAlpha(alpha: Float) {
        borderAlpha = alpha.coerceIn(0f, 1f)
        invalidate()
    }

    fun setTintColor(color: Int) {
        tintColor = color
        invalidate()
    }

    fun setBlurRadius(radius: Float) {
        blurRadius = radius
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // Only take the full size when the parent gives us an exact one. For
        // wrap_content cards the glass is just a background and must not inflate
        // the card to the whole available height.
        val width = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else 0
        val height = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(heightMeasureSpec)
        } else 0
        setMeasuredDimension(width, height)
    }
}

class LiquidGlassCard @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : androidx.cardview.widget.CardView(context, attrs, defStyleAttr) {

    private val glassView = LiquidGlassView(context)

    init {
        setPreventCornerOverlap(true)
        setClipToOutline(true)
        radius = dpToPxF(22f)
        cardElevation = 0f
        setBackgroundColor(Color.TRANSPARENT)

        addView(glassView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun getGlassView(): LiquidGlassView = glassView
}

class LiquidGlassFolderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val folderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var apps: List<android.graphics.drawable.Drawable> = emptyList()
    private var folderName = ""
    private var cornerRadius = 28f
    private var isExpanded = false
    private var expansionProgress = 0f

    init {
        setupPaints()
        setWillNotDraw(false)
    }

    private fun setupPaints() {
        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        
        iconPaint.isAntiAlias = true
        iconPaint.isFilterBitmap = true
        
        textPaint.isAntiAlias = true
        textPaint.textSize = 14f
        textPaint.color = Color.WHITE
        textPaint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        textPaint.textAlign = Paint.Align.CENTER
        
        folderBgPaint.isAntiAlias = true
        folderBgPaint.style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val rectF = RectF(4f, 4f, width.toFloat() - 4f, height.toFloat() - 4f)
        
        // Draw glass background with gradient
        val gradient = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.argb(60, 255, 255, 255),
                Color.argb(30, 255, 255, 255),
                Color.argb(18, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint)
        paint.shader = null
        
        // Draw border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(80, 255, 255, 255)
        canvas.drawRoundRect(
            RectF(1.5f, 1.5f, width - 1.5f, height - 1.5f),
            cornerRadius - 1.5f, cornerRadius - 1.5f, paint
        )
        paint.style = Paint.Style.FILL
        
        if (isExpanded && expansionProgress > 0) {
            drawExpandedFolder(canvas, rectF)
        } else {
            drawFolderPreview(canvas, rectF)
        }
    }

    private fun drawFolderPreview(canvas: Canvas, rectF: RectF) {
        val iconSize = (width * 0.38f).coerceAtMost(height * 0.38f)
        val spacing = iconSize * 0.12f
        val startX = (width - (iconSize * 2 + spacing)) / 2f
        val startY = (height - (iconSize * 2 + spacing)) / 2f
        
        for (i in 0 until apps.size.coerceAtMost(4)) {
            val row = i / 2
            val col = i % 2
            val x = startX + col * (iconSize + spacing)
            val y = startY + row * (iconSize + spacing)
            val r = RectF(x, y, x + iconSize, y + iconSize)
            
            // Mini glass background for each icon
            paint.color = Color.argb(55, 255, 255, 255)
            canvas.drawRoundRect(r, 14f, 14f, paint)
            
            // Icon border
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = Color.argb(60, 255, 255, 255)
            canvas.drawRoundRect(r, 14f, 14f, paint)
            paint.style = Paint.Style.FILL
            
            apps[i].setBounds(r.left.toInt() + 4, r.top.toInt() + 4, r.right.toInt() - 4, r.bottom.toInt() - 4)
            apps[i].draw(canvas)
        }
        
        // Folder name
        if (folderName.isNotEmpty()) {
            textPaint.textSize = 13f
            val textY = height - 20f
            canvas.drawText(folderName, width / 2f, textY, textPaint)
        }
    }

    private fun drawExpandedFolder(canvas: Canvas, rectF: RectF) {
        val expandedRect = RectF(
            rectF.left + 12, rectF.top + 12,
            rectF.right - 12, rectF.bottom - 12
        )
        
        val gradient = LinearGradient(
            0f, expandedRect.top, 0f, expandedRect.bottom,
            intArrayOf(
                Color.argb(80, 255, 255, 255),
                Color.argb(40, 255, 255, 255),
                Color.argb(25, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.3f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRoundRect(expandedRect, 22f, 22f, paint)
        paint.shader = null
        
        // Folder name at top
        textPaint.textSize = 18f
        textPaint.color = Color.WHITE
        canvas.drawText(folderName, width / 2f, expandedRect.top + 44f, textPaint)
    }

    fun setApps(apps: List<android.graphics.drawable.Drawable>) {
        this.apps = apps
        invalidate()
    }

    fun setFolderName(name: String) {
        folderName = name
        invalidate()
    }

    fun setExpanded(expanded: Boolean, animated: Boolean = true) {
        isExpanded = expanded
        if (animated) {
            val target = if (expanded) 1f else 0f
            android.animation.ValueAnimator.ofFloat(expansionProgress, target).apply {
                duration = 300
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener { expansionProgress = it.animatedValue as Float; invalidate() }
                start()
            }
        } else {
            expansionProgress = if (expanded) 1f else 0f
            invalidate()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}