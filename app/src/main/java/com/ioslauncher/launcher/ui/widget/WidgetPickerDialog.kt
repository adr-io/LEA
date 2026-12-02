package com.ioslauncher.launcher.ui.widget

import android.app.Dialog
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.ui.view.SquircleIconDrawable

/**
 * Widget picker that mirrors the Bliss/iOS sheet: every provider shows the
 * owning app icon, the widget name and the app name, with live search.
 */
class WidgetPickerDialog(
    private val context: Context,
    providers: List<AppWidgetProviderInfo>,
    private val onPick: (AppWidgetProviderInfo) -> Unit
) : Dialog(context, R.style.Theme_IOSLauncher_Dialog) {

    private data class Item(
        val provider: AppWidgetProviderInfo,
        val title: String,
        val appLabel: String
    )

    private val allItems: List<Item> = providers.map { provider ->
        val pm = context.packageManager
        val widgetLabel = runCatching { provider.loadLabel(pm).toString() }
            .getOrElse { provider.provider.packageName }
        val appLabel = runCatching {
            pm.getApplicationLabel(pm.getApplicationInfo(provider.provider.packageName, 0)).toString()
        }.getOrElse { provider.provider.packageName }
        Item(provider, widgetLabel, appLabel)
    }

    private val adapter = PickerAdapter(allItems.toMutableList())
    private val emptyView: TextView

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_widget_picker)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window?.setDimAmount(0.6f)
        window?.setGravity(Gravity.CENTER)
        window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val list = findViewById<ListView>(R.id.widget_list)
        emptyView = findViewById(R.id.widget_empty)
        list.adapter = adapter
        list.emptyView = emptyView
        list.setOnItemClickListener { _, _, position, _ ->
            val item = adapter.getItem(position) ?: return@setOnItemClickListener
            dismiss()
            onPick(item.provider)
        }

        findViewById<TextView>(R.id.widget_cancel).setOnClickListener { dismiss() }

        val search = findViewById<EditText>(R.id.widget_search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                adapter.applyFilter(s?.toString().orEmpty())
            }
        })
    }

    override fun onStart() {
        super.onStart()
        val screenWidth = context.resources.displayMetrics.widthPixels
        window?.setLayout((screenWidth * 0.92f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private inner class PickerAdapter(
        private val shown: MutableList<Item>
    ) : BaseAdapter() {

        private val inflater = LayoutInflater.from(context)
        private val source = allItems

        override fun getCount(): Int = shown.size

        override fun getItem(position: Int): Item? = shown.getOrNull(position)

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: inflater.inflate(R.layout.item_widget_picker, parent, false)
            val item = shown[position]
            val pm = context.packageManager

            view.findViewById<TextView>(R.id.widget_title).text = item.title
            view.findViewById<TextView>(R.id.widget_subtitle).text =
                context.getString(R.string.widget_picker_app, item.appLabel)

            val iconView = view.findViewById<ImageView>(R.id.widget_icon)
            val icon = runCatching {
                pm.getApplicationIcon(item.provider.provider.packageName)
            }.getOrNull()
            iconView.setImageDrawable(icon?.let { SquircleIconDrawable(it) })
            return view
        }

        fun applyFilter(query: String) {
            val normalized = query.trim().lowercase()
            shown.clear()
            if (normalized.isEmpty()) {
                shown.addAll(source)
            } else {
                shown.addAll(source.filter {
                    it.title.lowercase().contains(normalized) ||
                        it.appLabel.lowercase().contains(normalized)
                })
            }
            notifyDataSetChanged()
        }
    }
}
