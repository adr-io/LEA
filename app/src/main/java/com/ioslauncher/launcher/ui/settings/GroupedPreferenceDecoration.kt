package com.ioslauncher.launcher.ui.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView

/**
 * iOS grouped-list look for preference screens: all rows of one category are
 * drawn as a single rounded card (with hairline separators between rows)
 * instead of individual floating bubbles.
 */
class GroupedPreferenceDecoration(context: Context) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density

    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xF0161F2B.toInt()
    }
    private val hairlinePaint = Paint().apply {
        color = 0x1AFFFFFF.toInt()
        strokeWidth = (1f * density)
    }
    private val radius = 18f * density
    private val groupGap = (12f * density).toInt()
    private val hairlineInset = 16f * density

    private data class Info(val index: Int, val count: Int, val isHeader: Boolean = false)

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
            when {
                first && last -> canvas.drawRoundRect(rect, radius, radius, cardPaint)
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
                }
            }
            if (!last) {
                canvas.drawLine(
                    left + hairlineInset, bottom, right - hairlineInset, bottom, hairlinePaint
                )
            }
        }
    }
}
