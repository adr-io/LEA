package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup

/**
 * Fixed home-screen grid. Unlike [androidx.recyclerview.widget.GridLayoutManager],
 * a child can span rows as well as columns, which is what 2×2 / 4×2 / 4×4
 * widgets need.
 */
class HomeGridLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    var columns: Int = 4
    var rows: Int = 6

    class LayoutParams(
        val col: Int,
        val row: Int,
        val spanX: Int,
        val spanY: Int
    ) : ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        val cellW = cellWidth(width)
        val cellH = cellHeight(height)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val lp = child.layoutParams as? LayoutParams ?: continue
            val childW = (cellW * lp.spanX).coerceAtLeast(0)
            val childH = (cellH * lp.spanY).coerceAtLeast(0)
            child.measure(
                MeasureSpec.makeMeasureSpec(childW, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(childH, MeasureSpec.EXACTLY)
            )
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val cellW = cellWidth(width)
        val cellH = cellHeight(height)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val lp = child.layoutParams as? LayoutParams ?: continue
            val left = paddingLeft + lp.col * cellW
            val top = paddingTop + lp.row * cellH
            child.layout(left, top, left + cellW * lp.spanX, top + cellH * lp.spanY)
        }
    }

    fun cellWidth(totalWidth: Int = width): Int {
        val inner = (totalWidth - paddingLeft - paddingRight).coerceAtLeast(columns)
        return inner / columns.coerceAtLeast(1)
    }

    fun cellHeight(totalHeight: Int = height): Int {
        val inner = (totalHeight - paddingTop - paddingBottom).coerceAtLeast(rows)
        return inner / rows.coerceAtLeast(1)
    }
}
