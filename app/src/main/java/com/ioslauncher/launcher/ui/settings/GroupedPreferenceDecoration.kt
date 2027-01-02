package com.ioslauncher.launcher.ui.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView

/**
 * Draws one Material 3 surface card per visible preference group, including
 * when the first row of that group has scrolled off screen.
 */
class GroupedPreferenceDecoration(context: Context) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density
    private val radius = 20f * density
    private val groupGap = (12f * density).toInt()
    private val hairlineInset = 72f * density
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = themeColor(context, com.google.android.material.R.attr.colorSurfaceContainer)
    }
    private val hairlinePaint = Paint().apply {
        color = themeColor(context, com.google.android.material.R.attr.colorOutlineVariant)
        strokeWidth = 1f * density
        alpha = 90
    }
    private val cardRect = RectF()

    private data class Info(
        val index: Int,
        val count: Int,
        val group: PreferenceGroup?,
        val isHeader: Boolean = false
    )

    private fun infoFor(parent: RecyclerView, view: View): Info? {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return null
        val adapter = parent.adapter as? PreferenceGroupAdapter ?: return null
        val preference = adapter.getItem(position) ?: return null
        if (preference is PreferenceCategory) return Info(0, 1, null, isHeader = true)
        val group = preference.parent ?: return null
        val visible = (0 until group.preferenceCount)
            .map { group.getPreference(it) }
            .filter { it.isVisible }
        val index = visible.indexOf(preference)
        if (index < 0) return null
        return Info(index, visible.size, group)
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
        val drawn = HashSet<PreferenceGroup>()
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val info = infoFor(parent, child) ?: continue
            if (info.isHeader) continue
            val group = info.group ?: continue
            if (drawn.add(group)) {
                var top = child.top
                var bottom = child.bottom
                var left = child.left
                var right = child.right
                for (j in 0 until parent.childCount) {
                    val sibling = parent.getChildAt(j)
                    val siblingInfo = infoFor(parent, sibling) ?: continue
                    if (siblingInfo.group !== group) continue
                    top = minOf(top, sibling.top)
                    bottom = maxOf(bottom, sibling.bottom)
                    left = minOf(left, sibling.left)
                    right = maxOf(right, sibling.right)
                }
                cardRect.set(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
                canvas.drawRoundRect(cardRect, radius, radius, cardPaint)
            }
            if (info.index != info.count - 1) {
                canvas.drawLine(
                    child.left + hairlineInset,
                    child.bottom.toFloat(),
                    child.right - hairlineInset,
                    child.bottom.toFloat(),
                    hairlinePaint
                )
            }
        }
    }

    private fun themeColor(context: Context, attr: Int): Int {
        val value = TypedValue()
        return if (context.theme.resolveAttribute(attr, value, true)) value.data
        else 0xFFECEEF4.toInt()
    }
}
