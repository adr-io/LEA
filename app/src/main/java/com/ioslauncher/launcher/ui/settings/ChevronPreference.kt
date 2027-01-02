package com.ioslauncher.launcher.ui.settings

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.ioslauncher.launcher.R

/** LEA settings row with a trailing chevron for entries that open another screen. */
class ChevronPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : Preference(context, attrs) {

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.findViewById(R.id.ios_chevron)?.visibility = View.VISIBLE
        holder.itemView.minimumHeight = (44 * holder.itemView.resources.displayMetrics.density).toInt()
    }
}
