package com.ioslauncher.launcher.ui

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.ResponsiveLayout

/**
 * Helpers that build iOS-style bottom sheets: a rounded dark card with
 * centered rows and hairline separators, plus a separate cancel card.
 */
object IosSheets {

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

    private fun matchParent(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    /** Wraps [content] in a bottom-anchored dialog with dim and slide-up. */
    fun show(context: Context, content: LinearLayout): Dialog {
        val dialog = Dialog(context)
        dialog.setContentView(content)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.BOTTOM)
            setDimAmount(0.5f)
            setWindowAnimations(android.R.style.Animation_Dialog)
        }
        dialog.show()
        return dialog
    }

    /** Root container: horizontal margins plus bottom spacing. */
    fun root(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        // On tablets the card is centred within 560dp instead of stretching
        // across the whole width; phones keep the 10dp margins.
        val side = ResponsiveLayout.centeredSidePaddingPx(context, 560, 10f)
        setPadding(side, 0, side, dp(context, 14))
    }

    /** The main rounded card that holds the rows. */
    fun card(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = LauncherTheme.sheetBackground(context)
        setPadding(0, dp(context, 8), 0, dp(context, 8))
    }

    fun hairline(context: Context): View = View(context).apply {
        setBackgroundColor(LauncherTheme.palette(context).hairline)
    }

    fun spacer(context: Context, heightDp: Int = 10): View = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, heightDp))
    }

    fun row(
        context: Context,
        label: String,
        bold: Boolean = false,
        destructive: Boolean = false,
        onClick: (() -> Unit)? = null
    ): TextView = TextView(context).apply {
        text = label
        textSize = 17f
        setTypeface(typeface, if (bold) Typeface.BOLD else Typeface.NORMAL)
        val palette = LauncherTheme.palette(context)
        setTextColor(if (destructive) palette.destructive else palette.textPrimary)
        gravity = Gravity.CENTER
        minHeight = dp(context, 54)
        maxHeight = dp(context, 54)
        setOnClickListener { onClick?.invoke() }
    }

    /** Small grey centered title row (iOS group header inside a sheet). */
    fun title(context: Context, label: String): TextView = TextView(context).apply {
        text = label
        textSize = 13f
        setTextColor(LauncherTheme.palette(context).textSecondary)
        gravity = Gravity.CENTER
        minHeight = dp(context, 42)
        maxHeight = dp(context, 42)
    }

    /** A full-width standalone card, e.g. the cancel button. */
    fun standalone(
        context: Context,
        label: String,
        bold: Boolean = true,
        onClick: (() -> Unit)? = null
    ): TextView = TextView(context).apply {
        text = label
        textSize = 17f
        setTypeface(typeface, if (bold) Typeface.BOLD else Typeface.NORMAL)
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        minHeight = dp(context, 56)
        background = LauncherTheme.sheetBackground(context)
        setOnClickListener { onClick?.invoke() }
    }

    /**
     * Generic action sheet: optional grey title row, then the given actions,
     * then a separate cancel card. Returns the dialog.
     */
    fun actionSheet(
        context: Context,
        title: String?,
        actions: List<Pair<String, () -> Unit>>,
        destructive: Boolean = false,
        onCancel: () -> Unit = {}
    ): Dialog {
        val card = card(context)
        title?.let {
            card.addView(title(context, it))
            card.addView(hairline(context), matchParent())
        }
        actions.forEachIndexed { index, (label, action) ->
            if (index > 0) card.addView(hairline(context), matchParent())
            card.addView(row(context, label, destructive = destructive), matchParent())
        }
        val root = root(context)
        root.addView(card, matchParent())
        root.addView(spacer(context))
        root.addView(standalone(context, context.getString(R.string.cancel)), matchParent())
        return show(context, root).also { dialog ->
            // Wire the actions now that the dialog exists.
            var child = 0
            var rowIndex = 0
            var skipTitle = title != null
            for (i in 0 until card.childCount) {
                val rowView = card.getChildAt(i)
                if (rowView !is TextView) continue
                if (skipTitle) {
                    skipTitle = false
                    continue
                }
                val action = actions.getOrNull(rowIndex)?.second
                rowView.setOnClickListener {
                    dialog.dismiss()
                    action?.invoke()
                }
                rowIndex++
            }
            (root.getChildAt(root.childCount - 1) as TextView).setOnClickListener {
                dialog.dismiss()
                onCancel()
            }
        }
    }

    /**
     * Slider sheet: title row, live value label, seek bar, OK and Cancel as
     * separate cards. [onCommit] runs when the user taps OK.
     */
    fun slider(
        context: Context,
        title: String,
        initial: Int,
        min: Int,
        max: Int,
        step: Int,
        format: (Int) -> String,
        onCommit: (Int) -> Unit
    ): Dialog {
        val card = card(context)
        card.addView(title(context, title))

        val label = TextView(context).apply {
            textSize = 15f
            setTextColor(LauncherTheme.palette(context).textPrimary)
            gravity = Gravity.CENTER
            setPadding(dp(context, 20), dp(context, 8), dp(context, 20), dp(context, 12))
            text = format(initial)
        }
        card.addView(label, matchParent())

        val seek = SeekBar(context).apply {
            this.max = ((max - min) / step).coerceAtLeast(1)
            progress = ((initial - min) / step).coerceIn(0, this.max)
            val palette = LauncherTheme.palette(context)
            progressTintList = ColorStateList.valueOf(palette.accent)
            thumbTintList = ColorStateList.valueOf(palette.textPrimary)
            backgroundTintList = ColorStateList.valueOf(palette.sliderTrack)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                label.text = format(min + progress * step)
            }

            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
        card.addView(seek, matchParent().apply {
            setMargins(dp(context, 12), dp(context, 6), dp(context, 12), dp(context, 10))
        })

        val root = root(context)
        root.addView(card, matchParent())
        root.addView(spacer(context))
        root.addView(standalone(context, context.getString(R.string.done)), matchParent())
        root.addView(spacer(context))
        root.addView(standalone(context, context.getString(R.string.cancel)), matchParent())

        return show(context, root).also { dialog ->
            val done = root.getChildAt(root.childCount - 3) as TextView
            val cancel = root.getChildAt(root.childCount - 1) as TextView
            done.setOnClickListener {
                dialog.dismiss()
                onCommit(min + seek.progress * step)
            }
            cancel.setOnClickListener { dialog.dismiss() }
        }
    }
}
