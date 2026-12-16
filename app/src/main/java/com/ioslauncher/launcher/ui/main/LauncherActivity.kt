package com.ioslauncher.launcher.ui.main

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.app.SearchManager
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.widget.TextViewCompat
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.AppInfo
import com.ioslauncher.launcher.data.AppRepository
import com.ioslauncher.launcher.data.CustomIconRepository
import com.ioslauncher.launcher.ui.view.GlassSheenView
import com.ioslauncher.launcher.ui.view.SquircleIconDrawable
import com.ioslauncher.launcher.data.FolderInfo
import com.ioslauncher.launcher.data.LayoutRepository
import com.ioslauncher.launcher.data.ArrangedHome
import com.ioslauncher.launcher.data.LayoutMerge
import com.ioslauncher.launcher.data.SavedFolder
import com.ioslauncher.launcher.data.SavedLayout
import com.ioslauncher.launcher.service.NotificationBadgeStore
import com.ioslauncher.launcher.ui.settings.SettingsActivity

import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPxF
import com.ioslauncher.launcher.util.GlassUi
import com.ioslauncher.launcher.util.ImageUtils
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
import com.ioslauncher.launcher.util.ResponsiveLayout
import com.ioslauncher.launcher.util.HapticFeedback
import com.ioslauncher.launcher.widget.WidgetHost
import com.ioslauncher.launcher.widget.WidgetLayoutRepository
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.ceil

/**
 * Bliss-Launcher-inspired home screen:
 * plain app icons on the wallpaper, paginated app pages, a frosted dock,
 * a widget page on the left, groups and an iOS-style edit mode.
 */
class LauncherActivity : AppCompatActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var layoutRepository: LayoutRepository
    private lateinit var widgetHost: WidgetHost
    private lateinit var widgetLayoutRepository: WidgetLayoutRepository
    private lateinit var customIconRepository: CustomIconRepository
    private lateinit var prefs: SharedPreferences

    private var viewPager: ViewPager2? = null
    private var pagerAdapter: LauncherPagerAdapter? = null
    private var dockLayout: LinearLayout? = null
    private var pageIndicator: LinearLayout? = null
    private var folderOverlay: FrameLayout? = null
    private var editModeBar: LinearLayout? = null

    private val allApps = mutableListOf<AppInfo>()
    private val dockApps = mutableListOf<AppInfo>()
    private val folders = mutableListOf<FolderInfo>()
    private val folderItemCache = mutableMapOf<String, AppInfo>()

    private var currentPage = 1
    private var pageCount = 1
    private var gridColumns = 4
    private var gridRows = 6
    private var appliedTheme = LauncherThemeId.IOS
    private var iconScale = 1f
    private var animationScale = 1f
    private var animationsEnabled = true
    private var wallpaperSource: Bitmap? = null
    private var wallpaperBlurred: Bitmap? = null
    private var wallpaperBlurRadius = -1
    private var loadedWallpaperUri: String? = null
    private var loadedSystemWallpaperId: Int = -1
    private var isLayoutLocked = false
    private var showSearchBar = true
    private var showGlance = false
    private var showNotificationBadges = true
    private var showNotificationCount = true
    private var appliedIconPack: String? = null
    private var appliedIconStyle: String? = null
    private var appliedTint: Int = SquircleIconDrawable.DEFAULT_TINT

    private var isEditMode = false
    private var savedLayoutApplied = false
    private var initialPageApplied = false
    private var lastAppsHash = 0

    // Drag & drop
    private var draggedView: View? = null
    private var draggedApp: AppInfo? = null
    private var dragReferenceX = Float.NaN
    /** Sequence guard so a closing sheet animation can't kill the next sheet. */
    private var sheetSeq = 0
    private var dragReferenceY = Float.NaN
    private var isDragging = false
    private var highlightedView: View? = null

    // Widgets
    private val widgetViews = mutableMapOf<Int, android.appwidget.AppWidgetHostView>()
    private var pendingWidgetId: Int = -1
    /** Placement chosen when the picker was opened: app page vs widget page. */
    private var pendingWidgetOnAppPage = false
    private var pendingConfigureWidgetId: Int = -1

    private var dockContainer: View? = null
    private var searchPill: View? = null
    private var systemBarTop = 0
    private var systemBarBottom = 0

    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
            // Some providers do not offer persistable grants; the URI stays readable for this session.
        }
        prefs.edit().putString(PREF_WALLPAPER, uri.toString()).apply()
        applyWallpaperUri(uri)
    }

    // Groups / folder overlay
    private var isFolderOpen = false
    private var currentFolder: FolderInfo? = null
    private var folderCard: View? = null

    private lateinit var packageReceiver: BroadcastReceiver

    private val iconsPerPage: Int
        get() = gridColumns * gridRows

    private companion object {
        const val REQUEST_PICK_WIDGET = 201
        const val REQUEST_BIND_WIDGET = 202
        const val REQUEST_CONFIGURE_WIDGET = 203
        const val FOLDER_PREFIX = "__folder__:"
        const val WIDGET_PREFIX = "__widget__:"
        const val PREF_WALLPAPER = "wallpaper_uri"
        const val PREFS_RECENTS = "recent_packages"
        const val TAG = "LauncherActivity"
        const val SHEEN_TAG = "glass_sheen"
        const val TYPE_WIDGET = 0
        const val TYPE_APPS = 1
        const val VIEW_TYPE_APP_ITEM = 2
        const val VIEW_TYPE_WIDGET_ITEM = 3
        const val VIEW_TYPE_GLANCE = 4
        const val GLANCE_PREFIX = "__glance__"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        // Material U theme: overlay the M3-accent home theme before inflating.
        // The iOS theme remains the untouched default.
        if (LauncherTheme.current(this) == LauncherThemeId.MATERIAL) {
            setTheme(R.style.Theme_IOSLauncher_Home_Material)
        }
        // Phones stay portrait-locked (the old manifest behaviour); tablets
        // may rotate freely and re-flow their grid on configuration change.
        if (!ResponsiveLayout.isTablet(this)) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        setContentView(R.layout.activity_launcher)

        prefs = getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        appRepository = AppRepository(this)
        layoutRepository = LayoutRepository(this)
        widgetHost = WidgetHost(this)
        widgetLayoutRepository = WidgetLayoutRepository(this)
        customIconRepository = CustomIconRepository(this)

        loadPreferences()
        loadSystemWallpaper()
        initViews()
        setupGestures()
        setupBackHandling()
        observeApps()
        observeNotifications()
        registerPackageReceiver()

        appRepository.loadApps()
    }

    // ---------------------------------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------------------------------

    private fun loadPreferences() {
        val preferredColumns = prefs.getString("grid_size", "4")?.toIntOrNull()?.coerceIn(3, 8) ?: 4
        gridColumns = ResponsiveLayout.effectiveColumns(this, preferredColumns)
        gridRows = ResponsiveLayout.effectiveRows(this)
        appliedTheme = LauncherThemeId.fromPref(
            prefs.getString(LauncherTheme.PREF_THEME, LauncherThemeId.IOS.prefValue)
        )
        iconScale = when (prefs.getString("icon_size", "normal")) {
            "small" -> 0.88f
            "large" -> 1.12f
            "xlarge" -> 1.25f
            else -> 1f
        }
        animationScale = when (prefs.getString("animation_speed", "normal")) {
            "slow" -> 1.35f
            "fast" -> 0.65f
            "off" -> 0f
            else -> 1f
        }
        animationsEnabled = animationScale > 0f
        isLayoutLocked = prefs.getBoolean("layout_lock", false)
        showSearchBar = prefs.getBoolean("show_search_bar", true)
        showGlance = prefs.getBoolean("show_glance", false)
        showNotificationBadges = prefs.getBoolean("notification_badges", true)
        showNotificationCount = prefs.getBoolean("notification_count", true)
        appliedIconPack = prefs.getString("icon_pack", "glass") ?: "glass"
        // Icon treatment is derived, not chosen: Legacy pack draws plain,
        // Material U theme uses flat Material U icons, Liquid Glass theme
        // the glass rim.
        appliedIconStyle = when {
            prefs.getString("icon_pack", "glass") == "legacy" ->
                SquircleIconDrawable.STYLE_PLAIN
            appliedTheme == LauncherThemeId.MATERIAL ->
                SquircleIconDrawable.STYLE_MATERIAL
            else -> SquircleIconDrawable.STYLE_GLASS
        }
        appliedTint = LauncherTheme.materialIconTint(this)
    }

    private fun animDuration(base: Long): Long =
        if (animationScale <= 0f) 0L else (base * animationScale).toLong().coerceAtLeast(1L)

    private fun loadSystemWallpaper() {
        val saved = prefs.getString(PREF_WALLPAPER, null)
        if (!saved.isNullOrEmpty()) {
            if (saved == loadedWallpaperUri && wallpaperSource != null) {
                applyWallpaperEffects()
            } else {
                applyWallpaperUri(Uri.parse(saved))
            }
            return
        }

        val systemId = try {
            WallpaperManager.getInstance(this).getWallpaperId(WallpaperManager.FLAG_SYSTEM)
        } catch (_: Exception) {
            -1
        }
        // Android 13+ no longer grants READ_EXTERNAL_STORAGE, which is the
        // permission WallpaperManager verifies for getWallpaperFile(). Do not
        // attempt the read (and spam the log with SecurityExceptions); the
        // transparent window already shows the system wallpaper.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasWallpaperAccess()) {
            loadedWallpaperUri = null
            loadedSystemWallpaperId = systemId
            if (wallpaperSource != null) {
                wallpaperSource = null
                invalidateBlurCache()
                showWallpaperBitmap(null, animate = false)
            }
            applyWallpaperEffects()
            return
        }
        if (wallpaperSource != null && loadedWallpaperUri == null &&
            systemId == loadedSystemWallpaperId
        ) {
            // The system wallpaper did not change; only the effects may have.
            applyWallpaperEffects()
            return
        }
        if (wallpaperSource == null && loadedWallpaperUri == null &&
            systemId == loadedSystemWallpaperId && !hasWallpaperAccess()
        ) {
            // The transparent window already shows the system wallpaper.
            applyWallpaperEffects()
            return
        }

        loadedWallpaperUri = null
        loadedSystemWallpaperId = systemId
        invalidateBlurCache()
        wallpaperSource = readSystemWallpaperBitmap()
        if (wallpaperSource != null) {
            showWallpaperBitmap(wallpaperSource, animate = true)
        } else {
            // No image access: let the system compositor paint the
            // wallpaper through the transparent window.
            showWallpaperBitmap(null, animate = false)
        }
        applyWallpaperEffects()

        // Ask once for the image permission so the wallpaper (and blur) can
        // be rendered by the launcher itself.
        if (!hasWallpaperAccess() && !prefs.getBoolean("wallpaper_perm_asked", false)) {
            requestWallpaperAccess()
        }
    }

    private fun hasWallpaperAccess(): Boolean {
        // WallpaperManager still checks READ_EXTERNAL_STORAGE on Android 13+;
        // READ_MEDIA_IMAGES alone is not enough for getWallpaperFile().
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        prefs.edit().putBoolean("wallpaper_perm_asked", true).apply()
        if (requestCode == 4700 &&
            grantResults.isNotEmpty() &&
            grantResults.any { it == android.content.pm.PackageManager.PERMISSION_GRANTED }
        ) {
            // Reload the wallpaper now that image access is available.
            loadedSystemWallpaperId = -1
            loadSystemWallpaper()
        }
    }

    private fun requestWallpaperAccess() {
        // Only reached before Android 13, where READ_EXTERNAL_STORAGE is the
        // permission WallpaperManager verifies.
        requestPermissions(
            arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE),
            4700
        )
    }

    @SuppressLint("MissingPermission") // Checked via hasWallpaperAccess(); all-files access is not requested.
    private fun readSystemWallpaperBitmap(): Bitmap? {
        // No media permission is needed for the system wallpaper itself, and
        // it is the only backdrop the glass surfaces can sample. Skip
        // it and their capture stays empty, which rendered the dock opaque
        // (Galaxy Pixel 7a).
        // Prefer the cropped wallpaper file: the live drawable may be a dark
        // fallback image on some devices. Decode it downsampled, and always
        // close the descriptor, including when the decode throws.
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        try {
            val pfd = WallpaperManager.getInstance(this)
                .getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
            if (pfd != null) {
                try {
                    val file = ImageUtils.decodeSampled(pfd.fileDescriptor, width, height)
                    if (file != null && !file.isRecycled) {
                        val cropped = ImageUtils.centerCrop(file, width, height)
                        if (file != cropped) file.recycle()
                        Log.i(TAG, "System wallpaper loaded from file ${cropped.width}x${cropped.height}")
                        return cropped
                    }
                } finally {
                    runCatching { pfd.close() }
                }
            } else {
                Log.i(TAG, "getWallpaperFile returned null")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read wallpaper file", e)
        }
        val drawable = try {
            WallpaperManager.getInstance(this).drawable
        } catch (e: Exception) {
            Log.w(TAG, "Could not load system wallpaper", e)
            null
        } ?: run {
            Log.i(TAG, "No system wallpaper drawable available")
            return null
        }
        // The drawable's bitmap may be hardware-backed, which draws as black
        // onto a software canvas. Copy it to memory first.
        val hardwareBitmap = (drawable as? BitmapDrawable)?.bitmap
        hardwareBitmap?.let { hardware ->
            try {
                val soft = hardware.copy(Bitmap.Config.ARGB_8888, false)
                val metrics = resources.displayMetrics
                val cropped = ImageUtils.centerCrop(soft, metrics.widthPixels.coerceAtLeast(1), metrics.heightPixels.coerceAtLeast(1))
                if (cropped !== soft) soft.recycle()
                return cropped
            } catch (e: Exception) {
                Log.w(TAG, "Could not copy wallpaper bitmap", e)
            }
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        return bitmap
    }

    /** Applies the user's dim and blur preferences to the wallpaper layer. */
    private fun applyWallpaperEffects() {
        val dim = prefs.getInt("wallpaper_dim", 0).coerceIn(0, 80)
        findViewById<View>(R.id.wallpaper_dim)?.alpha = dim / 100f

        val image = findViewById<ImageView>(R.id.wallpaper) ?: return
        val source = wallpaperSource
        if (source == null) {
            // The system wallpaper is visible through the window; it cannot be
            // blurred without read access, but the dim layer still applies.
            image.setImageDrawable(null)
            return
        }
        val blurDp = prefs.getInt("wallpaper_blur", 0).coerceIn(0, 30)
        if (blurDp <= 0) {
            image.setImageBitmap(source)
            return
        }

        // 1 dp is roughly one "step" of the blur; combining it with the
        // display density keeps the visual strength consistent across screens.
        val radius = (blurDp * resources.displayMetrics.density * 0.55f)
            .toInt()
            .coerceAtLeast(1)
        if (wallpaperBlurred == null || wallpaperBlurRadius != radius) {
            val metrics = resources.displayMetrics
            val cropped = ImageUtils.centerCrop(
                source,
                metrics.widthPixels.coerceAtLeast(1),
                metrics.heightPixels.coerceAtLeast(1)
            )
            val blurred = ImageUtils.blur(cropped, radius)
            if (cropped !== source && cropped !== blurred) cropped.recycle()
            wallpaperBlurred?.recycle()
            wallpaperBlurred = blurred
            wallpaperBlurRadius = radius
        }
        image.setImageBitmap(wallpaperBlurred ?: source)
    }

    private fun invalidateBlurCache() {
        wallpaperBlurred?.recycle()
        wallpaperBlurred = null
        wallpaperBlurRadius = -1
    }

    private fun showWallpaperBitmap(bitmap: Bitmap?, animate: Boolean) {
        val image = findViewById<ImageView>(R.id.wallpaper) ?: return
        image.setImageBitmap(bitmap)
        if (animate && animationsEnabled) {
            image.alpha = 0f
            image.animate().alpha(1f).setDuration(animDuration(220)).start()
        } else {
            image.alpha = 1f
        }
        refreshGlassViews()
    }

    /**
     * On some devices (Pixel 7a) the library's own backdrop capture renders
     * nearly invisible glass. Hand it our wallpaper bitmap directly: the
     * region behind the glass view, cropped from the launcher wallpaper.
     */
    private fun installBackdropCapture(view: View) {
        (view as? com.example.liquidglass.LiquidGlassView)
            ?.setCustomBackdropCapture { bounds ->
                val src = wallpaperSource ?: return@setCustomBackdropCapture null
                val root = findViewById<View>(R.id.root_layout)
                    ?: return@setCustomBackdropCapture null
                val loc = IntArray(2); view.getLocationInWindow(loc)
                val rootLoc = IntArray(2); root.getLocationInWindow(rootLoc)
                val left = (loc[0] - rootLoc[0] + bounds.left).toInt()
                    .coerceIn(0, (src.width - 1).coerceAtLeast(0))
                val top = (loc[1] - rootLoc[1] + bounds.top).toInt()
                    .coerceIn(0, (src.height - 1).coerceAtLeast(0))
                val w = bounds.width().toInt().coerceIn(1, src.width - left)
                val h = bounds.height().toInt().coerceIn(1, src.height - top)
                try {
                    Bitmap.createBitmap(src, left, top, w, h)
                } catch (e: Exception) {
                    Log.w(TAG, "Backdrop crop failed", e)
                    null
                }
            }
    }

    /**
     * Android < 13 gets no rim from the liquid-glass library; put our own
     * gliding sheen on top of the glass surface instead.
     */
    private fun addSheenOverlay(view: ViewGroup?, cornerRadiusDp: Float) {        if (view == null || Build.VERSION.SDK_INT >= 33) return
        if (view.findViewWithTag<View>(SHEEN_TAG) != null) return
        view.addView(
            GlassSheenView(this).apply {
                tag = SHEEN_TAG
                setCornerRadius(dpToPx(cornerRadiusDp).toFloat())
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
        )
    }

    /**
     * The liquid-glass surfaces cache their backdrop because the wallpaper is
     * static. Whenever the wallpaper (or its dim/blur state) changes we have to
     * ask them to render once more.
     */
    private fun refreshGlassViews() {
        findViewById<View>(R.id.dock_background)?.invalidate()
        // The widget page is the only page with glass surfaces. If it is
        // currently off-screen it gets rendered when bound, but invalidating a
        // live holder avoids a stale blur when the wallpaper changes.
        (viewPager?.getChildAt(0) as? RecyclerView)
            ?.findViewHolderForAdapterPosition(0)?.itemView?.let { page ->
                page.findViewById<View>(R.id.search_bar)?.invalidate()
                page.findViewById<View>(R.id.suggestions_card)?.invalidate()
            }
    }

    private fun pickWallpaper() {
        try {
            wallpaperPicker.launch(arrayOf("image/*"))
        } catch (e: Exception) {
            Log.w(TAG, "No image picker available", e)
            Toast.makeText(this, R.string.wallpaper_picker_missing, Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyWallpaperUri(uri: Uri) {
        try {
            val metrics = resources.displayMetrics
            val bitmap = ImageUtils.decodeSampled(
                { contentResolver.openInputStream(uri) },
                metrics.widthPixels.coerceAtLeast(1),
                metrics.heightPixels.coerceAtLeast(1)
            ) ?: return
            loadedWallpaperUri = uri.toString()
            wallpaperSource = bitmap
            invalidateBlurCache()
            showWallpaperBitmap(bitmap, animate = true)
            applyWallpaperEffects()
            // Deliberately do NOT touch WallpaperManager here. A launcher
            // wallpaper is a preview inside LEA; changing the system wallpaper
            // made "Use system wallpaper" impossible to undo.
        } catch (e: Exception) {
            Log.w(TAG, "Could not load wallpaper $uri", e)
            Toast.makeText(this, R.string.wallpaper_load_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun initViews() {
        viewPager = findViewById(R.id.view_pager)
        dockLayout = findViewById(R.id.dock_layout)
        dockContainer = findViewById(R.id.dock_container)
        pageIndicator = findViewById(R.id.page_indicator)
        folderOverlay = findViewById(R.id.folder_overlay)
        searchPill = findViewById(R.id.search_pill)
        searchPill?.setOnClickListener { openSearch() }

        val root = findViewById<View>(R.id.root_layout)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            systemBarTop = bars.top
            systemBarBottom = bars.bottom
            viewPager?.setPadding(0, bars.top, 0, 0)
            applyDockChrome()
            insets
        }
        ViewCompat.requestApplyInsets(root)

        findViewById<com.example.liquidglass.LiquidGlassView>(R.id.dock_background)?.apply {
            // The backdrop (wallpaper) is static, so re-rendering the blur,
            // refraction and dispersion every frame is pure waste. On the
            // Galaxy A02s the dynamic background alone dropped the launcher to
            // ~6 fps. Render once and only invalidate when the wallpaper
            // changes (see refreshGlassViews()).
            enableDynamicBackground = false
            enablePressEffect = false
            // Slightly stronger specular rim: the glare reads better on both
            // test devices and drives the moving lens highlight.
            edgeHighlightOpacity = 140f
            // Floating capsule: the radius follows the theme. The Material U
            // theme swaps in its own panel tint and a slightly tighter curve.
            val dockPalette = LauncherTheme.palette(this@LauncherActivity)
            GlassUi.prepare(
                this, dockPalette.dockRadiusDp,
                addSheen = true,
                tintColor = dockPalette.dockGlassTint,
                sheenOnTablet = true
            )
            edgeHighlightOpacity = 180f
            // The lens shader pipeline barely blurs on some devices (Pixel 7a:
            // the pill nearly vanished). The hardware-blur fallback renders a
            // proper frost on every API level, so the dock deliberately uses it.
            useShaderPipeline = false
            if (Build.VERSION.SDK_INT >= 33) {
                // On 33+ the fallback still captures too little; hand over our
                // own wallpaper crop (one-time render, static wallpaper).
                installBackdropCapture(this)
            }
            // The library shadow paints a large rectangle around the dock on
            // some devices; the classic shelf looks cleaner without it.
            enableShadow = false
        }

        dockLayout?.setOnLongClickListener {
            showHomeMenu()
            true
        }
        dockLayout?.setOnClickListener { if (isEditMode) exitEditMode() }

        pagerAdapter = LauncherPagerAdapter()
        viewPager?.apply {
            adapter = pagerAdapter
            // Keep detached pages in the RecyclerView cache so returning to
            // them reuses the existing view hierarchy (including the cached
            // glass backdrop) instead of rebuilding it.
            (getChildAt(0) as? RecyclerView)?.setItemViewCacheSize(3)
            // Keep the widget page (and thus its expensive glass backdrop)
            // attached; re-creating it on every swipe to the last app page
            // caused multi-hundred-millisecond frames on the Galaxy A02s.
            offscreenPageLimit = 2
            // iOS slides the pages horizontally; it does not fade or scale them.
            // The old fade/scale transformer forced every frame to composite two
            // full-screen layers and cost ~50 ms per frame on the Galaxy A02s.
            setPageTransformer(null)
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    currentPage = position
                    updatePageIndicator()
                }

                // No per-frame work while paging: the glare stays static
                // instead of gliding, which keeps page slides smooth on
                // weaker hardware (tablets) without changing the look.
            })
        }
        applyThemeChrome()
    }

    /** Phone icons stay at 60 dp until a dense grid would make them overlap. */
    private fun homeIconSizeDp(): Float {
        val base = ResponsiveLayout.iconSizeDp(this, iconScale)
        if (ResponsiveLayout.isTablet(this)) return base
        val cell = (resources.configuration.screenWidthDp - 44f) / gridColumns.coerceAtLeast(1)
        return base.coerceAtMost(cell * 0.72f).coerceAtLeast(40f)
    }

    private fun dockHeightPx(): Int {
        val icon = ResponsiveLayout.iconSizeDp(this, iconScale)
        return dpToPx(if (icon > 80f) 104f else 96f)
    }

    private fun dockLiftPx(): Int = systemBarBottom + dpToPx(8f)

    private fun indicatorBottomPx(): Int = dockLiftPx() + dockHeightPx() + dpToPx(10f)

    private fun editBarBottomPx(): Int = indicatorBottomPx() + dpToPx(28f)

    /** Floats the dock capsule above the navigation bar and clears the page marks. */
    private fun applyDockChrome() {
        val lift = dockLiftPx()
        val dockHeight = dockHeightPx()
        val screen = resources.displayMetrics.widthPixels
        val max = if (ResponsiveLayout.isTablet(this)) dpToPx(640f) else screen
        val side = ((screen - max) / 2).coerceAtLeast(dpToPx(8f))
        dockContainer?.let { dock ->
            (dock.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = lift
                params.marginStart = side
                params.marginEnd = side
                dock.layoutParams = params
            }
            dock.elevation = dpToPxF(10f)
        }
        findViewById<View>(R.id.dock_background)?.let { glass ->
            glass.layoutParams = glass.layoutParams.apply { this.height = dockHeight }
        }
        dockLayout?.let { layout ->
            layout.layoutParams = layout.layoutParams.apply { this.height = dockHeight }
        }
        pageIndicator?.let { indicator ->
            (indicator.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = indicatorBottomPx()
                indicator.layoutParams = params
            }
        }
        searchPill?.let { pill ->
            (pill.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = indicatorBottomPx() + dpToPx(18f)
                pill.layoutParams = params
            }
            pill.visibility = if (showSearchBar) View.VISIBLE else View.GONE
        }
        editModeBar?.let { bar ->
            (bar.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.gravity = Gravity.TOP or Gravity.END
                params.topMargin = systemBarTop + dpToPx(8f)
                params.marginEnd = dpToPx(16f)
                params.bottomMargin = 0
                bar.layoutParams = params
            }
        }
    }

    /**
     * Re-skins the always-visible chrome (dock capsule, folder scrim, edit
     * pills, page marks) for the active theme. Pages, widgets and sheets are
     * (re)built by refreshAll()/bind() and read the palette at creation
     * time, so a theme switch only needs this plus a refreshAll().
     */
    private fun applyThemeChrome() {
        val palette = LauncherTheme.palette(this)
        dockLayout?.background = LauncherTheme.dockBackground(this)
        folderOverlay?.setBackgroundColor(palette.folderOverlay)
        findViewById<com.example.liquidglass.LiquidGlassView>(R.id.dock_background)?.let {
            GlassUi.prepare(
                it, palette.dockRadiusDp,
                addSheen = true,
                tintColor = palette.dockGlassTint,
                sheenOnTablet = true
            )
        }
        // Existing edit-mode pills keep their old look until recreated.
        editModeBar?.let { bar ->
            for (i in 0 until bar.childCount) {
                (bar.getChildAt(i) as? TextView)?.apply {
                    background = LauncherTheme.pillBackground(this@LauncherActivity)
                    setTextColor(palette.textPrimary)
                }
            }
        }
        updatePageIndicator()
    }

    private fun setupGestures() {
        findViewById<View>(R.id.dock_background)?.setOnLongClickListener {
            showHomeMenu()
            true
        }
        pageIndicator?.setOnLongClickListener {
            showHomeMenu()
            true
        }
        findViewById<View>(R.id.root_layout)?.apply {
            setOnClickListener { if (isEditMode) exitEditMode() }
            installEditHold(this) {
                if (!isEditMode && !isLayoutLocked) enterEditMode()
            }
        }
        folderOverlay?.setOnClickListener { closeFolder() }
    }

    private fun setupBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    sheetVisible() -> hideSheet()
                    isFolderOpen -> closeFolder()
                    isEditMode -> exitEditMode()
                    // On the home screen back must never leave the launcher
                    // (iOS behavior); moving the task back would surface stale
                    // apps that were opened before.
                    else -> Unit
                }
            }
        })
    }

    private fun registerPackageReceiver() {
        packageReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                appRepository.loadApps()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private val timeTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshVisibleGlance()
        }
    }
    private var timeTickRegistered = false

    private fun registerTimeTick() {
        if (timeTickRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            timeTickReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        timeTickRegistered = true
    }

    private fun unregisterTimeTick() {
        if (!timeTickRegistered) return
        try {
            unregisterReceiver(timeTickReceiver)
        } catch (_: Exception) {
            // already unregistered
        }
        timeTickRegistered = false
    }

    private fun refreshVisibleGlance() {
        val recycler = viewPager?.getChildAt(0) as? RecyclerView ?: return
        for (index in 0 until recycler.childCount) {
            val grid = recycler.getChildAt(index)
                .findViewById<RecyclerView>(R.id.apps_grid) ?: continue
            refreshGlance(grid)
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
        registerTimeTick()
        refreshVisibleGlance()
    }

    override fun onStop() {
        unregisterTimeTick()
        super.onStop()
        widgetHost.stopListening()
        saveLayout()
    }

    override fun onResume() {
        super.onResume()
        val previousGrid = gridColumns
        val previousRows = gridRows
        val previousTheme = appliedTheme
        val previousTint = appliedTint
        LauncherTheme.invalidateTintCache()
        val previousIcon = iconScale
        val previousAnimations = animationsEnabled
        val previousSearch = showSearchBar
        val previousGlance = showGlance
        val previousDots = showNotificationBadges
        val previousCount = showNotificationCount
        val previousIconPack = appliedIconPack
        val previousIconStyle = appliedIconStyle
        loadPreferences()
        if (previousTheme != appliedTheme) {
            applyThemeChrome()
        }
        if (previousIconPack != appliedIconPack || previousIconStyle != appliedIconStyle ||
            previousTint != appliedTint
        ) {
            lastAppsHash = 0
            folderItemCache.clear()
        }

        if (isLayoutLocked && isEditMode) exitEditMode()

        if (prefs.getBoolean("reload_layout", false)) {
            prefs.edit().putBoolean("reload_layout", false).apply()
            savedLayoutApplied = false
            lastAppsHash = 0
            allApps.clear()
            dockApps.clear()
            folders.clear()
            folderItemCache.clear()
            closeFolder()
            refreshAll()
        }

        if (previousGrid != gridColumns || previousRows != gridRows ||
            previousTheme != appliedTheme || previousTint != appliedTint ||
            previousIcon != iconScale ||
            previousAnimations != animationsEnabled || previousSearch != showSearchBar ||
            previousGlance != showGlance ||
            previousDots != showNotificationBadges || previousCount != showNotificationCount
        ) {
            refreshAll()
        }
        loadSystemWallpaper()
        appRepository.loadApps()
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Tablets rotate in place (handled config changes): recompute the
        // grid for the new size and rebuild the pages. Open sheets were
        // padded for the old width, so dismiss them instead of leaving a
        // stale layout behind.
        if (sheetVisible()) hideSheet()
        loadPreferences()
        applyThemeChrome()
        refreshAll()
        viewPager?.setCurrentItem(currentPage, false)
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
            // already unregistered
        }
        widgetHost.onDestroy()
    }

    // ---------------------------------------------------------------------------------------------
    // Data
    // ---------------------------------------------------------------------------------------------

    private fun observeApps() {
        appRepository.apps.observe(this, Observer { apps ->
            val hash = (
                apps.joinToString("|") { it.packageName } + "|" + appliedIconPack + "|" +
                    appliedIconStyle + "|tint:" + appliedTint +
                    "|custom:" + customIconRepository.version()
                ).hashCode()
            if (hash == lastAppsHash && savedLayoutApplied) return@Observer
            lastAppsHash = hash

            if (!savedLayoutApplied) {
                savedLayoutApplied = true
                applySavedLayout(apps)
            } else {
                mergeApps(apps)
            }
            refreshAll()

            if (!initialPageApplied) {
                initialPageApplied = true
                currentPage = if (pageCount > 1) 1 else 0
                viewPager?.setCurrentItem(currentPage, false)
                updatePageIndicator()
            }
        })
    }

    private fun applySavedLayout(apps: List<AppInfo>) {
        val arranged = LayoutMerge.apply(
            apps.map { it.packageName },
            layoutRepository.loadLayout()
        )
        applyArrangement(arranged, apps.associateBy { it.packageName })
    }

    private fun mergeApps(apps: List<AppInfo>) {
        val current = ArrangedHome(
            home = allApps.map { it.packageName },
            dock = dockApps.map { it.packageName },
            folders = folders.map { folder ->
                SavedFolder(
                    id = folder.id,
                    name = folder.name,
                    apps = folder.apps.map { it.packageName }
                )
            }
        )
        val arranged = LayoutMerge.merge(current, apps.map { it.packageName })
        applyArrangement(arranged, apps.associateBy { it.packageName })
    }

    private fun applyArrangement(arranged: ArrangedHome, byPackage: Map<String, AppInfo>) {
        allApps.clear()
        dockApps.clear()
        folders.clear()
        folderItemCache.clear()
        arranged.home.mapNotNullTo(allApps) { byPackage[it] }
        arranged.dock.mapNotNullTo(dockApps) { byPackage[it] }
        arranged.folders.forEach { savedFolder ->
            val folderApps = savedFolder.apps.mapNotNull { byPackage[it] }.toMutableList()
            if (folderApps.size >= 2) {
                folders.add(FolderInfo(savedFolder.id, savedFolder.name, folderApps))
            }
        }
    }

    private fun saveLayout() {
        if (!savedLayoutApplied) return
        layoutRepository.saveLayout(
            SavedLayout(
                appOrder = allApps.map { it.packageName },
                dock = dockApps.map { it.packageName },
                folders = folders.map { folder ->
                    SavedFolder(
                        id = folder.id,
                        name = folder.name,
                        apps = folder.apps.map { it.packageName }
                    )
                }
            )
        )
    }

    // ---------------------------------------------------------------------------------------------
    // Rendering
    // ---------------------------------------------------------------------------------------------

    private fun homeItems(): List<AppInfo> {
        val items = ArrayList<AppInfo>(allApps.size + folders.size)
        // Widgets placed on the app pages sit at the top, in their saved
        // order, as full-width rows above the first app page's icons.
        widgetEntries().filter { it.onAppPage }.forEach { entry ->
            items.add(
                AppInfo(
                    packageName = WIDGET_PREFIX + entry.id,
                    label = "",
                    icon = null,
                    isSystemApp = true
                )
            )
        }
        items.addAll(allApps)
        folders.forEach { items.add(folderToItem(it)) }
        return items
    }

    /** Grid slots an item occupies: widgets span the full row. */
    private fun itemCost(item: AppInfo): Int =
        if (item.packageName.startsWith(WIDGET_PREFIX)) gridColumns else 1

    /**
     * Slots available on a page. When the glance row is on, the first home
     * page keeps one row free for the clock, weather and date cards.
     */
    private fun pageCapacity(pageIndex: Int): Int {
        val reserved = if (pageIndex == 0 && showGlance) gridColumns else 0
        return (iconsPerPage - reserved).coerceAtLeast(gridColumns)
    }

    /** Splits [items] into pages. Apps that do not fit move to the next page. */
    private fun pageRanges(items: List<AppInfo>): List<Pair<Int, Int>> {
        if (items.isEmpty()) return listOf(0 to 0)
        val ranges = mutableListOf<Pair<Int, Int>>()
        var start = 0
        var cost = 0
        var page = 0
        for (i in items.indices) {
            val itemSlots = itemCost(items[i])
            if (cost + itemSlots > pageCapacity(page) && i > start) {
                ranges.add(start to i)
                start = i
                cost = 0
                page++
            }
            cost += itemSlots
        }
        ranges.add(start to items.size)
        return ranges
    }

    private fun folderToItem(folder: FolderInfo): AppInfo {
        return folderItemCache.getOrPut(folder.id) {
            AppInfo(
                packageName = FOLDER_PREFIX + folder.id,
                label = folder.name,
                icon = buildFolderIcon(folder),
                folderId = folder.id,
                isSystemApp = true
            )
        }
    }

    private fun buildFolderIcon(folder: FolderInfo): Drawable? {
        val size = dpToPx(64f)
        if (size <= 0) return null
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.density = resources.displayMetrics.densityDpi
        val canvas = Canvas(bitmap)
        val radius = size * 0.26f

        // Folder tile: a frosted rounded square so the grid reads as one folder,
        // even when only one or two slots are filled.
        val palette = LauncherTheme.palette(this)
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.folderFill }
        val tileStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardStroke
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(1f).toFloat().coerceAtLeast(1f)
        }
        val tile = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(tile, radius, radius, tilePaint)
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, size * 0.55f,
                0x66FFFFFF, 0x00FFFFFF, android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(tile, radius, radius, sheen)
        canvas.drawRoundRect(tile, radius, radius, tileStroke)

        val count = folder.apps.size.coerceAtMost(9)
        val columns = 3
        val inner = size * 0.10f
        val gap = size * 0.035f
        val cell = (size - 2 * inner - gap) / columns
        val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.hairline }
        val slotRadius = cell * 0.24f
        folder.apps.take(count).forEachIndexed { index, app ->
            val col = index % columns
            val row = index / columns
            val left = inner + col * (cell + gap)
            val top = inner + row * (cell + gap)
            val slot = RectF(left, top, left + cell, top + cell)
            canvas.drawRoundRect(slot, slotRadius, slotRadius, slotPaint)
            val icon = app.icon ?: return@forEachIndexed
            val oldBounds = icon.bounds
            val inset = (cell * 0.06f).toInt()
            icon.bounds = Rect(
                slot.left.toInt() + inset,
                slot.top.toInt() + inset,
                slot.right.toInt() - inset,
                slot.bottom.toInt() - inset
            )
            icon.draw(canvas)
            icon.bounds = oldBounds
        }
        return BitmapDrawable(resources, bitmap)
    }

    private fun refreshAll() {
        updatePageCount()
        pagerAdapter?.notifyDataSetChanged()
        updateDock()
        updatePageIndicator()
        if (isFolderOpen) currentFolder?.let { openFolder(it.id) }
    }

    private fun updatePageCount() {
        val appPages = pageRanges(homeItems()).size
        pageCount = appPages + 1
        if (currentPage >= pageCount) {
            currentPage = pageCount - 1
            viewPager?.setCurrentItem(currentPage, false)
        }
    }

    private fun updatePageIndicator() {
        val indicator = pageIndicator ?: return
        indicator.removeAllViews()
        for (i in 0 until pageCount) {
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    dpToPx(7f),
                    dpToPx(7f)
                ).apply {
                    marginStart = dpToPx(4f)
                    marginEnd = dpToPx(4f)
                }
                background = LauncherTheme.dotBackground(
                    this@LauncherActivity, i == currentPage
                )
            }
            indicator.addView(dot)
            if (animationsEnabled) {
                dot.scaleX = if (i == currentPage) 1f else 0.72f
                dot.scaleY = dot.scaleX
                dot.alpha = if (i == currentPage) 1f else 0.7f
                dot.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(animDuration(200))
                    .setStartDelay(i * 12L)
                    .start()
            }
        }
    }

    private fun updateDock() {
        val dock = dockLayout ?: return
        val cluster = dpToPx(480f)
        val inner = if (ResponsiveLayout.isTablet(this) && dock.width > cluster) {
            (dock.width - cluster) / 2
        } else {
            dpToPx(8f)
        }
        dock.setPadding(inner, 0, inner, 0)
        dock.removeAllViews()
        dockApps.forEach { app ->
            val item = createDockItem()
            bindItem(item, app, compact = true)
            dock.addView(item)
        }
    }

    private fun clockText(): String =
        DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date())

    private fun calendarText(): String =
        DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date())

    /** Clock, weather placeholder and today's date on the first home page. */
    private fun buildGlanceRow(): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            clipChildren = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(12f) }
        }
        row.addView(glanceCard(getString(R.string.glance_clock), clockText(), R.id.glance_clock_value), glanceLayout(1.35f))
        row.addView(
            glanceCard(
                getString(R.string.glance_weather),
                getString(R.string.glance_weather_value),
                0,
                getString(R.string.glance_weather_hint)
            ),
            glanceLayout(1f)
        )
        row.addView(
            glanceCard(getString(R.string.glance_calendar), calendarText(), R.id.glance_calendar_value),
            glanceLayout(1.15f)
        )
        return row
    }

    private fun glanceLayout(weight: Float) = LinearLayout.LayoutParams(0, dpToPx(108f), weight).apply {
        marginStart = dpToPx(4f)
        marginEnd = dpToPx(4f)
    }

    private fun glanceCard(title: String, value: String, valueId: Int, hint: String? = null): View {
        val palette = LauncherTheme.palette(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(12f), dpToPx(10f), dpToPx(12f), dpToPx(10f))
            addView(TextView(this@LauncherActivity).apply {
                text = title
                textSize = 13f
                setTextColor(palette.textSecondary)
            })
            addView(TextView(this@LauncherActivity).apply {
                if (valueId != 0) id = valueId
                text = value
                textSize = 20f
                setTextColor(palette.textPrimary)
                setShadowLayer(8f, 0f, 1f, 0x66000000)
            })
            if (hint != null) {
                addView(TextView(this@LauncherActivity).apply {
                    text = hint
                    textSize = 11f
                    maxLines = 2
                    setTextColor(palette.textHint)
                })
            }
        }
        val glass = com.example.liquidglass.LiquidGlassView(this)
        GlassUi.prepare(glass, 22f, addSheen = true, tintColor = palette.glassTint)
        glass.enableBackdropBlur = true
        glass.enableShadow = true
        findViewById<View>(R.id.wallpaper)?.let { glass.backdropSource = it }
        glass.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        return glass
    }

    private fun refreshGlance(grid: RecyclerView) {
        for (index in 0 until grid.childCount) {
            val child = grid.getChildAt(index)
            if (child.tag != GLANCE_PREFIX) continue
            child.findViewById<TextView>(R.id.glance_clock_value)?.text = clockText()
            child.findViewById<TextView>(R.id.glance_calendar_value)?.text = calendarText()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Plain icon item (Bliss look: no glass card around icons)
    // ---------------------------------------------------------------------------------------------

    private fun createAppItem(): FrameLayout {
        val root = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            clipChildren = false
            clipToPadding = false
            setPadding(dpToPx(2f), dpToPx(4f), dpToPx(2f), dpToPx(2f))
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
        }

        val iconSize = homeIconSizeDp().toInt()
        val iconBox = FrameLayout(this).apply {
            id = R.id.icon_box
            clipChildren = false
            layoutParams = LinearLayout.LayoutParams(dpToPx(iconSize.toFloat()), dpToPx(iconSize.toFloat()))
        }

        val icon = ImageView(this).apply {
            id = R.id.app_icon
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        val notification = TextView(this).apply {
            id = R.id.notification_badge
            layoutParams = FrameLayout.LayoutParams(dpToPx(20f), dpToPx(20f)).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dpToPx(-3f)
                rightMargin = dpToPx(-3f)
            }
            gravity = Gravity.CENTER
            textSize = 10f
            setTextColor(0xFF1A1814.toInt())
            setBackgroundResource(R.drawable.notification_badge_bg)
            visibility = View.GONE
            typeface = Typeface.create("sans-serif-bold", Typeface.NORMAL)
        }

        val uninstall = TextView(this).apply {
            id = R.id.uninstall_badge
            layoutParams = FrameLayout.LayoutParams(dpToPx(44f), dpToPx(44f)).apply {
                gravity = Gravity.TOP or Gravity.START
                topMargin = dpToPx(-6f)
                marginStart = dpToPx(-6f)
            }
            gravity = Gravity.CENTER
            text = "−"
            textSize = 15f
            setTextColor(0xCC000000.toInt())
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundResource(R.drawable.uninstall_badge_bg)
            visibility = View.GONE
        }

        iconBox.addView(icon)
        iconBox.addView(notification)
        iconBox.addView(uninstall)

        val label = TextView(this).apply {
            id = R.id.app_label
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dpToPx(4f) }
            textSize = 12f
            letterSpacing = 0f
            setTextColor(0xFFFFFFFF.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            setPadding(dpToPx(2f), 0, dpToPx(2f), 0)
            setShadowLayer(8f, 0f, 1.5f, 0xCC0E0D0B.toInt())
        }
        // Long app names ("Microsoft 365 (Office)", "ESET Password Manager")
        // used to be cut off on narrow screens. Shrink the text slightly
        // instead, like iOS does, before falling back to an ellipsis.
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            label, 10, 12, 1, TypedValue.COMPLEX_UNIT_SP
        )

        content.addView(iconBox)
        content.addView(label)
        root.addView(content)
        return root
    }

    private fun createDockItem(): FrameLayout {
        val root = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            clipChildren = false
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }

        val iconSize = ResponsiveLayout.iconSizeDp(this@LauncherActivity, iconScale)
            .toInt().coerceAtLeast(44)
        val iconBox = FrameLayout(this).apply {
            id = R.id.icon_box
            clipChildren = false
            layoutParams = FrameLayout.LayoutParams(dpToPx(iconSize.toFloat()), dpToPx(iconSize.toFloat())).apply {
                gravity = Gravity.CENTER
            }
        }

        val icon = ImageView(this).apply {
            id = R.id.app_icon
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        val notification = TextView(this).apply {
            id = R.id.notification_badge
            layoutParams = FrameLayout.LayoutParams(dpToPx(18f), dpToPx(18f)).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dpToPx(-3f)
                rightMargin = dpToPx(-3f)
            }
            gravity = Gravity.CENTER
            textSize = 9f
            setTextColor(0xFF1A1814.toInt())
            setBackgroundResource(R.drawable.notification_badge_bg)
            visibility = View.GONE
            typeface = Typeface.create("sans-serif-bold", Typeface.NORMAL)
        }

        val label = TextView(this).apply { id = R.id.app_label; visibility = View.GONE }
        val uninstall = TextView(this).apply { id = R.id.uninstall_badge; visibility = View.GONE }

        iconBox.addView(icon)
        iconBox.addView(notification)
        iconBox.addView(label)
        iconBox.addView(uninstall)
        root.addView(iconBox)
        return root
    }

    /** Hold timing for entering edit mode: follows the normal system
     *  long-press feel (500 ms) so it triggers reliably without waiting. */
    private val editHoldTimeout = 500L
    private val editHoldSlopSq: Float by lazy {
        val slop = ViewConfiguration.get(this).scaledTouchSlop * 1.5f
        slop * slop
    }

    private class EditHold(val x: Float, val y: Float, val onCancel: () -> Unit)

    /** Cancels/re-arms the hold state for [view] based on [event]. */
    private fun feedEditHold(view: View, event: MotionEvent, armed: () -> Unit) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                (view.tag as? EditHold)?.let { hold -> hold.onCancel() }
                val x = event.rawX
                val y = event.rawY
                val runnable = Runnable { armed() }
                view.tag = EditHold(x, y) { view.removeCallbacks(runnable) }
                view.postDelayed(runnable, editHoldTimeout)
                if (animationsEnabled && view.findViewById<View>(R.id.app_icon) != null) {
                    view.animate().scaleX(0.96f).scaleY(0.96f)
                        .setDuration(animDuration(120)).start()
                }
            }
            MotionEvent.ACTION_MOVE -> {
                (view.tag as? EditHold)?.let { hold ->
                    val dx = event.rawX - hold.x
                    val dy = event.rawY - hold.y
                    if (dx * dx + dy * dy > editHoldSlopSq) hold.onCancel()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                (view.tag as? EditHold)?.let { hold -> hold.onCancel() }
                view.tag = null
                if (view.findViewById<View>(R.id.app_icon) != null) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(animDuration(120)).start()
                }
            }
        }
    }

    /**
     * Requires a deliberate hold before [armed] runs; plain taps keep working.
     * Replaces the system long-press, which fired too quickly for edit mode.
     */
    private fun installEditHold(view: View, armed: () -> Unit) {
        view.setOnLongClickListener(null)
        view.isLongClickable = false
        view.setOnTouchListener { v, event ->
            feedEditHold(v, event, armed)
            false
        }
    }

    private fun applyBadge(view: View, app: AppInfo) {
        val notification = view.findViewById<TextView>(R.id.notification_badge) ?: return
        val count = if (showNotificationBadges) NotificationBadgeStore.countFor(app.packageName) else 0
        if (count > 0) {
            notification.text = if (showNotificationCount) {
                if (count > 99) "99+" else count.toString()
            } else {
                ""
            }
            notification.visibility = View.VISIBLE
        } else {
            notification.visibility = View.GONE
        }
    }

    private fun bindItem(view: View, app: AppInfo, compact: Boolean = false) {
        view.tag = app
        view.setTag(R.id.bound_app, app)
        val icon = view.findViewById<ImageView>(R.id.app_icon)
        val label = view.findViewById<TextView>(R.id.app_label)
        val uninstall = view.findViewById<TextView>(R.id.uninstall_badge)

        icon?.setImageDrawable(app.icon)
        label?.text = app.label
        label?.visibility = if (compact) View.GONE else View.VISIBLE
        // Dock items have no visible label, so expose the app name to
        // TalkBack on the icon itself.
        if (compact) view.contentDescription = app.label

        applyBadge(view, app)

        val isFolder = app.packageName.startsWith(FOLDER_PREFIX)

        view.setOnClickListener {
            if (isEditMode) return@setOnClickListener
            if (isFolder) app.folderId?.let { openFolder(it) } else launchApp(app, view)
        }

        // A hold at the normal long-press duration (500 ms): long enough
        // not to fire on ordinary taps, short enough to feel immediate.
        installEditHold(view) {
            if (isLayoutLocked) return@installEditHold
            if (!isEditMode) enterEditMode(rebuild = false)
            if (isFolder) {
                HapticFeedback.medium(this)
                enterEditMode(rebuild = true)
            } else {
                startDrag(view, app)
            }
        }

        val showMinus = isEditMode && !isLayoutLocked && !isFolder && !app.isSystemApp
        uninstall?.visibility = if (showMinus) View.VISIBLE else View.GONE
        uninstall?.setOnClickListener {
            if (showMinus) uninstallApp(app)
        }

        if (isEditMode && animationsEnabled) startWiggle(view) else stopWiggle(view)
    }

    private fun startWiggle(view: View) {
        if (view.getTag(R.id.wiggle_animator) is android.animation.Animator) return
        val tilt = android.animation.ObjectAnimator.ofFloat(view, "rotation", -2.2f, 2.2f)
        val bob = android.animation.ObjectAnimator.ofFloat(view, "translationY", 0f, dpToPxF(1.6f))
        val set = android.animation.AnimatorSet().apply {
            playTogether(tilt, bob)
            duration = animDuration(170).coerceAtLeast(60L)
            startDelay = (view.hashCode() % 90).toLong().coerceAtLeast(0L)
        }
        tilt.repeatMode = android.animation.ValueAnimator.REVERSE
        tilt.repeatCount = android.animation.ValueAnimator.INFINITE
        bob.repeatMode = android.animation.ValueAnimator.REVERSE
        bob.repeatCount = android.animation.ValueAnimator.INFINITE
        set.start()
        view.setTag(R.id.wiggle_animator, set)
    }

    private fun stopWiggle(view: View) {
        (view.getTag(R.id.wiggle_animator) as? android.animation.Animator)?.cancel()
        view.setTag(R.id.wiggle_animator, null)
        view.rotation = 0f
        view.translationY = 0f
    }

    // ---------------------------------------------------------------------------------------------
    // Edit mode (Bliss: no toolbar, tap empty space or back to leave)
    // ---------------------------------------------------------------------------------------------

    private fun enterEditMode(rebuild: Boolean = true) {
        if (isLayoutLocked || isEditMode) return
        isEditMode = true
        HapticFeedback.medium(this)
        showEditModeBar()
        if (rebuild) {
            pagerAdapter?.notifyDataSetChanged()
            updateDock()
        }
    }

    private fun exitEditMode() {
        if (!isEditMode) return
        isEditMode = false
        hideEditModeBar()
        pagerAdapter?.notifyDataSetChanged()
        updateDock()
        saveLayout()
    }

    private fun showEditModeBar() {
        if (editModeBar == null) {
            val bar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.END
                    topMargin = systemBarTop + dpToPx(8f)
                    marginEnd = dpToPx(16f)
                }
            }
            bar.addView(makePillButton(getString(R.string.done)) { exitEditMode() })
            bar.addView(makePillButton("⚙", round = true) {
                startActivity(Intent(this, SettingsActivity::class.java))
            })
            editModeBar = bar
            findViewById<ViewGroup>(R.id.root_layout)?.addView(bar)
        }
        editModeBar?.apply {
            visibility = View.VISIBLE
            animate().cancel()
            if (animationsEnabled) {
                alpha = 0f
                translationY = dpToPxF(12f)
                scaleX = 0.9f
                scaleY = 0.9f
                animate()
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(animDuration(220))
                    .setInterpolator(OvershootInterpolator(1.1f))
                    .start()
            } else {
                alpha = 1f
                translationY = 0f
                scaleX = 1f
                scaleY = 1f
            }
        }
    }

    private fun hideEditModeBar() {
        val bar = editModeBar ?: return
        bar.animate().cancel()
        if (animationsEnabled) {
            bar.animate()
                .alpha(0f)
                .translationY(dpToPxF(10f))
                .scaleX(0.94f)
                .scaleY(0.94f)
                .setDuration(animDuration(160))
                .withEndAction { bar.visibility = View.GONE }
                .start()
        } else {
            bar.visibility = View.GONE
        }
    }

    private fun makePillButton(text: String, round: Boolean = false, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            minHeight = dpToPx(44f)
            if (round) {
                setPadding(dpToPx(14f), dpToPx(8f), dpToPx(14f), dpToPx(8f))
            } else {
                setPadding(dpToPx(18f), dpToPx(8f), dpToPx(18f), dpToPx(8f))
            }
            background = LauncherTheme.pillBackground(this@LauncherActivity)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dpToPx(8f) }
            setOnClickListener { onClick() }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Drag & drop
    // ---------------------------------------------------------------------------------------------

    // ---------------------------------------------------------------------------------------------
    // iOS bottom sheets (rendered inside the activity, above everything)
    // ---------------------------------------------------------------------------------------------

    private fun showSheet(content: View) {
        val overlay = findViewById<FrameLayout>(R.id.sheet_overlay) ?: return
        // Invalidate the end action of a still-running close animation, or it
        // would hide the freshly opened sheet 170 ms later ("Größe ändern"
        // opened and instantly closed itself).
        sheetSeq++
        overlay.getChildAt(0)?.animate()?.cancel()
        // The edit-mode bar is added to the root layout after the sheet
        // overlay, so it would otherwise paint on top of the sheet.
        editModeBar?.let { bar ->
            if (bar.visibility == View.VISIBLE) bar.visibility = View.GONE
        }
        overlay.bringToFront()
        overlay.removeCallbacks {}
        overlay.removeAllViews()
        overlay.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        overlay.visibility = View.VISIBLE
        overlay.isClickable = true
        overlay.setOnClickListener { hideSheet() }
        // The sheet card would otherwise reveal the dock through its
        // translucent edges (and through the gap above "Cancel").
        setHomeChromeVisible(false)
        if (animationsEnabled) {
            content.alpha = 0f
            content.translationY = dpToPxF(48f)
            content.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(animDuration(240))
                .setInterpolator(DecelerateInterpolator(1.5f))
                .start()
        } else {
            content.alpha = 1f
        }
    }

    private fun hideSheet(after: (() -> Unit)? = null) {
        val overlay = findViewById<FrameLayout>(R.id.sheet_overlay) ?: run { after?.invoke(); return }
        if (overlay.visibility != View.VISIBLE || overlay.childCount == 0) {
            overlay.visibility = View.GONE
            setHomeChromeVisible(true)
            after?.invoke()
            return
        }
        val content = overlay.getChildAt(0)
        // If a new sheet is opened while this one animates out, the sequence
        // moves on and this end action must not close the new sheet.
        val token = ++sheetSeq
        val finish = {
            if (token == sheetSeq) {
                overlay.visibility = View.GONE
                overlay.removeAllViews()
                if (isEditMode) editModeBar?.visibility = View.VISIBLE
                setHomeChromeVisible(true)
                after?.invoke()
            }
        }
        if (animationsEnabled && content != null) {
            content.animate()
                .alpha(0f)
                .translationY(dpToPxF(36f))
                .setDuration(animDuration(170))
                .withEndAction { finish() }
                .start()
        } else {
            finish()
        }
    }

    private fun sheetVisible(): Boolean =
        findViewById<FrameLayout>(R.id.sheet_overlay)?.visibility == View.VISIBLE

    /** Hides home-screen chrome that would show through or overlap a sheet. */
    private fun setHomeChromeVisible(visible: Boolean) {
        val state = if (visible) View.VISIBLE else View.INVISIBLE
        dockContainer?.visibility = state
        pageIndicator?.visibility = state
    }

    private fun sheetRoot(topAligned: Boolean = false): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (topAligned) Gravity.TOP else Gravity.BOTTOM
            // Tablets centre the sheet card within 560dp; phones keep 10dp.
            val side = ResponsiveLayout.centeredSidePaddingPx(this@LauncherActivity, 560, 10f)
            setPadding(
                side,
                if (topAligned) dpToPx(12f) + (viewPager?.paddingTop ?: 0) else 0,
                side,
                dpToPx(14f) + systemBarBottom
            )
        }
    }

    private fun sheetCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = LauncherTheme.sheetBackground(this@LauncherActivity)
        setPadding(0, dpToPx(8f), 0, dpToPx(8f))
    }

    private fun sheetHairline(): View = View(this).apply {
        setBackgroundColor(LauncherTheme.palette(this@LauncherActivity).hairline)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(1f)
        )
    }

    private fun sheetRow(
        label: String,
        bold: Boolean = false,
        destructive: Boolean = false,
        onClick: (() -> Unit)? = null
    ): TextView = TextView(this).apply {
        text = label
        textSize = 17f
        setTypeface(typeface, if (bold) Typeface.BOLD else Typeface.NORMAL)
        val palette = LauncherTheme.palette(this@LauncherActivity)
        setTextColor(if (destructive) palette.destructive else palette.textPrimary)
        gravity = Gravity.CENTER
        minHeight = dpToPx(54f)
        setOnClickListener {
            hideSheet()
            onClick?.invoke()
        }
    }

    private fun sheetTitle(label: String): TextView = TextView(this).apply {
        text = label
        textSize = 13f
        setTextColor(LauncherTheme.palette(this@LauncherActivity).textSecondary)
        gravity = Gravity.CENTER
        minHeight = dpToPx(42f)
    }

    private fun sheetCancel(label: String = getString(R.string.cancel)): TextView =
        TextView(this).apply {
            text = label
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
            gravity = Gravity.CENTER
            minHeight = dpToPx(56f)
            background = LauncherTheme.sheetBackground(this@LauncherActivity)
            setOnClickListener { hideSheet() }
        }

    /** Rounded dark field with an icon and an input, used by search sheets. */
    private fun sheetSearchField(hint: String): Pair<LinearLayout, EditText> {
        val field = EditText(this).apply {
            this.hint = hint
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = null
            setPadding(dpToPx(14f), 0, dpToPx(14f), 0)
            val palette = LauncherTheme.palette(this@LauncherActivity)
            setTextColor(palette.textPrimary)
            setHintTextColor(palette.textHint)
            textSize = 16f
        }
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_search)
            setColorFilter(LauncherTheme.palette(this@LauncherActivity).textSecondary)
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(14f), 0, dpToPx(14f), 0)
            addView(icon, LinearLayout.LayoutParams(dpToPx(20f), dpToPx(20f)))
            addView(field, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44f)
            ).apply { marginStart = dpToPx(10f) })
        }
        // Real liquid glass: blurs the wallpaper behind the field.
        val glass = com.example.liquidglass.LiquidGlassView(this)
        val fieldPalette = LauncherTheme.palette(this)
        glass.cornerRadius = dpToPx(fieldPalette.searchFieldRadiusDp).toFloat()
        glass.glassTint = fieldPalette.searchFieldTint
        glass.enableBackdropBlur = true
        findViewById<View?>(R.id.wallpaper)?.let { glass.backdropSource = it }
        glass.addView(
            inner,
            android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                glass,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44f)
                )
            )
        }
        return row to field
    }


    private fun startDrag(view: View, app: AppInfo) {
        if (isLayoutLocked) return
        stopWiggle(view)
        draggedView = view
        draggedApp = app
        dragReferenceX = Float.NaN
        dragReferenceY = Float.NaN
        isDragging = false

        view.elevation = dpToPx(16f).toFloat()
        view.translationZ = dpToPx(16f).toFloat()
        view.animate().scaleX(1.12f).scaleY(1.12f).setDuration(100).start()
        view.setOnTouchListener { v, event -> handleDragTouch(v, event) }
        disallowParentIntercept(view)
        HapticFeedback.medium(this)
    }

    private fun handleDragTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (dragReferenceX.isNaN()) {
                    dragReferenceX = event.rawX
                    dragReferenceY = event.rawY
                }
                val dx = event.rawX - dragReferenceX
                val dy = event.rawY - dragReferenceY
                if (!isDragging && Math.hypot(dx.toDouble(), dy.toDouble()) > dpToPx(4f)) {
                    isDragging = true
                }
                if (isDragging) {
                    view.translationX = dx
                    view.translationY = dy
                    highlightDropTarget(event.rawX, event.rawY)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                endDrag(view, event.rawX, event.rawY)
            }
        }
        return true
    }

    private fun disallowParentIntercept(view: View) {
        var parent = view.parent
        while (parent is View) {
            parent.requestDisallowInterceptTouchEvent(true)
            parent = (parent as View).parent
        }
    }

    private fun highlightDropTarget(rawX: Float, rawY: Float) {
        val target = findDropTargetItem(rawX, rawY)?.let { findItemView(it) }
        if (target !== highlightedView) {
            highlightedView?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(80)?.start()
            target?.animate()?.scaleX(1.08f)?.scaleY(1.08f)?.setDuration(80)?.start()
            highlightedView = target
        }
    }

    private fun findItemView(app: AppInfo): View? {
        val views = mutableListOf<View>()
        currentGrid()?.let { grid -> for (i in 0 until grid.childCount) views.add(grid.getChildAt(i)) }
        dockLayout?.let { dock -> for (i in 0 until dock.childCount) views.add(dock.getChildAt(i)) }
        return views.firstOrNull { (it.tag as? AppInfo)?.packageName == app.packageName }
    }

    private fun findDropTargetItem(rawX: Float, rawY: Float): AppInfo? {
        val views = mutableListOf<View>()
        currentGrid()?.let { grid -> for (i in 0 until grid.childCount) views.add(grid.getChildAt(i)) }
        dockLayout?.let { dock -> for (i in 0 until dock.childCount) views.add(dock.getChildAt(i)) }

        // Only a drop directly on another item is a folder/dock target. A
        // nearest-item fallback made almost every drop on free space swallow
        // the app into a folder, which made reordering impossible.
        views.forEach { child ->
            val rect = Rect()
            child.getGlobalVisibleRect(rect)
            if (rect.contains(rawX.toInt(), rawY.toInt())) {
                val app = child.tag as? AppInfo
                if (app != null && app.packageName != draggedApp?.packageName) {
                    return app
                }
            }
        }
        return null
    }

    private fun endDrag(view: View, rawX: Float, rawY: Float) {
        val app = draggedApp
        view.setOnTouchListener(null)
        view.elevation = 0f
        view.translationZ = 0f
        view.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        highlightedView?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(80)?.start()
        highlightedView = null

        if (!isDragging) {
            view.translationX = 0f
            view.translationY = 0f
            draggedView = null
            draggedApp = null
            if (isEditMode) {
                pagerAdapter?.notifyDataSetChanged()
                updateDock()
            }
            return
        }

        var handled = false
        if (app != null) {
            val target = findDropTargetItem(rawX, rawY)
            val targetIsDockApp = target != null && dockApps.any { it.packageName == target.packageName }
            val droppedInDock = isInside(dockLayout, rawX, rawY)
            // Dragging a dock icon onto the pages must remove it from the dock,
            // otherwise it would exist both in the dock and in the app grid.
            if (!droppedInDock) {
                dockApps.removeAll { it.packageName == app.packageName }
            }
            handled = when {
                isFolderOpen && isInside(folderOverlay, rawX, rawY) -> {
                    currentFolder?.let { addAppToFolder(it.id, app) }
                    true
                }
                droppedInDock -> moveToDock(app)
                // Dropping on a dock icon must not fold both apps into a
                // folder inside the dock; treat it as a dock move.
                targetIsDockApp -> moveToDock(app)
                target == null -> reorderToPointer(app, rawX, rawY)
                target.packageName.startsWith(FOLDER_PREFIX) -> {
                    target.folderId?.let { addAppToFolder(it, app) }
                    true
                }
                target.packageName == app.packageName -> true
                else -> createFolder(app, target)
            }
        }

        if (!handled) animateBack(view) else view.translationX = 0f

        draggedView = null
        draggedApp = null
        isDragging = false
        saveLayout()
        if (isEditMode) {
            pagerAdapter?.notifyDataSetChanged()
            updateDock()
        }
    }

    private fun isInside(view: View?, rawX: Float, rawY: Float): Boolean {
        if (view == null || view.visibility != View.VISIBLE) return false
        val rect = Rect()
        view.getGlobalVisibleRect(rect)
        return rect.contains(rawX.toInt(), rawY.toInt())
    }

    private fun animateBack(view: View) {
        view.animate().translationX(0f).translationY(0f).setDuration(220)
            .setInterpolator(OvershootInterpolator(1.1f)).start()
    }

    private fun moveToDock(app: AppInfo): Boolean {
        if (dockApps.any { it.packageName == app.packageName }) return true

        if (dockApps.size >= 4) {
            val removed = dockApps.removeAt(dockApps.lastIndex)
            if (allApps.none { it.packageName == removed.packageName }) allApps.add(removed)
        }
        allApps.removeAll { it.packageName == app.packageName }
        removeFromAllFolders(app.packageName)
        dockApps.add(app)
        folderItemCache.clear()
        refreshAll()
        return true
    }

    private fun reorderToPointer(app: AppInfo, rawX: Float, rawY: Float): Boolean {
        val grid = currentGrid() ?: return false
        if (rawX < 0 || rawY < 0) return false

        var insertion = allApps.size
        for (i in 0 until grid.childCount) {
            val child = grid.getChildAt(i)
            val rect = Rect()
            child.getGlobalVisibleRect(rect)
            if (rawY < rect.centerY() || (rawY < rect.bottom && rawX < rect.centerX())) {
                val targetApp = child.tag as? AppInfo ?: continue
                val index = allApps.indexOfFirst { it.packageName == targetApp.packageName }
                if (index >= 0) {
                    insertion = index
                    break
                }
            }
        }

        allApps.removeAll { it.packageName == app.packageName }
        dockApps.removeAll { it.packageName == app.packageName }
        val bounded = insertion.coerceIn(0, allApps.size)
        allApps.add(bounded, app)
        refreshAll()
        return true
    }

    private fun currentGrid(): RecyclerView? {
        val pager = viewPager ?: return null
        if (currentPage <= 0) return null
        val inner = pager.getChildAt(0) as? RecyclerView ?: return null
        val holder = inner.findViewHolderForAdapterPosition(currentPage) ?: return null
        return holder.itemView.findViewById(R.id.apps_grid)
    }

    // ---------------------------------------------------------------------------------------------
    // Groups
    // ---------------------------------------------------------------------------------------------

    private fun createFolder(first: AppInfo, second: AppInfo): Boolean {
        if (first.packageName.startsWith(FOLDER_PREFIX) ||
            second.packageName.startsWith(FOLDER_PREFIX) ||
            first.packageName.startsWith(WIDGET_PREFIX) ||
            second.packageName.startsWith(WIDGET_PREFIX)
        ) {
            return false
        }
        allApps.removeAll { it.packageName == first.packageName || it.packageName == second.packageName }
        dockApps.removeAll { it.packageName == first.packageName || it.packageName == second.packageName }

        val folder = FolderInfo(
            id = UUID.randomUUID().toString(),
            name = getString(R.string.untitled_group),
            apps = mutableListOf(first, second)
        )
        folders.add(folder)
        folderItemCache.clear()
        refreshAll()
        saveLayout()
        openFolder(folder.id)
        return true
    }

    private fun openFolder(folderId: String) {
        val folder = folders.firstOrNull { it.id == folderId } ?: return
        val overlay = folderOverlay ?: return
        currentFolder = folder
        isFolderOpen = true

        overlay.removeAllViews()
        overlay.visibility = View.VISIBLE
        overlay.alpha = 0f
        overlay.animate().alpha(1f).setDuration(animDuration(190)).start()
        overlay.setOnClickListener { closeFolder() }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(18f), dpToPx(18f), dpToPx(18f), dpToPx(14f))
            background = LauncherTheme.folderBackground(this@LauncherActivity)
            isClickable = true
            setOnClickListener { /* consume */ }
        }
        folderCard = card

        val title = TextView(this).apply {
            text = folder.name
            setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
            textSize = 20f
            letterSpacing = 0.02f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(14f))
            setOnClickListener { showRenameGroupDialog(folder) }
        }

        val rows = ceil(folder.apps.size / 3.0).toInt().coerceIn(1, 3)
        val folderRowDp = ResponsiveLayout.folderItemHeightDp(this, iconScale)
        val grid = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@LauncherActivity, 3)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(rows * folderRowDp)
            )
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            itemAnimator = null
            adapter = FolderAppsAdapter(folder)
        }

        card.addView(title)
        card.addView(grid)
        overlay.addView(
            card,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
                // Tablets: keep the folder card within 560dp centred.
                val side = ResponsiveLayout.centeredSidePaddingPx(this@LauncherActivity, 640, 20f)
                marginStart = side
                marginEnd = side
            }
        )

        if (animationsEnabled) {
            card.scaleX = 0.86f
            card.scaleY = 0.86f
            card.alpha = 0f
            card.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(animDuration(240))
                .setInterpolator(OvershootInterpolator(1.05f))
                .start()
        }
    }

    private fun closeFolder() {
        if (!isFolderOpen) return
        isFolderOpen = false
        currentFolder = null
        val overlay = folderOverlay ?: return
        folderCard?.animate()
            ?.scaleX(0.9f)
            ?.scaleY(0.9f)
            ?.alpha(0f)
            ?.setDuration(animDuration(150))
            ?.start()
        folderCard = null
        overlay.animate().alpha(0f).setDuration(animDuration(190)).withEndAction {
            overlay.visibility = View.GONE
            overlay.removeAllViews()
        }.start()
    }

    private fun showRenameGroupDialog(folder: FolderInfo) {
        val input = EditText(this).apply {
            setText(folder.name)
            setSelection(folder.name.length)
            setPadding(dpToPx(20f), dpToPx(12f), dpToPx(20f), dpToPx(12f))
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.rename_group)
            .setView(input)
            .setPositiveButton(R.string.ok) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    folder.name = name
                    folderItemCache.remove(folder.id)
                    refreshAll()
                    saveLayout()
                    openFolder(folder.id)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private inner class FolderAppsAdapter(private val folder: FolderInfo) :
        RecyclerView.Adapter<FolderAppsAdapter.Holder>() {

        inner class Holder(val item: FrameLayout) : RecyclerView.ViewHolder(item)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val item = createAppItem()
            item.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(ResponsiveLayout.folderItemHeightDp(this@LauncherActivity, iconScale))
            )
            return Holder(item)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val app = folder.apps[position]
            bindItem(holder.item, app)
            installEditHold(holder.item) { removeAppFromFolder(folder, app) }
        }

        override fun getItemCount(): Int = folder.apps.size
    }

    private fun removeAppFromFolder(folder: FolderInfo, app: AppInfo) {
        HapticFeedback.medium(this)
        folder.apps.removeAll { it.packageName == app.packageName }
        if (allApps.none { it.packageName == app.packageName }) allApps.add(app)

        if (folder.apps.size < 2) {
            folders.removeAll { it.id == folder.id }
            folder.apps.forEach { remaining ->
                if (allApps.none { it.packageName == remaining.packageName }) allApps.add(remaining)
            }
            folderItemCache.clear()
            closeFolder()
        } else {
            folderItemCache.remove(folder.id)
            openFolder(folder.id)
        }
        refreshAll()
        saveLayout()
    }

    private fun addAppToFolder(folderId: String, app: AppInfo) {
        if (app.packageName.startsWith(FOLDER_PREFIX)) return
        val folder = folders.firstOrNull { it.id == folderId } ?: return
        if (folder.apps.any { it.packageName == app.packageName }) return

        allApps.removeAll { it.packageName == app.packageName }
        dockApps.removeAll { it.packageName == app.packageName }
        folder.apps.add(app)
        folderItemCache.remove(folder.id)
        refreshAll()
        saveLayout()
        Toast.makeText(this, R.string.added_to_folder, Toast.LENGTH_SHORT).show()
    }

    private fun removeFromAllFolders(packageName: String) {
        folders.forEach { folder -> folder.apps.removeAll { it.packageName == packageName } }
        val dissolved = folders.filter { it.apps.size < 2 }
        folders.removeAll(dissolved)
        dissolved.forEach { folder ->
            folder.apps.forEach { remaining ->
                if (allApps.none { it.packageName == remaining.packageName }) allApps.add(remaining)
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Launch / search
    // ---------------------------------------------------------------------------------------------

    private fun launchApp(app: AppInfo, source: View? = null) {
        HapticFeedback.light(this)
        rememberRecent(app)
        val open = {
            app.intent?.let { intent ->
                try {
                    startActivity(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch ${app.packageName}", e)
                    Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
                }
            }
        }
        if (source != null && animationsEnabled) {
            source.animate()
                .scaleX(0.86f)
                .scaleY(0.86f)
                .setDuration(animDuration(90))
                .withEndAction {
                    source.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(animDuration(150))
                        .start()
                    open()
                }
                .start()
        } else {
            open()
        }
    }

    private fun rememberRecent(app: AppInfo) {
        val now = System.currentTimeMillis()
        val recents = prefs.getStringSet(PREFS_RECENTS, emptySet())?.toMutableSet() ?: mutableSetOf()
        recents.add(app.packageName)
        prefs.edit().putLong("used_${app.packageName}", now).apply()
        while (recents.size > 20) {
            val oldest = recents.minByOrNull { prefs.getLong("used_$it", 0L) } ?: break
            recents.remove(oldest)
            prefs.edit().remove("used_$oldest").apply()
        }
        prefs.edit().putStringSet(PREFS_RECENTS, recents).apply()
    }

    private fun recentApps(): List<AppInfo> {
        val packages = prefs.getStringSet(PREFS_RECENTS, emptySet()) ?: emptySet()
        if (packages.isEmpty()) return emptyList()
        val byPackage = allApps.associateBy { it.packageName }
        return packages
            .sortedByDescending { prefs.getLong("used_$it", 0L) }
            .mapNotNull { byPackage[it] }
            .take(8)
    }

    private fun openSearch() {
        HapticFeedback.light(this)

        val listHeight = (resources.displayMetrics.heightPixels * 0.46f).toInt()
        val (searchField, queryField) = sheetSearchField(getString(R.string.search_hint))

        val card = sheetCard().apply {
            setPadding(dpToPx(12f), dpToPx(10f), dpToPx(12f), dpToPx(6f))
            addView(searchField, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44f)
            ))
        }

        val listView = ListView(this).apply {
            divider = android.graphics.drawable.ColorDrawable(0x1AFFFFFF.toInt())
            dividerHeight = dpToPx(1f)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val adapter = SearchAdapter()
        listView.adapter = adapter
        card.addView(listView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, listHeight
        ).apply { topMargin = dpToPx(12f) })

        val root = sheetRoot(topAligned = true)
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)

        fun update(query: String) {
            adapter.submit(appRepository.searchApps(query), query)
        }

        queryField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                update(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        queryField.setOnEditorActionListener { _, actionId, event ->
            val isSearch = actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isSearch) {
                val query = queryField.text.toString().trim()
                if (query.isNotEmpty()) {
                    hideSheet()
                    openWebSearch(query)
                }
                true
            } else false
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val entry = adapter.getItem(position)
            hideSheet()
            if (entry.app != null) launchApp(entry.app) else openWebSearch(queryField.text.toString())
        }

        update("")
        queryField.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(queryField, InputMethodManager.SHOW_IMPLICIT)
    }

    private data class SearchEntry(val app: AppInfo?, val title: String)

    private inner class SearchAdapter : BaseAdapter() {
        private val entries = mutableListOf<SearchEntry>()

        fun submit(apps: List<AppInfo>, query: String) {
            entries.clear()
            entries.addAll(apps.take(25).map { SearchEntry(it, it.label) })
            if (query.isNotBlank()) {
                entries.add(SearchEntry(null, getString(R.string.web_search_for, query.trim())))
            }
            notifyDataSetChanged()
        }

        override fun getCount(): Int = entries.size
        override fun getItem(position: Int): SearchEntry = entries[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = (convertView as? LinearLayout) ?: LinearLayout(this@LauncherActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpToPx(14f), dpToPx(10f), dpToPx(14f), dpToPx(10f))
            }
            row.removeAllViews()

            val entry = entries[position]
            val isWeb = entry.app == null
            val icon = ImageView(this@LauncherActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dpToPx(34f), dpToPx(34f)).apply {
                    marginEnd = dpToPx(14f)
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
                if (isWeb) {
                    setImageResource(R.drawable.ic_search)
                    setColorFilter(LauncherTheme.palette(this@LauncherActivity).accent)
                } else {
                    setImageDrawable(entry.app?.icon)
                }
            }
            val text = TextView(this@LauncherActivity).apply {
                this.text = entry.title
                textSize = 16f
                setTextColor(0xFFFFFFFF.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            row.addView(icon)
            row.addView(text)
            return row
        }
    }

    private fun openWebSearch(query: String) {
        val encoded = Uri.encode(query)
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.qwant.com/?q=$encoded"))
        try {
            startActivity(webIntent)
        } catch (e: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_WEB_SEARCH)
                fallback.putExtra(SearchManager.QUERY, query)
                startActivity(fallback)
            } catch (e2: Exception) {
                Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Home menu / settings / widgets
    // ---------------------------------------------------------------------------------------------

    private fun showHomeMenu() {
        // The menu is a normal (non-edit) surface; keeping the edit bar around
        // made it draw over the sheet and swallow taps.
        if (isEditMode) exitEditMode()
        val actions = mutableListOf<Pair<String, () -> Unit>>()
        actions.add(getString(R.string.edit_apps) to {
            enterEditMode()
            viewPager?.setCurrentItem(1, false)
        })
        actions.add(getString(R.string.add_widget) to { addWidget() })
        actions.add(getString(R.string.wallpaper) to { pickWallpaper() })
        if (!isDefaultLauncher()) {
            actions.add(getString(R.string.set_default_launcher) to { requestDefaultLauncher() })
        }
        actions.add(
            (if (isLayoutLocked) getString(R.string.unlock_layout) else getString(R.string.layout_lock)) to {
                isLayoutLocked = !isLayoutLocked
                prefs.edit().putBoolean("layout_lock", isLayoutLocked).apply()
                if (isLayoutLocked && isEditMode) exitEditMode()
                Toast.makeText(
                    this,
                    if (isLayoutLocked) R.string.layout_locked else R.string.layout_unlocked,
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
        actions.add(getString(R.string.settings_title) to {
            startActivity(Intent(this, SettingsActivity::class.java))
        })

        val card = sheetCard()
        actions.forEachIndexed { index, (label, action) ->
            if (index > 0) card.addView(sheetHairline())
            card.addView(sheetRow(label) { action() })
        }
        val root = sheetRoot()
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val spacer = View(this)
        spacer.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(10f)
        )
        root.addView(spacer)
        root.addView(sheetCancel(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)
    }

    private fun requestDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(android.app.role.RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                startActivity(roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME))
                return
            }
        }
        startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
    }

    private fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(android.app.role.RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == packageName
    }

    private fun addWidget() {
        pendingWidgetOnAppPage = currentPage != 0
        if (!isDefaultLauncher()) {
            Toast.makeText(this, R.string.set_as_default_first, Toast.LENGTH_LONG).show()
            startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
            return
        }
        val manager = AppWidgetManager.getInstance(this)
        val providers = manager.installedProviders
            .filter { it.provider != null }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
        if (providers.isEmpty()) {
            Toast.makeText(this, R.string.widgets_not_supported, Toast.LENGTH_SHORT).show()
            return
        }
        openWidgetPicker(providers)
    }

    /** iOS-style widget picker: search field plus a scrollable provider list. */
    private fun openWidgetPicker(providers: List<android.appwidget.AppWidgetProviderInfo>) {
        val pm = packageManager
        data class Item(
            val provider: android.appwidget.AppWidgetProviderInfo,
            val title: String,
            val appLabel: String
        )
        val allItems = providers.map { provider ->
            val widgetLabel = runCatching { provider.loadLabel(pm).toString() }
                .getOrElse { provider.provider.packageName }
            val appLabel = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(provider.provider.packageName, 0))
                    .toString()
            }.getOrElse { provider.provider.packageName }
            Item(provider, widgetLabel, appLabel)
        }

        val (searchField, queryField) = sheetSearchField(getString(R.string.widget_picker_search))
        val listHeight = (resources.displayMetrics.heightPixels * 0.48f).toInt()

        val listView = ListView(this).apply {
            divider = android.graphics.drawable.ColorDrawable(0x1AFFFFFF.toInt())
            dividerHeight = dpToPx(1f)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val emptyView = TextView(this).apply {
            text = getString(R.string.widget_picker_empty)
            textSize = 14f
            setTextColor(0xFF98989E.toInt())
            gravity = Gravity.CENTER
            setPadding(dpToPx(24f), dpToPx(24f), dpToPx(24f), dpToPx(24f))
        }
        val shown = mutableListOf<Item>()
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = shown.size
            override fun getItem(position: Int): Item = shown[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = (convertView as? LinearLayout) ?: LinearLayout(this@LauncherActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dpToPx(10f), dpToPx(10f), dpToPx(10f), dpToPx(10f))
                }
                row.removeAllViews()
                val item = shown[position]
                val icon = ImageView(this@LauncherActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(dpToPx(40f), dpToPx(40f))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    val appIcon = runCatching { pm.getApplicationIcon(item.provider.provider.packageName) }.getOrNull()
                    setImageDrawable(appIcon?.let { SquircleIconDrawable(it, appliedIconStyle ?: SquircleIconDrawable.STYLE_GLASS, appliedTint) })
                }
                val labels = LinearLayout(this@LauncherActivity).apply {
                    orientation = LinearLayout.VERTICAL
                }
                labels.addView(TextView(this@LauncherActivity).apply {
                    text = item.title
                    textSize = 16f
                    setTextColor(0xFFFFFFFF.toInt())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                labels.addView(TextView(this@LauncherActivity).apply {
                    text = getString(R.string.widget_picker_app, item.appLabel)
                    textSize = 12f
                    setTextColor(0xFF98989E.toInt())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                row.addView(icon)
                row.addView(labels, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dpToPx(14f) })
                return row
            }
        }
        fun applyFilter(query: String) {
            val normalized = query.trim().lowercase()
            shown.clear()
            shown.addAll(allItems.filter {
                normalized.isEmpty() ||
                    it.title.lowercase().contains(normalized) ||
                    it.appLabel.lowercase().contains(normalized)
            })
            adapter.notifyDataSetChanged()
            emptyView.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        }

        listView.adapter = adapter
        listView.setOnItemClickListener { _, _, position, _ ->
            val item = shown.getOrNull(position) ?: return@setOnItemClickListener
            hideSheet {
                bindWidget(item.provider)
            }
        }

        val card = sheetCard().apply {
            setPadding(dpToPx(12f), dpToPx(10f), dpToPx(12f), dpToPx(6f))
            addView(sheetTitle(getString(R.string.add_widget)))
            addView(TextView(this@LauncherActivity).apply {
                text = getString(R.string.widget_picker_subtitle)
                textSize = 12f
                setTextColor(0x80EBEBF5.toInt())
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(searchField, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44f)
            ).apply { topMargin = dpToPx(10f) })
            val holder = FrameLayout(this@LauncherActivity)
            holder.addView(listView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, listHeight
            ))
            holder.addView(emptyView, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            ))
            addView(holder, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dpToPx(10f) })
        }

        val root = sheetRoot(topAligned = false)
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val spacer = View(this)
        spacer.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(10f)
        )
        root.addView(spacer)
        root.addView(sheetCancel(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)
        applyFilter("")

        queryField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilter(s?.toString().orEmpty())
            }
        })
    }

    private fun bindWidget(provider: android.appwidget.AppWidgetProviderInfo) {
        val widgetId = widgetHost.allocateWidgetId()
        pendingWidgetId = widgetId
        if (widgetHost.bindAllowed(widgetId, provider)) {
            finishAddWidget(widgetId)
            return
        }
        val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
        }
        try {
            startActivityForResult(bindIntent, REQUEST_BIND_WIDGET)
        } catch (e: Exception) {
            Log.w(TAG, "Could not bind widget", e)
            widgetHost.deleteWidget(widgetId)
            pendingWidgetId = -1
            Toast.makeText(this, R.string.widgets_not_supported, Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_PICK_WIDGET -> {
                val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
                if (resultCode != RESULT_OK || id == -1) {
                    if (pendingWidgetId != -1) widgetHost.deleteWidget(pendingWidgetId)
                    pendingWidgetId = -1
                    return
                }
                pendingWidgetId = id
                val provider = widgetHost.providerInfo(id)
                if (provider != null && !widgetHost.bindAllowed(id, provider)) {
                    val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
                    }
                    startActivityForResult(bindIntent, REQUEST_BIND_WIDGET)
                } else {
                    finishAddWidget(id)
                }
            }
            REQUEST_BIND_WIDGET -> {
                val id = pendingWidgetId
                if (id != -1 && resultCode == RESULT_OK) {
                    finishAddWidget(id)
                } else {
                    if (id != -1) widgetHost.deleteWidget(id)
                }
                pendingWidgetId = -1
            }
            REQUEST_CONFIGURE_WIDGET -> {
                val id = pendingConfigureWidgetId
                if (id != -1) {
                    // Recreate the host view so the new configuration is shown.
                    widgetViews.remove(id)?.let { view ->
                        (view.parent as? ViewGroup)?.removeView(view)
                    }
                    rebuildWidgetPage()
                }
                pendingConfigureWidgetId = -1
            }
        }
    }

    private fun finishAddWidget(widgetId: Int) {
        widgetLayoutRepository.add(
            widgetId,
            defaultWidgetHeightDp(widgetHost.providerInfo(widgetId)),
            pendingWidgetOnAppPage
        )
        pendingWidgetId = -1
        widgetViews.remove(widgetId)
        // Land on the page the widget was added to.
        val targetPage = if (pendingWidgetOnAppPage) 1 else 0
        pendingWidgetOnAppPage = false
        currentPage = targetPage
        viewPager?.setCurrentItem(targetPage, true)
        rebuildWidgetPage()
        Toast.makeText(this, R.string.widget_added, Toast.LENGTH_SHORT).show()
    }

    private fun widgetEntries(): List<WidgetLayoutRepository.Entry> {
        val valid = mutableListOf<WidgetLayoutRepository.Entry>()
        widgetLayoutRepository.entries().forEach { entry ->
            if (widgetHost.providerInfo(entry.id) != null) {
                valid += entry
            } else {
                // The provider was uninstalled. Drop the dead binding instead
                // of querying AppWidgetManager for it on every activity start.
                widgetHost.deleteWidget(entry.id)
                widgetLayoutRepository.remove(entry.id)
                widgetViews.remove(entry.id)?.let { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                }
            }
        }
        return valid
    }

    private fun defaultWidgetHeightDp(info: AppWidgetProviderInfo?): Int {
        val min = info?.minHeight ?: 0
        return (min + 48).coerceIn(WidgetLayoutRepository.MIN_HEIGHT_DP + 20, 420)
    }

    private fun rebuildWidgetPage() {
        pagerAdapter?.notifyDataSetChanged()
    }

    private fun attachWidgets(container: LinearLayout) {
        container.removeAllViews()
        val entries = widgetEntries().filter { !it.onAppPage }
        val density = resources.displayMetrics.density
        val widthDp = ((resources.displayMetrics.widthPixels - dpToPx(32f)) / density)
            .toInt().coerceAtLeast(120)

        if (entries.isEmpty()) {
            val placeholder = LayoutInflater.from(this)
                .inflate(R.layout.widget_container, container, false)
            placeholder.findViewById<TextView>(R.id.add_widget_button)?.apply {
                // Match the active theme (Material U button vs iOS pill).
                background = LauncherTheme.pillBackground(this@LauncherActivity)
                setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
                setOnClickListener { addWidget() }
            }
            container.addView(placeholder)
            return
        }

        entries.forEach { entry ->
            container.addView(
                buildWidgetCard(entry, widthDp),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(entry.heightDp.toFloat())
                ).apply { bottomMargin = dpToPx(10f) }
            )
        }

        // Always offer a way to add another widget directly on the page.
        val addButton = makePillButton(getString(R.string.add_widget_button)) { addWidget() }
        addButton.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dpToPx(8f)
            bottomMargin = dpToPx(132f)
        }
        container.addView(addButton)
    }

    /** Builds one widget card (host view + options handle) for [entry]. */
    private fun buildWidgetCard(
        entry: WidgetLayoutRepository.Entry,
        widthDp: Int
    ): View {
        val info = widgetHost.providerInfo(entry.id) ?: return buildWidgetErrorCard(entry.id)
        val widgetView = widgetViews[entry.id]
            ?: widgetHost.createWidgetView(entry.id)?.also { widgetViews[entry.id] = it }
            ?: return buildWidgetErrorCard(entry.id)

        (widgetView.parent as? ViewGroup)?.removeView(widgetView)
        widgetView.setOnLongClickListener {
            showWidgetMenu(entry.id)
            true
        }

        // Widgets need real cell dimensions, otherwise RemoteViews fall
        // back to a tiny compact layout (which looks like missing UI).
        widgetView.updateAppWidgetSize(
            null,
            widthDp,
            entry.heightDp,
            widthDp,
            entry.heightDp
        )

        val card = FrameLayout(this).apply {
            background = LauncherTheme.widgetCardBackground(this@LauncherActivity)
            clipToOutline = true
            val inset = dpToPx(6f)
            setPadding(inset, inset, inset, inset)
        }
        card.addView(
            widgetView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // Some widgets swallow touch events, so a dedicated handle keeps
        // resize/move/configure/remove reachable at all times.
        val handle = TextView(this).apply {
            text = "⋯"
            setTextColor(0x66FFFFFF.toInt())
            textSize = 16f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setBackgroundResource(R.drawable.widget_handle_bg)
            contentDescription = getString(R.string.widget_options)
            setOnClickListener { showWidgetMenu(entry.id) }
        }
        card.addView(
            handle,
            FrameLayout.LayoutParams(dpToPx(36f), dpToPx(36f)).apply {
                gravity = Gravity.TOP or Gravity.END
            }
        )
        return card
    }

    private fun buildWidgetErrorCard(widgetId: Int): View {
        return FrameLayout(this).apply {
            background = LauncherTheme.widgetCardBackground(this@LauncherActivity)
            val message = TextView(this@LauncherActivity).apply {
                text = getString(R.string.widget_unavailable)
                setTextColor(0xB3FFFFFF.toInt())
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(dpToPx(16f), dpToPx(16f), dpToPx(16f), dpToPx(16f))
            }
            addView(message, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ))
            setOnLongClickListener {
                showWidgetMenu(widgetId)
                true
            }
        }
    }

    private fun showWidgetMenu(widgetId: Int) {
        val entries = widgetEntries()
        val index = entries.indexOfFirst { it.id == widgetId }
        val info = widgetHost.providerInfo(widgetId)
        val card = sheetCard()
        card.addView(sheetTitle(info?.loadLabel(packageManager) ?: getString(R.string.widgets)))
        card.addView(sheetHairline())

        val rows = mutableListOf<Pair<String, () -> Unit>>()
        if (info?.configure != null) {
            rows += getString(R.string.widget_configure) to { configureWidget(widgetId, info) }
        }
        rows += getString(R.string.widget_resize) to { showWidgetResizeDialog(widgetId) }
        if (index > 0) {
            rows += getString(R.string.widget_move_up) to {
                widgetLayoutRepository.move(widgetId, -1)
                rebuildWidgetPage()
            }
        }
        if (index >= 0 && index < entries.lastIndex) {
            rows += getString(R.string.widget_move_down) to {
                widgetLayoutRepository.move(widgetId, 1)
                rebuildWidgetPage()
            }
        }
        val placement = entries.firstOrNull { it.id == widgetId }
        rows += getString(
            if (placement?.onAppPage == true) {
                R.string.widget_move_to_widget_page
            } else {
                R.string.widget_move_to_app_page
            }
        ) to {
            widgetLayoutRepository.setOnAppPage(
                widgetId,
                !(placement?.onAppPage ?: false)
            )
            rebuildWidgetPage()
        }
        rows += getString(R.string.remove) to { confirmRemoveWidget(widgetId) }
        rows.forEach { (label, action) ->
            card.addView(sheetRow(label) { action() })
        }

        val root = sheetRoot()
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val spacer = View(this)
        spacer.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(10f)
        )
        root.addView(spacer)
        root.addView(sheetCancel(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)
    }

    private fun showWidgetResizeDialog(widgetId: Int) {
        val step = 20
        val min = WidgetLayoutRepository.MIN_HEIGHT_DP
        val max = WidgetLayoutRepository.MAX_HEIGHT_DP
        val current = widgetLayoutRepository.heightFor(widgetId).coerceIn(min, max)

        val card = sheetCard()
        card.addView(sheetTitle(getString(R.string.widget_resize)))
        val valueLabel = TextView(this).apply {
            setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dpToPx(8f), 0, dpToPx(10f))
        }
        card.addView(valueLabel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val seek = SeekBar(this).apply {
            this.max = (max - min) / step
            progress = ((current - min) / step).coerceIn(0, this.max)
            val resizePalette = LauncherTheme.palette(this@LauncherActivity)
            progressTintList = android.content.res.ColorStateList.valueOf(resizePalette.accent)
            thumbTintList = android.content.res.ColorStateList.valueOf(resizePalette.textPrimary)
            backgroundTintList = android.content.res.ColorStateList.valueOf(resizePalette.sliderTrack)
        }
        card.addView(seek, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dpToPx(12f), 0, dpToPx(12f), dpToPx(10f)) })
        fun updateLabel() {
            valueLabel.text = getString(
                R.string.widget_height_value,
                min + seek.progress * step
            )
        }
        updateLabel()
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) =
                updateLabel()

            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })

        val root = sheetRoot()
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val spacer = View(this)
        spacer.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(10f)
        )
        root.addView(spacer)
        val done = TextView(this).apply {
            text = getString(R.string.done)
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
            gravity = Gravity.CENTER
            minHeight = dpToPx(56f)
            background = LauncherTheme.sheetBackground(this@LauncherActivity)
            setOnClickListener {
                widgetLayoutRepository.setHeight(widgetId, min + seek.progress * step)
                widgetViews.remove(widgetId)
                rebuildWidgetPage()
                hideSheet()
            }
        }
        root.addView(done, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)
    }

    private fun configureWidget(widgetId: Int, info: AppWidgetProviderInfo) {
        val configure = info.configure ?: return
        pendingConfigureWidgetId = widgetId
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        try {
            startActivityForResult(intent, REQUEST_CONFIGURE_WIDGET)
        } catch (e: Exception) {
            pendingConfigureWidgetId = -1
            Log.w(TAG, "Could not open widget configuration", e)
            Toast.makeText(this, R.string.widgets_not_supported, Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmRemoveWidget(widgetId: Int) {
        val card = sheetCard()
        card.addView(sheetTitle(getString(R.string.remove_widget)))
        card.addView(sheetHairline())
        card.addView(sheetRow(getString(R.string.remove), destructive = true) {
            widgetViews.remove(widgetId)?.let { view ->
                (view.parent as? ViewGroup)?.removeView(view)
            }
            widgetHost.deleteWidget(widgetId)
            widgetLayoutRepository.remove(widgetId)
            rebuildWidgetPage()
        })
        val root = sheetRoot()
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val spacer = View(this)
        spacer.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(10f)
        )
        root.addView(spacer)
        root.addView(sheetCancel(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)
    }

    // ---------------------------------------------------------------------------------------------
    // Notifications
    // ---------------------------------------------------------------------------------------------

    private fun observeNotifications() {
        NotificationBadgeStore.counts.observe(this) {
            if (isDragging) return@observe
            refreshVisibleBadges()
        }
    }

    /**
     * Rewrites badge labels on icons that are already on screen. A full pager
     * rebind would rebuild every page, including widgets and glass, on each
     * notification.
     */
    private fun refreshVisibleBadges() {
        val root = findViewById<View>(R.id.root_layout) ?: return
        refreshBadgesIn(root)
    }

    private fun refreshBadgesIn(view: View) {
        val app = view.getTag(R.id.bound_app) as? AppInfo
        if (app != null && view.findViewById<View>(R.id.notification_badge) != null) {
            applyBadge(view, app)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                refreshBadgesIn(view.getChildAt(index))
            }
        }
    }

    private fun uninstallApp(app: AppInfo) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Uninstall failed", e)
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Pager
    // ---------------------------------------------------------------------------------------------

    private inner class LauncherPagerAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemViewType(position: Int): Int = if (position == 0) TYPE_WIDGET else TYPE_APPS

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return if (viewType == TYPE_WIDGET) {
                WidgetViewHolder(inflater.inflate(R.layout.page_widget, parent, false))
            } else {
                AppsViewHolder(inflater.inflate(R.layout.page_apps, parent, false))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (holder) {
                is WidgetViewHolder -> holder.bind()
                is AppsViewHolder -> holder.bind(position - 1)
            }
        }

        override fun getItemCount(): Int = pageCount

        override fun getItemId(position: Int): Long = position.toLong()
    }

    private inner class WidgetViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val searchBar: com.example.liquidglass.LiquidGlassView? = view.findViewById(R.id.search_bar)
        private val suggestionsLabel: TextView? = view.findViewById(R.id.suggestions_label)
        private val suggestionsCard: com.example.liquidglass.LiquidGlassView? = view.findViewById(R.id.suggestions_card)
        private val suggestionsRecycler: RecyclerView? = view.findViewById(R.id.suggestions_recycler)
        private val widgetsContainer: LinearLayout? = view.findViewById(R.id.widgets_container)
        private val suggestionsAdapter = SuggestionsAdapter()

        init {
            view.setOnClickListener { if (isEditMode) exitEditMode() }
            installEditHold(view) {
                if (!isEditMode && !isLayoutLocked) enterEditMode()
            }
        }

        fun bind() {
            searchBar?.visibility = if (showSearchBar) View.VISIBLE else View.GONE
            (searchBar?.layoutParams as? LinearLayout.LayoutParams)?.let { params ->
                params.topMargin = dpToPx(if (isEditMode) 46f else 0f)
                searchBar.layoutParams = params
            }
            // Static wallpaper -> the glass only has to be rendered once.
            searchBar?.enableDynamicBackground = false
            searchBar?.enableShadow = true
            // Slightly stronger specular rim (see dock setup).
            val palette = LauncherTheme.palette(this@LauncherActivity)
            searchBar?.let {
                GlassUi.prepare(
                    it, palette.searchRadiusDp,
                    addSheen = true, tintColor = palette.glassTint
                )
            }
            searchBar?.setOnClickListener { openSearch() }
            suggestionsCard?.apply {
                enableDynamicBackground = false
                enableShadow = true
                edgeHighlightOpacity = 140f
            }
            suggestionsCard?.let {
                GlassUi.prepare(
                    it, palette.suggestionsRadiusDp,
                    addSheen = true, tintColor = palette.glassTint
                )
                // The sheen overlay spans the card (MATCH_PARENT); inside a
                // wrap_height LiquidGlassView on Android < 13 that stretched
                // the card over the whole widget page and pushed the widgets
                // below the fold. Give the card its content height explicitly:
                // padding 14 + label ~16 + gap 4 + recycler 108 + padding 10.
                it.layoutParams = it.layoutParams.apply {
                    height = dpToPx(156f)
                }
            }
            // Tablets: centre the widget page column within 760dp instead of
            // stretching search bar and cards across the whole width.
            ResponsiveLayout.applyCenteredPadding(itemView, 760, 16f)

            suggestionsRecycler?.layoutManager =
                LinearLayoutManager(this@LauncherActivity, RecyclerView.HORIZONTAL, false)
            suggestionsRecycler?.adapter = suggestionsAdapter
            suggestionsRecycler?.clipChildren = false
            suggestionsRecycler?.clipToPadding = false

            val suggestions = recentApps()
            suggestionsCard?.visibility = if (suggestions.isEmpty()) View.GONE else View.VISIBLE
            suggestionsLabel?.text = getString(R.string.suggestions)
            suggestionsAdapter.setItems(suggestions)
            suggestionsRecycler?.post { suggestionsAdapter.notifyDataSetChanged() }

            widgetsContainer?.let { attachWidgets(it) }
        }
    }

    private inner class AppsViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val appsGrid: RecyclerView = view.findViewById(R.id.apps_grid)
        private val adapter = AppsPageAdapter()

        init {
            appsGrid.layoutManager = GridLayoutManager(this@LauncherActivity, gridColumns)
            // Widgets placed on app pages span the full row.
            (appsGrid.layoutManager as? GridLayoutManager)?.spanSizeLookup =
                object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int): Int =
                        if (adapter.isWidgetAt(position)) gridColumns else 1
                }
            appsGrid.adapter = adapter
            appsGrid.clipChildren = false
            appsGrid.clipToPadding = false
            appsGrid.itemAnimator = null

            // RecyclerView swallows click listeners set directly on it; detect
            // taps and long-presses on empty grid cells through an item touch
            // listener instead. Taps on icons are left untouched.
            val gesture = GestureDetector(
                this@LauncherActivity,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapUp(e: MotionEvent): Boolean {
                        if (isEditMode) exitEditMode()
                        return true
                    }
                }
            )
            appsGrid.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
                override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                    if (rv.findChildViewUnder(e.x, e.y) == null) {
                        gesture.onTouchEvent(e)
                        // Empty space: deliberate hold enters edit mode.
                        feedEditHold(rv, e) {
                            if (!isEditMode && !isLayoutLocked) enterEditMode()
                        }
                    }
                    return false
                }
            })
        }

        fun bind(pageIndex: Int) {
            (appsGrid.layoutManager as? GridLayoutManager)?.spanCount = gridColumns
            appsGrid.setPadding(
                dpToPx(22f),
                dpToPx(8f),
                dpToPx(22f),
                dpToPx(188f)
            )
            val items = homeItems()
            val ranges = pageRanges(items)
            val (start, end) = ranges.getOrElse(pageIndex) { items.size to items.size }
            val pageItems = ArrayList<AppInfo>()
            if (pageIndex == 0 && showGlance) {
                pageItems.add(
                    AppInfo(packageName = GLANCE_PREFIX, label = "", isSystemApp = true)
                )
            }
            if (start < items.size) {
                pageItems.addAll(items.subList(start, end.coerceAtMost(items.size)))
            }
            // A cached page view is already populated; re-notifying would
            // rebuild every icon and cost an extra frame. Badges and the
            // edit-mode decorations still have to follow their state changes.
            if (adapter.sameItems(pageItems) && adapter.boundEditMode == isEditMode &&
                adapter.boundIcons == pageItems.map { it.icon }
            ) {
                refreshBadges()
                refreshGlance(appsGrid)
                return
            }
            adapter.setItems(pageItems)
            adapter.boundEditMode = isEditMode
            adapter.boundIcons = pageItems.map { it.icon }
            appsGrid.post { adapter.notifyDataSetChanged() }
        }

        /** Cheap update for the notification counts without rebinding icons. */
        private fun refreshBadges() {
            for (i in 0 until appsGrid.childCount) {
                val child = appsGrid.getChildAt(i)
                val app = child.tag as? AppInfo ?: continue
                applyBadge(child, app)
            }
        }
    }

    private inner class AppsPageAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val items = mutableListOf<AppInfo>()
        /** Edit state the current item views were decorated for. */
        var boundEditMode = false

        /** Icon drawable instances the current item views were rendered
         *  with. A theme switch changes the effective icon style (Material
         *  U icons) without changing package names, and the intermediate
         *  refresh runs before the fresh icons arrive — comparing the
         *  instances themselves keeps the cache honest in both cases. */
        var boundIcons: List<android.graphics.drawable.Drawable?> = emptyList()

        inner class AppViewHolder(val item: FrameLayout) : RecyclerView.ViewHolder(item)

        inner class WidgetViewHolder(val item: FrameLayout) : RecyclerView.ViewHolder(item)

        fun isWidgetAt(position: Int): Boolean {
            val name = items.getOrNull(position)?.packageName ?: return false
            return name.startsWith(WIDGET_PREFIX) || name == GLANCE_PREFIX
        }

        fun sameItems(newItems: List<AppInfo>): Boolean {
            if (items.size != newItems.size) return false
            return items.indices.all { items[it].packageName == newItems[it].packageName }
        }

        fun setItems(newItems: List<AppInfo>) {
            items.clear()
            items.addAll(newItems)
        }

        override fun getItemViewType(position: Int): Int = when {
            items[position].packageName == GLANCE_PREFIX -> VIEW_TYPE_GLANCE
            items[position].packageName.startsWith(WIDGET_PREFIX) -> VIEW_TYPE_WIDGET_ITEM
            else -> VIEW_TYPE_APP_ITEM
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            if (viewType == VIEW_TYPE_GLANCE) {
                val item = FrameLayout(this@LauncherActivity).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    tag = GLANCE_PREFIX
                }
                return GlanceViewHolder(item)
            }
            if (viewType == VIEW_TYPE_WIDGET_ITEM) {
                val item = FrameLayout(this@LauncherActivity).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                return WidgetViewHolder(item)
            }
            val item = createAppItem()
            val rowHeightDp = if (ResponsiveLayout.isTablet(this@LauncherActivity)) {
                ResponsiveLayout.gridRowHeightDp(this@LauncherActivity)
            } else {
                106f
            }
            item.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(rowHeightDp)
            )
            return AppViewHolder(item)
        }

        inner class GlanceViewHolder(val item: FrameLayout) : RecyclerView.ViewHolder(item)

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            if (holder is GlanceViewHolder) {
                holder.item.removeAllViews()
                holder.item.addView(buildGlanceRow())
                return
            }
            if (holder is WidgetViewHolder) {
                bindWidgetHolder(holder, items[position])
                return
            }
            val appHolder = holder as AppViewHolder
            // Recycled holders keep the row height of the orientation they
            // were created in; re-apply it on every bind so the five iPad
            // rows redistribute after a rotation.
            val rowHeightDp = if (ResponsiveLayout.isTablet(this@LauncherActivity)) {
                ResponsiveLayout.gridRowHeightDp(this@LauncherActivity)
            } else {
                106f
            }
            appHolder.item.layoutParams?.height = dpToPx(rowHeightDp)
            if (position < items.size) bindItem(appHolder.item, items[position])
        }

        private fun bindWidgetHolder(holder: WidgetViewHolder, item: AppInfo) {
            val widgetId = item.packageName.removePrefix(WIDGET_PREFIX).toIntOrNull()
                ?: return
            val entry = widgetLayoutRepository.entries()
                .firstOrNull { it.id == widgetId } ?: return
            holder.item.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(entry.heightDp.toFloat())
            )
            holder.item.removeAllViews()
            val widthDp = ((resources.displayMetrics.widthPixels - dpToPx(24f)) /
                resources.displayMetrics.density).toInt().coerceAtLeast(120)
            holder.item.addView(
                buildWidgetCard(entry, widthDp),
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        override fun getItemCount(): Int = items.size
    }

    private inner class SuggestionsAdapter : RecyclerView.Adapter<SuggestionsAdapter.SuggestionViewHolder>() {
        private val items = mutableListOf<AppInfo>()

        inner class SuggestionViewHolder(val item: FrameLayout) : RecyclerView.ViewHolder(item)

        fun setItems(newItems: List<AppInfo>) {
            items.clear()
            items.addAll(newItems)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SuggestionViewHolder {
            val item = createAppItem()
            val cellWidthDp = if (ResponsiveLayout.isTablet(this@LauncherActivity)) {
                ResponsiveLayout.iconSizeDp(this@LauncherActivity, iconScale) + 16f
            } else {
                76f
            }
            item.layoutParams = RecyclerView.LayoutParams(
                dpToPx(cellWidthDp),
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            return SuggestionViewHolder(item)
        }

        override fun onBindViewHolder(holder: SuggestionViewHolder, position: Int) {
            if (position < items.size) bindItem(holder.item, items[position])
        }

        override fun getItemCount(): Int = items.size
    }
}
