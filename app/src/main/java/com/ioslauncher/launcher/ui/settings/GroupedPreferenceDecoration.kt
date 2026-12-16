package com.ioslauncher.launcher.ui.settings

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ioslauncher.launcher.util.LauncherTheme

/**
 * iOS grouped-list look for preference screens: all rows of one category are
 * drawn as a single rounded card (with hairline separators between rows)
 * instead of individual floating bubbles.
 */
class GroupedPreferenceDecoration(context: Context) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density

    // Theme-aware paints: iOS liquid glass (default) or Material U panels.
    // The activity is recreated on a theme switch, so reading the palette
    // once here is enough.
    private val palette = LauncherTheme.palette(context)

    // Liquid-glass card: translucent dark base + white frost sheen + hairline.
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.settingsCardFill
    }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        // Vertical sheen is set per card in onDraw (bounds-dependent).
        shader = null
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = palette.cardStroke
        strokeWidth = (1f * density)
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = (1.2f * density)
        // Catch-light along the top edge, fading towards the sides.
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, 1f,
            intArrayOf(palette.settingsRimTop, 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    private val hairlinePaint = Paint().apply {
        color = palette.hairline
        strokeWidth = (1f * density)
    }
    private val radius = palette.settingsCardRadiusDp * density
    private val groupGap = (12f * density).toInt()
    private val hairlineInset = 16f * density

    private data class Info(val index: Int, val count: Int, val isHeader: Boolean = false)

    @SuppressLint("RestrictedApi")
    private fun infoFor(parent: RecyclerView, view: View): Info? {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return null
        val adapter = parent.adapter as? PreferenceGroupAdapter ?: return null
        val preference = adapter.getItem(position) ?: return null
        // Category headers render as their own row; they get no card.
        if (preference is PreferenceCategory) return Info(0, 1, isHeader = true)
        // Rows can live in a PreferenceCategory or directly in the screen.
        val group = preference.parent as? androidx.preference.PreferenceGroup ?: return null
        val visible = (0 until group.preferenceCount)
            .map { group.getPreference(it) }
            .filter { it.isVisible }
        val index = visible.indexOf(preference)
        if (index < 0) return null
        return Info(index, visible.size)
    }

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val info = infoFor(parent, view) ?: return
        if (info.isHeader || info.index == 0) outRect.top = groupGap
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val info = infoFor(parent, child) ?: continue
            if (info.isHeader) continue
            val left = child.left.toFloat()
            val right = child.right.toFloat()
            val top = child.top.toFloat()
            val bottom = child.bottom.toFloat()
            val first = info.index == 0
            val last = info.index == info.count - 1
            val rect = RectF(left, top, right, bottom)
            // Frost sheen bound to this card's height (white fading downwards).
            sheenPaint.shader = android.graphics.LinearGradient(
                0f, top, 0f, bottom,
                intArrayOf(palette.settingsSheenTop, palette.settingsSheenMid, 0x00FFFFFF),
                floatArrayOf(0f, 0.45f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            when {
                first && last -> {
                    canvas.drawRoundRect(rect, radius, radius, cardPaint)
                    canvas.drawRoundRect(rect, radius, radius, sheenPaint)
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)
                }
                else -> {
                    // Corner radii: top-left, top-right, bottom-right, bottom-left.
                    val radii = when {
                        first -> floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
                        last -> floatArrayOf(0f, 0f, 0f, 0f, radius, radius, radius, radius)
                        else -> FloatArray(8)
                    }
                    val path = android.graphics.Path()
                    path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW)
                    canvas.drawPath(path, cardPaint)
                    canvas.drawPath(path, sheenPaint)
                    canvas.drawPath(path, strokePaint)
                }
            }
            // Catch-light along the top edge of the first card of a group.
            if (first) {
                val rim = RectF(
                    left + radius * 0.6f, top + 0.75f * density,
                    right - radius * 0.6f, top + 0.75f * density + rimPaint.strokeWidth
                )
                canvas.save()
                canvas.clipRect(rect)
                canvas.drawRoundRect(rim, rimPaint.strokeWidth, rimPaint.strokeWidth, rimPaint)
                canvas.restore()
            }
            if (!last) {
                canvas.drawLine(
                    left + hairlineInset, bottom, right - hairlineInset, bottom, hairlinePaint
                )
            }
        }
    }
}
