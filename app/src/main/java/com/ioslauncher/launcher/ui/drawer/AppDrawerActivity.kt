package com.ioslauncher.launcher.ui.drawer

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Gravity
import android.view.MotionEvent
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.AppInfo
import com.ioslauncher.launcher.data.AppRepository
import com.ioslauncher.launcher.ui.view.LiquidGlassCard
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPxF
import com.ioslauncher.launcher.util.ExtensionsKt.hideSystemBars

class AppDrawerActivity : AppCompatActivity() {

    private lateinit var appRepository: AppRepository
    private var recyclerView: RecyclerView? = null
    private var allApps: List<AppInfo> = emptyList()
    private var filteredApps: List<AppInfo> = emptyList()
    private var isSearching = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_drawer)
        
        appRepository = AppRepository(this)
        
        initViews()
        loadApps()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.apps_list)
        val searchBar = findViewById<View>(R.id.search_bar)
        
        val gridLayoutManager = GridLayoutManager(this, 4, GridLayoutManager.VERTICAL, false)
        recyclerView?.layoutManager = gridLayoutManager
        recyclerView?.adapter = AppDrawerAdapter()
        
        searchBar?.setOnClickListener {
            showSearchOverlay()
        }
    }

    private fun showSearchOverlay() {
        val searchDialog = android.app.AlertDialog.Builder(this)
        val searchView = EditText(this).apply {
            hint = getString(R.string.search_hint)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0x80FFFFFF.toInt())
        }
        searchDialog.setView(searchView)
        searchDialog.setTitle(R.string.search_hint)
        val dialog = searchDialog.create()
        dialog.setOnShowListener {
            searchView.requestFocus()
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(searchView, 0)
        }
        
        searchView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        
        dialog.show()
    }

    private fun loadApps() {
        appRepository.loadApps()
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
            glassView.setCornerRadius(dpToPxF(20f))
            card.isClickable = true
            card.isFocusable = true
            
            val layout = FrameLayout(parent.context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            
            val iconSize: Int = dpToPx(48f)
            val iconMargin: Int = dpToPx(16f)
            val iconParams = FrameLayout.LayoutParams(iconSize, iconSize)
            iconParams.gravity = Gravity.CENTER_HORIZONTAL
            iconParams.topMargin = iconMargin
            
            val iconView = ImageView(parent.context).apply {
                layoutParams = iconParams
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            
            val labelParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            labelParams.gravity = Gravity.CENTER_HORIZONTAL
            labelParams.topMargin = dpToPx(70f)
            
            val labelView = TextView(parent.context).apply {
                layoutParams = labelParams
                textSize = 11f
                setTextColor(0xFFFFFFFF.toInt())
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                val padding: Int = dpToPx(8f)
                setPadding(padding, 0, padding, 0)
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
                
                // Children: 0 = glassView, 1 = layout with icon/label
                (holder.card.getChildAt(1) as? ViewGroup)?.let { layout ->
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
        super.onBackPressed()
    }
}