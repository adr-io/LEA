package com.ioslauncher.launcher.ui.main

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.*
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ioslauncher.launcher.LauncherApplication
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.AppInfo
import com.ioslauncher.launcher.data.AppRepository
import com.ioslauncher.launcher.data.FolderInfo
import com.ioslauncher.launcher.data.HomeScreenLayout
import com.ioslauncher.launcher.data.HomeScreenPage
import com.ioslauncher.launcher.data.LayoutRepository
import com.ioslauncher.launcher.ui.drawer.AppDrawerActivity
import com.ioslauncher.launcher.ui.settings.SettingsActivity
import com.ioslauncher.launcher.ui.view.LiquidGlassCard
import com.ioslauncher.launcher.ui.view.LiquidGlassFolderView
import com.ioslauncher.launcher.ui.view.LiquidGlassView
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx
import com.ioslauncher.launcher.util.ExtensionsKt.hideSystemBars
import com.ioslauncher.launcher.util.HapticFeedback
import com.ioslauncher.launcher.widget.WidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherActivity : AppCompatActivity(), View.OnLongClickListener, View.OnTouchListener {

    private lateinit var appRepository: AppRepository
    private lateinit var layoutRepository: LayoutRepository
    private lateinit var widgetHost: WidgetHost

    private var recyclerView: RecyclerView? = null
    private var dockLayout: FrameLayout? = null
    private var pageIndicator: View? = null
    private var folderOverlay: FrameLayout? = null
    private var currentFolder: FolderInfo? = null
    private var isFolderOpen = false
    
    private var apps: List<AppInfo> = emptyList()
    private var dockApps: List<AppInfo> = emptyList()
    private var folders: List<FolderInfo> = emptyList()
    private var currentPage = 0
    private val pageCount = 3
    
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var isDragging = false
    private var draggedView: View? = null
    private var draggedApp: AppInfo? = null
    private var dragSourceContainer: ViewGroup? = null
    private var dragSourceIndex = -1
    private val dragThreshold = 20f
    
    private val handler = Handler(Looper.getMainLooper())
    private var autoScrollRunnable: Runnable? = null
    
    companion object {
        const val REQUEST_APP_DRAWER = 100
        const val REQUEST_SETTINGS = 101
        const val REQUEST_WIDGET_PICKER = 102
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars(window)
        setContentView(R.layout.activity_launcher)
        
        appRepository = AppRepository(this)
        layoutRepository = LayoutRepository(this)
        widgetHost = WidgetHost(this)
        
        initViews()
        loadLayout()
        setupGestures()
        observeApps()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.apps_recycler)
        dockLayout = findViewById(R.id.dock_layout)
        pageIndicator = findViewById(R.id.page_indicator)
        folderOverlay = findViewById(R.id.folder_overlay)
        
        val gridLayoutManager = GridLayoutManager(this, 4, GridLayoutManager.VERTICAL, false)
        recyclerView?.layoutManager = gridLayoutManager
        recyclerView?.adapter = AppsAdapter()
        recyclerView?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                updatePageIndicator()
            }
        })
        
        findViewById<View>(R.id.search_bar)?.setOnClickListener {
            startActivity(Intent(this, AppDrawerActivity::class.java))
            overridePendingTransition(R.anim.slide_up, R.anim.fade_out)
        }
    }

    private fun loadLayout() {
        val savedLayout = layoutRepository.loadLayout()
        if (savedLayout != null) {
            folders = savedLayout.folders
            dockApps = savedLayout.dockApps
            // Restore pages
        }
        updateDock()
    }

    private fun observeApps() {
        appRepository.apps.observe(this) { appList ->
            apps = appList.filter { it.folderId == null }
            (recyclerView?.adapter as? AppsAdapter)?.submitList(apps)
            updatePageIndicator()
        }
    }

    private fun setupGestures() {
        val detector = android.view.GestureDetector(this, object : android.view.GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent?): Boolean {
                // Double tap to lock or show app drawer
                startActivity(Intent(this@LauncherActivity, AppDrawerActivity::class.java))
                overridePendingTransition(R.anim.slide_up, R.anim.fade_out)
                return true
            }
            
            override fun onLongPress(e: MotionEvent?) {
                if (!isFolderOpen) {
                    enterEditMode()
                }
            }
        })
        
        findViewById<View>(R.id.root_layout)?.setOnTouchListener { v, event ->
            detector.onTouchEvent(event)
            false
        }
    }

    private fun enterEditMode() {
        HapticFeedback.medium(this)
        (recyclerView?.adapter as? AppsAdapter)?.setEditMode(true)
        dockLayout?.let { dock ->
            for (i in 0 until dock.childCount) {
                (dock.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.6f)
            }
        }
        // Show edit UI - delete icons, etc.
    }

    private fun exitEditMode() {
        (recyclerView?.adapter as? AppsAdapter)?.setEditMode(false)
        dockLayout?.let { dock ->
            for (i in 0 until dock.childCount) {
                (dock.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
            }
        }
        saveLayout()
    }

    private fun updateDock() {
        dockLayout?.removeAllViews()
        dockApps.forEachIndexed { index, app ->
            val card = createAppCard(app)
            FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).also { params ->
                params.setMargins(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(12))
                card.layoutParams = params
            }
            card.setOnLongClickListener { v ->
                if (!isFolderOpen) {
                    startDrag(v, app, dockLayout!!, index)
                    true
                } else false
            }
            card.setOnTouchListener(this)
            dockLayout?.addView(card)
        }
    }

    private fun createAppCard(app: AppInfo): LiquidGlassCard {
        val card = LiquidGlassCard(this)
        val glassView = card.getGlassView()
        glassView.setCornerRadius(dpToPx(20).toFloat())
        
        val layout = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        
        val iconView = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(dpToPx(48), dpToPx(48)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dpToPx(16)
            }
            setImageDrawable(app.icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        
        val labelView = TextView(this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dpToPx(70)
            }
            text = app.label
            textSize = 11f
            textColor = 0xFFFFFFFF.toInt()
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dpToPx(8), 0, dpToPx(8), 0)
            setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
        }
        
        layout.addView(iconView)
        layout.addView(labelView)
        card.addView(layout)
        
        card.setOnClickListener { launchApp(app) }
        card.tag = app
        
        return card
    }

    private fun launchApp(app: AppInfo) {
        HapticFeedback.light(this)
        app.intent?.let { intent ->
            try {
                startActivity(intent)
            } catch (e: Exception) {
                Log.e("Launcher", "Failed to launch app", e)
            }
        }
    }

    inner class AppsAdapter : RecyclerView.Adapter<AppsAdapter.AppViewHolder>() {
        private var items: List<AppInfo> = emptyList()
        private var editMode = false
        
        inner class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: LiquidGlassCard = view as LiquidGlassCard
            val glassView: LiquidGlassView = card.getGlassView()
        }
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
            val card = createAppCard(AppInfo("", ""))
            return AppViewHolder(card)
        }
        
        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
            if (position < items.size) {
                val app = items[position]
                val glassView = holder.glassView
                
                // Update icon and label
                (holder.card.getChildAt(0) as? ViewGroup)?.let { layout ->
                    (layout.getChildAt(0) as? ImageView)?.setImageDrawable(app.icon)
                    (layout.getChildAt(1) as? TextView)?.text = app.label
                }
                
                holder.card.tag = app
                holder.card.setOnClickListener { launchApp(app) }
                
                if (editMode) {
                    glassView.setBorderAlpha(0.6f)
                    // Add delete/remove indicator
                } else {
                    glassView.setBorderAlpha(0.3f)
                }
                
                holder.card.setOnLongClickListener { v ->
                    if (!editMode && !isFolderOpen) {
                        startDrag(v, app, recyclerView!!, position)
                        true
                    } else false
                }
                holder.card.setOnTouchListener(this@LauncherActivity)
            }
        }
        
        override fun getItemCount(): Int = items.size
        
        fun submitList(newItems: List<AppInfo>) {
            items = newItems
            notifyDataSetChanged()
        }
        
        fun setEditMode(enabled: Boolean) {
            editMode = enabled
            notifyDataSetChanged()
        }
    }

    private fun startDrag(view: View, app: AppInfo, sourceContainer: ViewGroup, sourceIndex: Int) {
        HapticFeedback.medium(this)
        
        draggedView = view
        draggedApp = app
        dragSourceContainer = sourceContainer
        dragSourceIndex = sourceIndex
        
        view.alpha = 0.5f
        view.elevation = 50f
        
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams
        dragStartX = view.x + (params?.leftMargin ?: 0)
        dragStartY = view.y + (params?.topMargin ?: 0)
        
        isDragging = true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View?, event: MotionEvent?): Boolean {
        if (!isDragging || draggedView == null || event == null) return false
        
        when (event.action) {
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - dragStartX
                val dy = event.rawY - dragStartY
                
                if (!isDragging && (Math.hypot(dx, dy) > dragThreshold)) {
                    isDragging = true
                    draggedView?.alpha = 0.5f
                }
                
                if (isDragging) {
                    draggedView?.x = event.rawX - draggedView!!.width / 2
                    draggedView?.y = event.rawY - draggedView!!.height / 2
                    checkDropTarget(event.rawX, event.rawY)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                endDrag(event.rawX, event.rawY)
            }
        }
        return true
    }

    private fun checkDropTarget(x: Float, y: Float) {
        // Check if over dock
        dockLayout?.let { dock ->
            val dockRect = Rect()
            dock.getGlobalVisibleRect(dockRect)
            if (dockRect.contains(x.toInt(), y.toInt())) {
                dockLayout?.children?.forEach { child ->
                    (child as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.8f)
                }
            } else {
                dockLayout?.children?.forEach { child ->
                    (child as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
                }
            }
        }
        
        // Check if over another app (for folder creation)
        recyclerView?.let { rv ->
            val childCount = rv.childCount
            for (i in 0 until childCount) {
                val child = rv.getChildAt(i)
                val rect = Rect()
                child.getGlobalVisibleRect(rect)
                if (rect.contains(x.toInt(), y.toInt()) && child != draggedView) {
                    (child as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.8f)
                } else {
                    (child as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
                }
            }
        }
    }

    private fun endDrag(x: Float, y: Float) {
        isDragging = false
        draggedView?.alpha = 1f
        draggedView?.elevation = 0f
        
        // Reset all borders
        dockLayout?.children?.forEach { child ->
            (child as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
        }
        recyclerView?.let { rv ->
            for (i in 0 until rv.childCount) {
                (rv.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
            }
        }
        
        // Check drop targets
        var dropped = false
        
        // Drop on dock
        dockLayout?.let { dock ->
            val dockRect = Rect()
            dock.getGlobalVisibleRect(dockRect)
            if (dockRect.contains(x.toInt(), y.toInt()) && dockApps.size < 5) {
                moveToDock(draggedApp!!, dragSourceContainer!!, dragSourceIndex)
                dropped = true
            }
        }
        
        // Drop on another app (create folder)
        if (!dropped) {
            recyclerView?.let { rv ->
                for (i in 0 until rv.childCount) {
                    val child = rv.getChildAt(i)
                    val rect = Rect()
                    child.getGlobalVisibleRect(rect)
                    if (rect.contains(x.toInt(), y.toInt()) && child != draggedView) {
                        val targetApp = child.tag as? AppInfo
                        targetApp?.let { createFolder(draggedApp!!, it) }
                        dropped = true
                        break
                    }
                }
            }
        }
        
        // Drop on folder
        if (!dropped && isFolderOpen) {
            folderOverlay?.let { overlay ->
                val rect = Rect()
                overlay.getGlobalVisibleRect(rect)
                if (rect.contains(x.toInt(), y.toInt())) {
                    addToFolder(draggedApp!!)
                    dropped = true
                }
            }
        }
        
        if (!dropped) {
            // Return to original position with animation
            animateViewBack(draggedView!!)
        }
        
        draggedView = null
        draggedApp = null
        dragSourceContainer = null
        dragSourceIndex = -1
        saveLayout()
    }

    private fun animateViewBack(view: View) {
        ObjectAnimator.ofFloat(view, "x", view.x, 0f).apply {
            duration = 300
            interpolator = OvershootInterpolator(1.2f)
            start()
        }
        ObjectAnimator.ofFloat(view, "y", view.y, 0f).apply {
            duration = 300
            interpolator = OvershootInterpolator(1.2f)
            start()
        }
    }

    private fun moveToDock(app: AppInfo, fromContainer: ViewGroup, fromIndex: Int) {
        if (fromContainer == recyclerView) {
            val adapter = recyclerView?.adapter as? AppsAdapter
            adapter?.let { 
                val list = it.items.toMutableList()
                list.removeAt(fromIndex)
                it.submitList(list)
            }
        } else if (fromContainer == dockLayout) {
            dockApps.removeAt(fromIndex)
        }
        
        dockApps.add(app)
        updateDock()
    }

    private fun createFolder(app1: AppInfo, app2: AppInfo) {
        val folder = FolderInfo(
            id = java.util.UUID.randomUUID().toString(),
            name = "Folder",
            apps = mutableListOf(app1, app2)
        )
        folders.add(folder)
        
        // Remove from grid
        val adapter = recyclerView?.adapter as? AppsAdapter
        adapter?.let {
            val list = it.items.toMutableList()
            list.remove(app1)
            list.remove(app2)
            it.submitList(list)
        }
        
        // Add folder to grid
        showFolder(folder)
    }

    private fun showFolder(folder: FolderInfo) {
        isFolderOpen = true
        currentFolder = folder
        
        val folderView = LiquidGlassFolderView(this).apply {
            setApps(folder.apps.map { it.icon!! })
            setFolderName(folder.name)
            setExpanded(true)
        }
        
        val params = FrameLayout.LayoutParams(
            dpToPx(320), dpToPx(400)
        ).apply {
            gravity = Gravity.CENTER
        }
        
        folderOverlay?.removeAllViews()
        folderOverlay?.addView(folderView, params)
        folderOverlay?.visibility = View.VISIBLE
        folderOverlay?.alpha = 0f
        folderOverlay?.animate().alpha(1f).setDuration(200).setInterpolator(DecelerateInterpolator()).start()
        
        folderView.setOnClickListener { app ->
            launchApp(app)
            closeFolder()
        }
    }

    private fun closeFolder() {
        isFolderOpen = false
        currentFolder = null
        folderOverlay?.animate().alpha(0f).setDuration(150).withEndAction {
            folderOverlay?.visibility = View.GONE
            folderOverlay?.removeAllViews()
        }.start()
    }

    private fun addToFolder(app: AppInfo) {
        currentFolder?.apps?.add(app)
        currentFolder?.let { folder ->
            val folderView = folderOverlay?.getChildAt(0) as? LiquidGlassFolderView
            folderView?.setApps(folder.apps.map { it.icon!! })
        }
        
        // Remove from grid/dock
        val adapter = recyclerView?.adapter as? AppsAdapter
        adapter?.let {
            val list = it.items.toMutableList()
            list.remove(app)
            it.submitList(list)
        }
        dockApps.remove(app)
        updateDock()
    }

    private fun updatePageIndicator() {
        // Update page dots based on scroll position
    }

    private fun saveLayout() {
        val layout = HomeScreenLayout(
            pages = listOf(HomeScreenPage(apps = apps, pageIndex = currentPage)),
            dockApps = dockApps,
            folders = folders
        )
        layoutRepository.saveLayout(layout)
    }

    override fun onLongClick(v: View?): Boolean {
        if (!isFolderOpen && v is LiquidGlassCard) {
            val app = v.tag as? AppInfo
            app?.let { startDrag(v, it, v.parent as ViewGroup, (v.parent as ViewGroup).indexOfChild(v)) }
            return true
        }
        return false
    }

    override fun onBackPressed() {
        if (isFolderOpen) {
            closeFolder()
        } else if ((recyclerView?.adapter as? AppsAdapter)?.editMode == true) {
            exitEditMode()
        } else {
            moveTaskToBack(true)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_APP_DRAWER && resultCode == RESULT_OK) {
            data?.getStringExtra("selected_app")?.let { packageName ->
                appRepository.getAppInfo(packageName)?.let { app ->
                    if (dockApps.size < 5) {
                        dockApps.add(app)
                        updateDock()
                        saveLayout()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        widgetHost.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}