package com.ioslauncher.launcher.ui.main

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.Log
import android.view.GestureDetector
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.ioslauncher.launcher.LauncherApplication
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.AppInfo
import com.ioslauncher.launcher.data.AppRepository
import com.ioslauncher.launcher.data.FolderInfo
import com.ioslauncher.launcher.data.HomeScreenLayout
import com.ioslauncher.launcher.data.HomeScreenPage
import com.ioslauncher.launcher.data.LayoutRepository
import com.ioslauncher.launcher.ui.view.LiquidGlassCard
import com.ioslauncher.launcher.ui.view.LiquidGlassFolderView
import com.ioslauncher.launcher.ui.view.LiquidGlassView
import com.ioslauncher.launcher.ui.view.WidgetContainer
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPxF
import com.ioslauncher.launcher.util.ExtensionsKt.getScreenWidth
import com.ioslauncher.launcher.util.ExtensionsKt.hideSystemBars
import com.ioslauncher.launcher.util.HapticFeedback
import com.ioslauncher.launcher.widget.WidgetHost
import java.util.UUID

class LauncherActivity : AppCompatActivity(), View.OnLongClickListener, View.OnTouchListener {

    private lateinit var appRepository: AppRepository
    private lateinit var layoutRepository: LayoutRepository
    private lateinit var widgetHost: WidgetHost

    private var viewPager: ViewPager2? = null
    private var dockLayout: FrameLayout? = null
    private var pageIndicator: ViewGroup? = null
    private var folderOverlay: FrameLayout? = null
    private var currentFolder: FolderInfo? = null
    private var isFolderOpen = false

    private var allApps: List<AppInfo> = emptyList()
    private var dockApps: MutableList<AppInfo> = mutableListOf()
    private var folders: MutableList<FolderInfo> = mutableListOf()
    private var currentPage = 1
    private var pageCount = 1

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

    private var isEditMode = false
    private var isLayoutLocked = false

    companion object {
        const val REQUEST_SETTINGS = 101
        const val REQUEST_WIDGET_PICKER = 102
        const val ICONS_PER_PAGE = 24
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        setContentView(R.layout.activity_launcher)

        appRepository = AppRepository(this)
        layoutRepository = LayoutRepository(this)
        widgetHost = WidgetHost(this)

        initViews()
        loadLayout()
        setupGestures()
        observeApps()
        appRepository.loadApps()
    }

    private fun initViews() {
        viewPager = findViewById(R.id.view_pager)
        dockLayout = findViewById(R.id.dock_layout)
        pageIndicator = findViewById(R.id.page_indicator)
        folderOverlay = findViewById(R.id.folder_overlay)

        val pagerAdapter = LauncherPagerAdapter()
        viewPager?.adapter = pagerAdapter
        viewPager?.offscreenPageLimit = 3
        viewPager?.clipToPadding = false
        viewPager?.clipChildren = false
        viewPager?.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                currentPage = position
                updatePageIndicator()
            }
        })
        
        // Set initial page to first app page (index 1) after layout
        viewPager?.post { viewPager?.setCurrentItem(1, false) }
    }

    private fun observeApps() {
        appRepository.apps.observe(this) { appList ->
            allApps = appList.filter { it.folderId == null }
            updatePageCount()
            (viewPager?.adapter as? LauncherPagerAdapter)?.notifyDataSetChanged()
            updatePageIndicator()
        }
    }

    private fun updatePageCount() {
        val appPages = (allApps.size + ICONS_PER_PAGE - 1) / ICONS_PER_PAGE
        pageCount = maxOf(1, appPages) + 1
        pageIndicator?.let { indicator ->
            indicator.removeAllViews()
            for (i in 0 until pageCount) {
                val dot = View(this).apply {
                    layoutParams = ViewGroup.LayoutParams(dpToPx(8f), dpToPx(8f))
                    setBackgroundResource(if (i == currentPage) R.drawable.page_indicator_active else R.drawable.page_indicator_inactive)
                    setPadding(dpToPx(4f), 0, dpToPx(4f), 0)
                }
                indicator.addView(dot)
            }
        }
    }

    private fun updatePageIndicator() {
        pageIndicator?.let { indicator ->
            for (i in 0 until indicator.childCount) {
                val dot = indicator.getChildAt(i)
                dot.setBackgroundResource(if (i == currentPage) R.drawable.page_indicator_active else R.drawable.page_indicator_inactive)
            }
        }
    }

    private fun loadLayout() {
        val savedLayout = layoutRepository.loadLayout()
        if (savedLayout != null) {
            folders = savedLayout.folders.toMutableList()
            dockApps = savedLayout.dockApps.toMutableList()
        }
        updateDock()
    }

    private fun setupGestures() {
        val rootLayout = findViewById<View>(R.id.root_layout)
        rootLayout?.setOnClickListener {
            exitEditMode()
            closeFolder()
        }
    }

    private fun updateDock() {
        dockLayout?.removeAllViews()
        val screenWidth = getScreenWidth()
        val margin: Int = dpToPx(4f)
        val bottomMargin: Int = dpToPx(12f)
        val totalHorizontalMargin = margin * 2 * 5
        val itemWidth = (screenWidth - totalHorizontalMargin) / 5

        dockApps.forEachIndexed { index, app ->
            val card = createAppCard(app)
            val params = FrameLayout.LayoutParams(itemWidth, ViewGroup.LayoutParams.MATCH_PARENT)
            params.setMargins(margin, margin, margin, bottomMargin)
            card.layoutParams = params
            card.setOnLongClickListener { v ->
                if (!isFolderOpen && !isLayoutLocked) {
                    startDrag(v, app, dockLayout!!, index)
                    true
                } else false
            }
            // Don't set onTouchListener here - only set on dragged view during drag
            dockLayout?.addView(card)
        }
    }

    private fun createAppCard(app: AppInfo): LiquidGlassCard {
        val card = LiquidGlassCard(this)
        val glassView = card.getGlassView()
        glassView.setCornerRadius(dpToPxF(20f))

        val layout = FrameLayout(this).apply {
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

        val iconView = ImageView(this).apply {
            layoutParams = iconParams
            setImageDrawable(app.icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
            id = R.id.app_icon
        }

        val labelParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        labelParams.gravity = Gravity.CENTER_HORIZONTAL
        labelParams.topMargin = dpToPx(70f)

        val labelView = TextView(this).apply {
            layoutParams = labelParams
            text = app.label
            textSize = 11f
            setTextColor(0xFFFFFFFF.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            val padding: Int = dpToPx(8f)
            setPadding(padding, 0, padding, 0)
            setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
            id = R.id.app_label
        }

        val badgeParams = FrameLayout.LayoutParams(dpToPx(18f), dpToPx(18f))
        badgeParams.gravity = Gravity.TOP or Gravity.END
        badgeParams.topMargin = dpToPx(12f)
        badgeParams.rightMargin = dpToPx(12f)

        val badgeView = TextView(this).apply {
            layoutParams = badgeParams
            gravity = Gravity.CENTER
            textSize = 10f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundResource(R.drawable.notification_badge_bg)
            visibility = View.GONE
            id = R.id.notification_badge
            setTypeface(android.graphics.Typeface.create("sans-serif-bold", android.graphics.Typeface.NORMAL))
        }

        layout.addView(iconView)
        layout.addView(labelView)
        layout.addView(badgeView)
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

    inner class LauncherPagerAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemViewType(position: Int): Int {
            return if (position == 0) 0 else 1
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return when (viewType) {
                0 -> WidgetViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.page_widget, parent, false))
                else -> AppsViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.page_apps, parent, false))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (getItemViewType(position)) {
                0 -> (holder as WidgetViewHolder).bind()
                else -> (holder as AppsViewHolder).bind(position - 1)
            }
        }

        override fun getItemCount(): Int = pageCount

        inner class WidgetViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            fun bind() {
                val searchBar = itemView.findViewById<LiquidGlassCard>(R.id.search_bar)
                searchBar?.setOnClickListener { openSearch() }

                val suggestionsRecycler = itemView.findViewById<RecyclerView>(R.id.suggestions_recycler)
                suggestionsRecycler?.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(itemView.context, RecyclerView.HORIZONTAL, false)
                suggestionsRecycler?.adapter = SuggestionsAdapter()
            }
        }

        inner class AppsViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val appsGrid: RecyclerView = itemView.findViewById(R.id.apps_grid)
            private val appsAdapter = AppsPageAdapter(0)
            
            init {
                appsGrid.layoutManager = GridLayoutManager(itemView.context, 4, GridLayoutManager.VERTICAL, false)
                appsGrid.adapter = appsAdapter
            }
            
            fun bind(pageIndex: Int) {
                appsAdapter.updatePageIndex(pageIndex)
            }
        }
    }

    inner class AppsPageAdapter(var pageIndex: Int) : RecyclerView.Adapter<AppsPageAdapter.AppViewHolder>() {
        var items: List<AppInfo> = emptyList()
            private set

        inner class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: LiquidGlassCard = view as LiquidGlassCard
        }

        init {
            updateItems()
        }

        fun updatePageIndex(newPageIndex: Int) {
            pageIndex = newPageIndex
            updateItems()
            notifyDataSetChanged()
        }

        private fun updateItems() {
            val start = pageIndex * ICONS_PER_PAGE
            val end = kotlin.math.min(start + ICONS_PER_PAGE, allApps.size)
            items = if (start < allApps.size) allApps.subList(start, end) else emptyList()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
            val card = createAppCard(AppInfo("", ""))
            return AppViewHolder(card)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
            if (position < items.size) {
                val app = items[position]
                val card = holder.card

                // Child 0 = LiquidGlassView (glass background), Child 1 = layout with icon/label/badge
                (card.getChildAt(1) as? ViewGroup)?.let { layout ->
                    (layout.getChildAt(0) as? ImageView)?.setImageDrawable(app.icon)
                    (layout.getChildAt(1) as? TextView)?.text = app.label

                    val badge = layout.findViewById<TextView>(R.id.notification_badge)
                    val count = getNotificationCount(app.packageName)
                    if (count > 0) {
                        badge.text = if (count > 99) "99+" else count.toString()
                        badge.visibility = View.VISIBLE
                    } else {
                        badge.visibility = View.GONE
                    }
                }

                card.tag = app
                card.setOnClickListener { launchApp(app) }

                if (isEditMode && !isLayoutLocked) {
                    startWiggleAnimation(card)
                } else {
                    stopWiggleAnimation(card)
                }

                card.setOnLongClickListener { v ->
                    if (!isFolderOpen && !isLayoutLocked) {
                        enterEditMode()
                        startDrag(v, app, viewPager as ViewGroup, position)
                        true
                    } else false
                }
            }
        }

        override fun getItemCount(): Int = items.size

        fun notifyAppsChanged() {
            updateItems()
            notifyDataSetChanged()
        }

        fun removeApps(app1: AppInfo, app2: AppInfo) {
            updateItems()
            // The adapter items will be refreshed by notifyAppsChanged()
        }
    }

    inner class SuggestionsAdapter : RecyclerView.Adapter<SuggestionsAdapter.SuggestionViewHolder>() {
        private var items: List<AppInfo> = emptyList()

        inner class SuggestionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: LiquidGlassCard = view as LiquidGlassCard
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SuggestionViewHolder {
            val card = LiquidGlassCard(parent.context)
            val glassView = card.getGlassView()
            glassView.setCornerRadius(dpToPxF(20f))

            val layout = FrameLayout(parent.context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val iconSize: Int = dpToPx(48f)
            val iconParams = FrameLayout.LayoutParams(iconSize, iconSize)
            iconParams.gravity = Gravity.CENTER_HORIZONTAL
            iconParams.topMargin = dpToPx(16f)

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
                ellipsize = TextUtils.TruncateAt.END
                val padding: Int = dpToPx(8f)
                setPadding(padding, 0, padding, 0)
                setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
            }

            layout.addView(iconView)
            layout.addView(labelView)
            card.addView(layout)

            return SuggestionViewHolder(card)
        }

        override fun onBindViewHolder(holder: SuggestionViewHolder, position: Int) {
            if (position < items.size) {
                val app = items[position]
                (holder.card.getChildAt(0) as? ViewGroup)?.let { layout ->
                    (layout.getChildAt(0) as? ImageView)?.setImageDrawable(app.icon)
                    (layout.getChildAt(1) as? TextView)?.text = app.label
                }
                holder.card.tag = app
                holder.card.setOnClickListener { launchApp(app) }
            }
        }

        override fun getItemCount(): Int = items.size

        fun submitList(newItems: List<AppInfo>) {
            items = newItems
            notifyDataSetChanged()
        }
    }

    private fun getNotificationCount(packageName: String): Int {
        return 0
    }

    private fun enterEditMode() {
        if (isLayoutLocked) return
        HapticFeedback.medium(this)
        isEditMode = true
        (viewPager?.adapter as? LauncherPagerAdapter)?.notifyDataSetChanged()
        dockLayout?.let { dock ->
            for (i in 0 until dock.childCount) {
                (dock.getChildAt(i) as? LiquidGlassCard)?.let { card ->
                    startWiggleAnimation(card)
                    addUninstallBadge(card)
                }
            }
        }
    }

    private fun exitEditMode() {
        if (!isEditMode) return
        isEditMode = false
        (viewPager?.adapter as? LauncherPagerAdapter)?.notifyDataSetChanged()
        dockLayout?.let { dock ->
            for (i in 0 until dock.childCount) {
                (dock.getChildAt(i) as? LiquidGlassCard)?.let { card ->
                    stopWiggleAnimation(card)
                    removeUninstallBadge(card)
                }
            }
        }
        saveLayout()
    }

    private fun startWiggleAnimation(view: View) {
        val rotation = ObjectAnimator.ofFloat(view, "rotation", -2f, 2f, -2f)
        rotation.duration = 1000
        rotation.repeatCount = ObjectAnimator.INFINITE
        rotation.interpolator = DecelerateInterpolator()
        rotation.start()
        view.tag = rotation
    }

    private fun stopWiggleAnimation(view: View) {
        (view.tag as? ObjectAnimator)?.cancel()
        view.rotation = 0f
        view.tag = null
    }

    private fun addUninstallBadge(card: LiquidGlassCard) {
        val app = card.tag as? AppInfo
        if (app == null || isSystemApp(app.packageName)) return

        val badge = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(dpToPx(24f), dpToPx(24f)).apply {
                gravity = Gravity.TOP or Gravity.START
                topMargin = dpToPx(-8f)
                leftMargin = dpToPx(-8f)
            }
            setBackgroundResource(R.drawable.uninstall_badge_bg)
            id = R.id.uninstall_badge
            setOnClickListener { uninstallApp(app) }
        }
        (card.parent as? ViewGroup)?.addView(badge)
    }

    private fun removeUninstallBadge(card: LiquidGlassCard) {
        (card.parent as? ViewGroup)?.let { parent ->
            val badge = parent.findViewById<View>(R.id.uninstall_badge)
            badge?.let { parent.removeView(it) }
        }
    }

    private fun isSystemApp(packageName: String): Boolean {
        try {
            val pm = packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            return (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (e: Exception) {
            return false
        }
    }

    private fun uninstallApp(app: AppInfo) {
        val intent = Intent(Intent.ACTION_DELETE)
        intent.data = android.net.Uri.fromParts("package", app.packageName, null)
        startActivity(intent)
    }

    private fun openSearch() {
        HapticFeedback.light(this)
        val intent = Intent(Intent.ACTION_WEB_SEARCH)
        intent.putExtra(SearchManager.QUERY, "")
        try {
            startActivity(intent)
        } catch (e: Exception) {
            val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://murena.qwant.com"))
            startActivity(browserIntent)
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
        view.setOnTouchListener(this@LauncherActivity)
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams
        dragStartX = view.x + (params?.leftMargin ?: 0)
        dragStartY = view.y + (params?.topMargin ?: 0)
        isDragging = true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View?, event: MotionEvent?): Boolean {
        Log.d("LauncherActivity", "onTouch: action=${event?.action}, isDragging=$isDragging")
        if (!isDragging || draggedView == null || event == null) return false
        when (event.action) {
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - dragStartX
                val dy = event.rawY - dragStartY
                if (!isDragging && (Math.hypot(dx.toDouble(), dy.toDouble()).toFloat() > dragThreshold)) {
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
        dockLayout?.let { dock ->
            val dockRect = Rect()
            dock.getGlobalVisibleRect(dockRect)
            if (dockRect.contains(x.toInt(), y.toInt())) {
                for (i in 0 until dock.childCount) {
                    (dock.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.8f)
                }
            } else {
                for (i in 0 until dock.childCount) {
                    (dock.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
                }
            }
        }

        getCurrentAppsGrid()?.let { rv ->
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

        dockLayout?.let { dock ->
            for (i in 0 until dock.childCount) {
                (dock.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
            }
        }
        getCurrentAppsGrid()?.let { rv ->
            for (i in 0 until rv.childCount) {
                (rv.getChildAt(i) as? LiquidGlassCard)?.getGlassView()?.setBorderAlpha(0.3f)
            }
        }

        var dropped = false

        dockLayout?.let { dock ->
            val dockRect = Rect()
            dock.getGlobalVisibleRect(dockRect)
            if (dockRect.contains(x.toInt(), y.toInt()) && dockApps.size < 5) {
                moveToDock(draggedApp!!, dragSourceContainer!!, dragSourceIndex)
                dropped = true
            }
        }

        if (!dropped) {
            getCurrentAppsGrid()?.let { rv ->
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
            animateViewBack(draggedView!!)
        }

        draggedView?.setOnTouchListener(null)
        draggedView = null
        draggedApp = null
        dragSourceContainer = null
        dragSourceIndex = -1
        saveLayout()
    }

    private fun getCurrentAppsGrid(): androidx.recyclerview.widget.RecyclerView? {
        val pageIndex = viewPager?.currentItem
        if (pageIndex == null || pageIndex == 0) return null // Widget page
        // Get the current page's view from ViewPager2
        return viewPager?.getChildAt(0)?.let { recyclerView ->
            // ViewPager2 uses a RecyclerView internally
            if (recyclerView is androidx.recyclerview.widget.RecyclerView) {
                val child = recyclerView.getChildAt(pageIndex - 1)
                child?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.apps_grid)
            } else null
        }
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
        if (fromContainer is androidx.recyclerview.widget.RecyclerView) {
            val adapter = fromContainer.adapter as? AppsPageAdapter
            adapter?.let {
                val list = it.items.toMutableList()
                list.removeAt(fromIndex)
                it.notifyAppsChanged()
            }
        } else if (fromContainer == dockLayout) {
            dockApps.removeAt(fromIndex)
        }

        dockApps.add(app)
        updateDock()
    }

    private fun createFolder(app1: AppInfo, app2: AppInfo) {
        val folder = FolderInfo(
            id = UUID.randomUUID().toString(),
            name = "Folder",
            apps = mutableListOf(app1, app2)
        )
        folders.add(folder)

        // Remove from current page's adapter - just notify all pages to refresh
        viewPager?.adapter?.notifyDataSetChanged()

        showFolder(folder)
    }

    private fun showFolder(folder: FolderInfo) {
        isFolderOpen = true
        currentFolder = folder

        val folderView = LiquidGlassFolderView(this).apply {
            setApps(folder.apps.mapNotNull { it.icon })
            setFolderName(folder.name)
            setExpanded(true)
        }

        val folderWidth: Int = dpToPx(320f)
        val folderHeight: Int = dpToPx(400f)
        val params = FrameLayout.LayoutParams(folderWidth, folderHeight)
        params.gravity = Gravity.CENTER

        folderOverlay?.removeAllViews()
        folderOverlay?.addView(folderView, params)
        folderOverlay?.visibility = View.VISIBLE
        folderOverlay?.alpha = 0f
        folderOverlay?.animate()?.alpha(1f)?.setDuration(200)?.setInterpolator(DecelerateInterpolator())?.start()

        folderView.setOnClickListener { closeFolder() }
    }

    private fun closeFolder() {
        isFolderOpen = false
        currentFolder = null
        folderOverlay?.animate()?.alpha(0f)?.setDuration(150)?.withEndAction {
            folderOverlay?.visibility = View.GONE
            folderOverlay?.removeAllViews()
        }?.start()
    }

    private fun addToFolder(app: AppInfo) {
        currentFolder?.apps?.add(app)
        currentFolder?.let { folder ->
            val folderView = folderOverlay?.getChildAt(0) as? LiquidGlassFolderView
            folderView?.setApps(folder.apps.mapNotNull { it.icon })
        }

        val pagerAdapter = viewPager?.adapter as? LauncherPagerAdapter
        pagerAdapter?.notifyDataSetChanged()
        dockApps.remove(app)
        updateDock()
    }

    private fun saveLayout() {
        val layout = HomeScreenLayout(
            pages = listOf(HomeScreenPage(apps = allApps, pageIndex = currentPage)),
            dockApps = dockApps,
            folders = folders
        )
        layoutRepository.saveLayout(layout)
    }

    override fun onLongClick(v: View?): Boolean {
        if (!isFolderOpen && !isLayoutLocked && v is LiquidGlassCard) {
            val app = v.tag as? AppInfo
            app?.let { startDrag(v, it, v.parent as ViewGroup, (v.parent as ViewGroup).indexOfChild(v)) }
            return true
        }
        return false
    }

    override fun onBackPressed() {
        if (isFolderOpen) {
            closeFolder()
        } else if (isEditMode) {
            exitEditMode()
        } else {
            moveTaskToBack(true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        widgetHost.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}