package com.ioslauncher.launcher.ui.drawer

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Intent
import android.content.pm.ResolveInfo
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.ioslauncher.launcher.LauncherApplication
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.AppInfo
import com.ioslauncher.launcher.data.AppRepository
import com.ioslauncher.launcher.ui.view.LiquidGlassCard
import com.ioslauncher.launcher.ui.view.LiquidGlassView
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx
import com.ioslauncher.launcher.util.ExtensionsKt.hideSystemBars
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppDrawerActivity : AppCompatActivity() {

    private lateinit var appRepository: AppRepository
    private var recyclerView: RecyclerView? = null
    private var searchEditText: EditText? = null
    private var allApps: List<AppInfo> = emptyList()
    private var filteredApps: List<AppInfo> = emptyList()
    private var isSearching = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars(window)
        setContentView(R.layout.activity_app_drawer)
        
        appRepository = AppRepository(this)
        
        initViews()
        loadApps()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.apps_list)
        searchEditText = findViewById(R.id.search_edit_text)
        
        val gridLayoutManager = GridLayoutManager(this, 4, GridLayoutManager.VERTICAL, false)
        recyclerView?.layoutManager = gridLayoutManager
        recyclerView?.adapter = AppDrawerAdapter()
        
        searchEditText?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        
        findViewById<ImageView>(R.id.close_button)?.setOnClickListener { finish() }
    }

    private fun loadApps() {
        appRepository.allApps.observe(this) { apps ->
            allApps = apps
            filteredApps = apps
            (recyclerView?.adapter as? AppDrawerAdapter)?.submitList(filteredApps)
        }
    }

    private fun filterApps(query: String) {
        isSearching = query.isNotBlank()
        if (query.isBlank()) {
            filteredApps = allApps
        } else {
            filteredApps = allApps.filter { it.label.lowercase().contains(query.lowercase()) }
        }
        (recyclerView?.adapter as? AppDrawerAdapter)?.submitList(filteredApps)
    }

    inner class AppDrawerAdapter : RecyclerView.Adapter<AppDrawerAdapter.AppViewHolder>() {
        private var items: List<AppInfo> = emptyList()
        
        inner class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: LiquidGlassCard = view as LiquidGlassCard
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
            val card = LiquidGlassCard(parent.context)
            val glassView = card.getGlassView()
            glassView.setCornerRadius(dpToPx(20).toFloat())
            
            val layout = android.widget.FrameLayout(parent.context).apply {
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            
            val iconView = ImageView(parent.context).apply {
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    dpToPx(48), dpToPx(48)
                ).apply {
                    gravity = android.view.Gravity.CENTER_HORIZONTAL
                    topMargin = dpToPx(16)
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            
            val labelView = TextView(parent.context).apply {
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = android.view.Gravity.CENTER_HORIZONTAL
                    topMargin = dpToPx(70)
                }
                textSize = 11f
                textColor = 0xFFFFFFFF.toInt()
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dpToPx(8), 0, dpToPx(8), 0)
                setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
            }
            
            layout.addView(iconView)
            layout.addView(labelView)
            card.addView(layout)
            
            return AppViewHolder(card)
        }
        
        override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
            if (position < items.size) {
                val app = items[position]
                val glassView = holder.glassView
                
                (holder.card.getChildAt(0) as? android.view.ViewGroup)?.let { layout ->
                    (layout.getChildAt(0) as? ImageView)?.setImageDrawable(app.icon)
                    (layout.getChildAt(1) as? TextView)?.text = app.label
                }
                
                holder.card.tag = app
                holder.card.setOnClickListener {
                    launchApp(app)
                }
                holder.card.setOnLongClickListener {
                    showAppOptions(app)
                    true
                }
            }
        }
        
        override fun getItemCount(): Int = items.size
        
        fun submitList(newItems: List<AppInfo>) {
            items = newItems
            notifyDataSetChanged()
        }
    }

    private fun launchApp(app: AppInfo) {
        app.intent?.let { intent ->
            try {
                startActivity(intent)
                finish()
                overridePendingTransition(0, R.anim.fade_out)
            } catch (e: Exception) {
                Log.e("AppDrawer", "Failed to launch app", e)
            }
        }
    }

    private fun showAppOptions(app: AppInfo) {
        // Show context menu for add to home, uninstall, app info, etc.
        val popup = android.widget.PopupMenu(this, findViewById(android.R.id.content))
        popup.menuInflater.inflate(R.menu.app_context_menu, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_add_to_home -> {
                    addToHomeScreen(app)
                    true
                }
                R.id.action_app_info -> {
                    showAppInfo(app)
                    true
                }
                R.id.action_uninstall -> {
                    uninstallApp(app)
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun addToHomeScreen(app: AppInfo) {
        val result = Intent()
        result.putExtra("selected_app", app.packageName)
        setResult(RESULT_OK, result)
        finish()
    }

    private fun showAppInfo(app: AppInfo) {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = android.net.Uri.fromParts("package", app.packageName, null)
        startActivity(intent)
    }

    private fun uninstallApp(app: AppInfo) {
        val intent = Intent(Intent.ACTION_DELETE)
        intent.data = android.net.Uri.fromParts("package", app.packageName, null)
        startActivity(intent)
    }

    override fun onBackPressed() {
        if (isSearching) {
            searchEditText?.setText("")
        } else {
            super.onBackPressed()
        }
    }
}