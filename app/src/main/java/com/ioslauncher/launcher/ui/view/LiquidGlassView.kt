package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.drawable.DrawableCompat
import com.ioslauncher.launcher.R

class LiquidGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cornerRadius = 28f
    private var glassAlpha = 0.15f
    private var borderAlpha = 0.3f
    private var tintColor = Color.WHITE
    private var blurRadius = 20f
    private val rectF = RectF()
    private var backgroundDrawable: Drawable? = null
    private var isPressed = false
    private var pressAlpha = 0f
    private val pressPaint = Paint(Paint.ANTI_ALIAS_FLAG)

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
        
        blurPaint.style = Paint.Style.FILL
        blurPaint.isAntiAlias = true
        
        pressPaint.style = Paint.Style.FILL
        pressPaint.isAntiAlias = true
        pressPaint.color = Color.WHITE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        rectF.set(0f, 0f, width.toFloat(), height.toFloat())
        
        // Draw blurred background simulation
        drawGlassBackground(canvas)
        
        // Draw glass surface
        drawGlassSurface(canvas)
        
        // Draw border highlight
        drawBorderHighlight(canvas)
        
        // Draw press state
        if (isPressed || pressAlpha > 0) {
            drawPressState(canvas)
        }
    }

    private fun drawGlassBackground(canvas: Canvas) {
        // Simulate frosted glass by drawing a semi-transparent layer
        paint.color = Color.argb((255 * glassAlpha).toInt(), Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor))
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint)
    }

    private fun drawGlassSurface(canvas: Canvas) {
        // Main glass fill with subtle gradient
        val gradient = LinearGradient(
            0f, 0f,
            0f, height.toFloat(),
            intArrayOf(
                Color.argb(40, 255, 255, 255),
                Color.argb(20, 255, 255, 255),
                Color.argb(10, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint)
        paint.shader = null
    }

    private fun drawBorderHighlight(canvas: Canvas) {
        // Top highlight (light reflection)
        borderPaint.color = Color.argb((255 * borderAlpha * 0.8).toInt(), 255, 255, 255)
        val highlightRect = RectF(
            rectF.left + 1, rectF.top + 1,
            rectF.right - 1, rectF.top + cornerRadius
        )
        canvas.drawRoundRect(highlightRect, cornerRadius - 1, cornerRadius - 1, borderPaint)
        
        // Full border
        borderPaint.color = Color.argb((255 * borderAlpha).toInt(), 255, 255, 255)
        canvas.drawRoundRect(
            RectF(rectF.left + 0.75f, rectF.top + 0.75f, rectF.right - 0.75f, rectF.bottom - 0.75f),
            cornerRadius - 0.75f, cornerRadius - 0.75f, borderPaint
        )
        
        // Bottom subtle shadow line
        borderPaint.color = Color.argb(30, 0, 0, 0)
        canvas.drawLine(
            rectF.left + cornerRadius, rectF.bottom - 1,
            rectF.right - cornerRadius, rectF.bottom - 1,
            borderPaint
        )
    }

    private fun drawPressState(canvas: Canvas) {
        pressPaint.alpha = (pressAlpha * 60).toInt()
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, pressPaint)
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        when (event.action) {
            android.view.MotionEvent.ACTION_DOWN -> {
                isPressed = true
                animatePress(true)
                return true
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                animatePress(false)
                performClick()
                return true
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                val inBounds = event.x >= 0 && event.x <= width && event.y >= 0 && event.y <= height
                if (isPressed != inBounds) {
                    isPressed = inBounds
                    animatePress(inBounds)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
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

    fun setCornerRadius(radius: Float) {
        cornerRadius = radius
        invalidate()
    }

    fun setGlassAlpha(alpha: Float) {
        glassAlpha = alpha.coerceIn(0f, 1f)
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
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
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
        radius = 28f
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
        textPaint.typeface = android.graphics.Typeface.create("san-serif-medium", android.graphics.Typeface.NORMAL)
        textPaint.textAlign = Paint.Align.CENTER
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        val rectF = RectF(0f, 0f, width.toFloat(), height.toFloat())
        
        // Draw glass background
        val gradient = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.argb(50, 255, 255, 255),
                Color.argb(25, 255, 255, 255),
                Color.argb(15, 255, 255, 255)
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
            RectF(0.75f, 0.75f, width - 0.75f, height - 0.75f),
            cornerRadius - 0.75f, cornerRadius - 0.75f, paint
        )
        paint.style = Paint.Style.FILL
        
        if (isExpanded && expansionProgress > 0) {
            drawExpandedFolder(canvas, rectF)
        } else {
            drawFolderPreview(canvas, rectF)
        }
    }

    private fun drawFolderPreview(canvas: Canvas, rectF: RectF) {
        val iconSize = (width * 0.35f).coerceAtMost(height * 0.35f)
        val spacing = iconSize * 0.15f
        val startX = (width - (iconSize * 2 + spacing)) / 2f
        val startY = (height - (iconSize * 2 + spacing)) / 2f
        
        val iconRect = RectF(startX, startY, startX + iconSize, startY + iconSize)
        
        // Draw up to 4 app icons in a 2x2 grid
        for (i in 0 until apps.size.coerceAtMost(4)) {
            val row = i / 2
            val col = i % 2
            val x = startX + col * (iconSize + spacing)
            val y = startY + row * (iconSize + spacing)
            val r = RectF(x, y, x + iconSize, y + iconSize)
            
            // Mini glass background for each icon
            paint.color = Color.argb(60, 255, 255, 255)
            canvas.drawRoundRect(r, 12f, 12f, paint)
            
            apps[i].setBounds(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
            apps[i].draw(canvas)
        }
        
        // Folder name
        if (folderName.isNotEmpty()) {
            textPaint.textSize = 13f
            val textY = height - 24f
            canvas.drawText(folderName, width / 2f, textY, textPaint)
        }
    }

    private fun drawExpandedFolder(canvas: Canvas, rectF: RectF) {
        // Expanded folder background
        val expandedRect = RectF(
            rectF.left + 16, rectF.top + 16,
            rectF.right - 16, rectF.bottom - 16
        )
        
        val gradient = LinearGradient(
            0f, expandedRect.top, 0f, expandedRect.bottom,
            intArrayOf(
                Color.argb(70, 255, 255, 255),
                Color.argb(35, 255, 255, 255),
                Color.argb(20, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.3f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = gradient
        canvas.drawRoundRect(expandedRect, 20f, 20f, paint)
        paint.shader = null
        
        // Folder name at top
        textPaint.textSize = 18f
        textPaint.color = Color.WHITE
        canvas.drawText(folderName, width / 2f, expandedRect.top + 40f, textPaint)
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