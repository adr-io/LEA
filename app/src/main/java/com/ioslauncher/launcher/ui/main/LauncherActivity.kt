package com.ioslauncher.launcher.ui.main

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
import android.graphics.BitmapFactory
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
import androidx.activity.BackEventCompat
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
import com.ioslauncher.launcher.data.HiddenAppsRepository
import com.ioslauncher.launcher.ui.view.GlassSheen
import com.ioslauncher.launcher.ui.view.GlassSheenView
import com.ioslauncher.launcher.ui.view.SquircleIconDrawable
import com.ioslauncher.launcher.data.FolderInfo
import com.ioslauncher.launcher.data.LayoutRepository
import com.ioslauncher.launcher.data.SavedFolder
import com.ioslauncher.launcher.data.SavedLayout
import com.ioslauncher.launcher.service.NotificationBadgeStore
import com.ioslauncher.launcher.ui.settings.SettingsActivity

import com.ioslauncher.launcher.util.ExtensionsKt.dpToPx
import com.ioslauncher.launcher.util.ExtensionsKt.dpToPxF
import com.ioslauncher.launcher.util.GlassUi
import com.ioslauncher.launcher.util.HomeReorder
import com.ioslauncher.launcher.util.LeaFrostGlass
import com.ioslauncher.launcher.util.LeaGlass
import com.ioslauncher.launcher.util.LeaGlassBackdrop
import com.ioslauncher.launcher.util.LeaMaterial
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
import com.ioslauncher.launcher.util.ResponsiveLayout
import com.ioslauncher.launcher.util.HapticFeedback
import com.ioslauncher.launcher.util.ImageUtils
import com.ioslauncher.launcher.util.Motion
import com.ioslauncher.launcher.util.PullSearch
import com.ioslauncher.launcher.ui.view.HomeGridLayout
import com.ioslauncher.launcher.widget.BuiltinWidget
import com.ioslauncher.launcher.widget.BuiltinWidgetFactory
import com.ioslauncher.launcher.widget.HomeGridPacker
import com.ioslauncher.launcher.widget.HomeWidget
import com.ioslauncher.launcher.widget.HomeWidgetRepository
import com.ioslauncher.launcher.widget.WidgetHost
import com.ioslauncher.launcher.widget.WidgetLayoutRepository
import com.ioslauncher.launcher.widget.WidgetSize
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
    private lateinit var homeWidgetRepository: HomeWidgetRepository
    private lateinit var builtinWidgetFactory: BuiltinWidgetFactory
    private lateinit var customIconRepository: CustomIconRepository
    private lateinit var hiddenAppsRepository: HiddenAppsRepository
    private lateinit var prefs: SharedPreferences

    private var viewPager: ViewPager2? = null
    private var pagerAdapter: LauncherPagerAdapter? = null
    private var dockLayout: LinearLayout? = null
    private var pageIndicator: LinearLayout? = null
    private var searchPill: View? = null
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
    private var dockStyle = DOCK_STYLE_GLASS
    private var animationScale = 1f
    private var animationsEnabled = true
    private var reducedMotion = false
    private var wallpaperSource: Bitmap? = null
    private var wallpaperBlurred: Bitmap? = null
    private var wallpaperBlurRadius = -1
    private var loadedWallpaperUri: String? = null
    private var loadedSystemWallpaperId: Int = -1
    private var isLayoutLocked = false
    private var showSearchBar = true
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
    private var systemBarBottom = 0
    private var lastLaunchedPackage: String? = null
    private var dragShadow: ImageView? = null

    private val widgetPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        pagerAdapter?.notifyDataSetChanged()
    }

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
    private var folderAnchor: Rect? = null
    private var lastHapticPage = -1
    private var pullStartX = 0f
    private var pullStartY = 0f
    private var pullLastY = 0f
    private var pullLastTime = 0L
    private var pullVelocityY = 0f
    private var pullingSearch = false

    private lateinit var packageReceiver: BroadcastReceiver

    private val iconsPerPage: Int
        get() = gridColumns * gridRows

    private companion object {
        const val REQUEST_PICK_WIDGET = 201
        const val REQUEST_BIND_WIDGET = 202
        const val REQUEST_CONFIGURE_WIDGET = 203
        const val FOLDER_PREFIX = "__folder__:"
        const val WIDGET_PREFIX = "__widget__:"
        const val HOME_WIDGET_PREFIX = "__home_widget__:"
        const val PREF_WALLPAPER = "wallpaper_uri"
        const val PREFS_RECENTS = "recent_packages"
        const val TAG = "LauncherActivity"
        const val DOCK_STYLE_SHELF = "shelf"
        const val DOCK_STYLE_GLASS = "glass"
        const val DOCK_STYLE_CLASSIC = "classic"
        const val SHEEN_TAG = "glass_sheen"
        const val TYPE_WIDGET = 0
        const val TYPE_APPS = 1
        const val VIEW_TYPE_APP_ITEM = 2
        const val VIEW_TYPE_WIDGET_ITEM = 3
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
        homeWidgetRepository = HomeWidgetRepository(this)
        builtinWidgetFactory = BuiltinWidgetFactory(this)
        migrateLegacyWidgets()
        customIconRepository = CustomIconRepository(this)
        hiddenAppsRepository = HiddenAppsRepository(this)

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
        dockStyle = when (prefs.getString("dock_style", DOCK_STYLE_GLASS)) {
            DOCK_STYLE_SHELF -> DOCK_STYLE_SHELF
            DOCK_STYLE_CLASSIC -> DOCK_STYLE_CLASSIC
            else -> DOCK_STYLE_GLASS
        }
        animationScale = when (prefs.getString("animation_speed", "normal")) {
            "slow" -> 1.35f
            "fast" -> 0.65f
            "off" -> 0f
            else -> 1f
        }
        reducedMotion = Motion.systemReduced(this) || animationScale <= 0f
        animationsEnabled = !reducedMotion
        isLayoutLocked = prefs.getBoolean("layout_lock", false)
        showSearchBar = prefs.getBoolean("show_search_bar", true)
        showNotificationBadges = prefs.getBoolean("notification_badges", true)
        showNotificationCount = prefs.getBoolean("notification_count", true)
        appliedIconPack = prefs.getString("icon_pack", "lea") ?: "lea"
        // Icon treatment is derived, not chosen: Legacy pack draws plain,
        // Material U theme uses flat Material U icons, Liquid Glass theme
        // the glass rim.
        appliedIconStyle = when {
            prefs.getString("icon_pack", "lea") == "legacy" ->
                SquircleIconDrawable.STYLE_PLAIN
            appliedTheme == LauncherThemeId.MATERIAL ->
                SquircleIconDrawable.STYLE_MATERIAL
            else -> SquircleIconDrawable.STYLE_GLASS
        }
        appliedTint = LauncherTheme.materialIconTint(this)
    }

    private fun animDuration(base: Long): Long =
        Motion.duration(base, animationScale, reducedMotion)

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

    private fun readSystemWallpaperBitmap(): Bitmap? {
        // No media permission is needed for the system wallpaper itself, and
        // it is the only backdrop the liquid-glass surfaces can sample. Skip
        // it and their capture stays empty, which rendered the dock opaque
        // (Galaxy Pixel 7a).
        // Prefer the cropped wallpaper file: the live drawable may be a dark
        // fallback image on some devices.
        try {
            val pfd = WallpaperManager.getInstance(this)
                .getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
            if (pfd != null) {
                val file = BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                if (file != null && !file.isRecycled) {
                    pfd.close()
                    val metrics = resources.displayMetrics
                    val width = metrics.widthPixels.coerceAtLeast(1)
                    val height = metrics.heightPixels.coerceAtLeast(1)
                    val cropped = ImageUtils.centerCrop(file, width, height)
                    if (file != cropped) file.recycle()
                    Log.i(TAG, "System wallpaper loaded from file ${cropped.width}x${cropped.height}")
                    return cropped
                }
                pfd.close()
            } else {
                Log.i(TAG, "getWallpaperFile returned null")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read wallpaper file", e)
        }
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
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
        LeaGlassBackdrop.update(bitmap)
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
        (findViewById<View>(R.id.dock_platter) as? com.ioslauncher.launcher.ui.view.DockLiquidGlassView)?.invalidateLens()
        dockLayout?.invalidate()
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
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            var sample = 1
            while (options.outWidth / sample > metrics.widthPixels * 2 ||
                options.outHeight / sample > metrics.heightPixels * 2
            ) {
                sample *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            } ?: return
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
        searchPill = findViewById(R.id.search_pill)
        folderOverlay = findViewById(R.id.folder_overlay)
        searchPill?.setOnClickListener { openSearch() }

        val root = findViewById<View>(R.id.root_layout)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                .coerceAtLeast(bars.bottom)
            systemBarBottom = navBottom
            viewPager?.setPadding(0, bars.top, 0, 0)
            applyDockMetrics(navBottom)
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
            // Classic 1.6.0 dock: a flat, full-width frosted strip.
            // The Material U theme swaps in its dark M3 panel tint.
            GlassUi.prepare(
                this, 0f,
                tintColor = if (LauncherTheme.current(this@LauncherActivity) == LauncherThemeId.MATERIAL) {
                    LauncherTheme.palette(this@LauncherActivity).dockGlassTint
                } else {
                    0x52000000.toInt()
                }
            )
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

        applyDockChrome()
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
                    if (lastHapticPage != -1 && lastHapticPage != position) {
                        HapticFeedback.tick(this@LauncherActivity)
                    }
                    lastHapticPage = position
                    currentPage = position
                    updatePageIndicator()
                    updateSearchPillVisibility()
                }

                // No per-frame work while paging: the glare stays static
                // instead of gliding, which keeps page slides smooth on
                // weaker hardware (tablets) without changing the look.
            })
        }
        applyThemeChrome()
    }

    /**
     * Re-skins the always-visible chrome (dock shelf, folder scrim, edit
     * pills, page dots) for the active theme. Pages, widgets and sheets are
     * (re)built by refreshAll()/bind() and read the palette at creation
     * time, so a theme switch only needs this plus a refreshAll().
     */
    private fun applyThemeChrome() {
        val palette = LauncherTheme.palette(this)
        applyDockChrome()
        folderOverlay?.setBackgroundColor(palette.folderOverlay)
        findViewById<com.example.liquidglass.LiquidGlassView>(R.id.dock_background)?.let {
            GlassUi.prepare(
                it, 0f,
                tintColor = if (palette.theme == LauncherThemeId.MATERIAL) palette.dockGlassTint else 0x52000000.toInt()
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

    private fun glassDock(): Boolean =
        dockStyle == DOCK_STYLE_GLASS && LauncherTheme.current(this) != LauncherThemeId.MATERIAL

    private fun shelfDock(): Boolean =
        dockStyle == DOCK_STYLE_SHELF && LauncherTheme.current(this) != LauncherThemeId.MATERIAL

    private fun classicDock(): Boolean =
        dockStyle == DOCK_STYLE_CLASSIC && LauncherTheme.current(this) != LauncherThemeId.MATERIAL

    private fun applyDockChrome() {
        val material = LauncherTheme.current(this) == LauncherThemeId.MATERIAL
        val platter = findViewById<View>(R.id.dock_platter)
        val shelf = findViewById<View>(R.id.dock_shelf)
        val classicGlass = findViewById<View>(R.id.dock_background)
        val hairline = findViewById<View>(R.id.dock_hairline)
        classicGlass?.visibility = View.GONE
        hairline?.visibility = View.GONE
        platter?.visibility = View.GONE
        shelf?.visibility = View.GONE
        platter?.elevation = 0f
        dockLayout?.background = null
        dockLayout?.elevation = dpToPxF(12f)
        if (material) {
            dockLayout?.background = LeaMaterial.panel(this, 0xCC1C2736.toInt(), 0xCC10161F.toInt(), 0f)
        } else if (glassDock()) {
            platter?.visibility = View.VISIBLE
            platter?.background = null
            val iconDp = ResponsiveLayout.iconSizeDp(this, iconScale)
            val padDp = 8f
            val radiusDp = (iconDp * 0.2237f + padDp).coerceAtMost((iconDp + padDp * 2f) / 2f)
            (platter as? com.ioslauncher.launcher.ui.view.DockLiquidGlassView)?.apply {
                cornerRadiusPx = radiusDp * resources.displayMetrics.density
                setMotionEnabled(!reducedMotion)
                invalidateLens()
            }
            platter?.elevation = 0f
        } else if (classicDock()) {
            classicGlass?.visibility = View.VISIBLE
            hairline?.visibility = View.VISIBLE
            dockLayout?.background = LauncherTheme.dockBackground(this)
            dockLayout?.elevation = 0f
        } else {
            shelf?.visibility = View.VISIBLE
            shelf?.background = com.ioslauncher.launcher.ui.view.DockShelfDrawable(dockFloorHeightPx())
            shelf?.elevation = 0f
        }
        dockLayout?.clipChildren = false
        dockLayout?.clipToPadding = false
        (dockContainer as? ViewGroup)?.clipChildren = false
        (dockContainer as? ViewGroup)?.clipToPadding = false
        (dockContainer as? ViewGroup)?.clipToOutline = false
    }

    private fun dockIconSizePx(): Int =
        dpToPx(ResponsiveLayout.iconSizeDp(this, iconScale).coerceAtLeast(44f))

    private fun dockFloorHeightPx(): Int {
        val icon = dockIconSizePx()
        val reflection = (icon * 0.40f).toInt()
        return (icon * 0.32f).toInt() + reflection + dpToPx(18f)
    }

    private fun dockShelfHeightPx(navBottom: Int = systemBarBottom): Int {
        val icon = dockIconSizePx()
        if (glassDock()) return dpToPx(8f) + icon + dpToPx(8f)
        if (classicDock()) {
            return dpToPx(96f).coerceAtLeast(icon + dpToPx(32f)) + navBottom
        }
        val reflection = (icon * 0.40f).toInt()
        return dpToPx(10f) + icon + reflection + dpToPx(12f)
    }

    private fun dockBottomGapPx(navBottom: Int = systemBarBottom): Int {
        return if (classicDock()) 0 else navBottom.coerceAtLeast(dpToPx(10f))
    }

    private fun homeContentBottomPaddingPx(navBottom: Int = systemBarBottom): Int {
        val shelf = dockShelfHeightPx(navBottom)
        val gap = dockBottomGapPx(navBottom)
        // Search pill is 28dp tall and sits 28dp above the shelf.
        return shelf + gap + dpToPx(68f)
    }

    private fun applyDockMetrics(navBottom: Int = systemBarBottom) {
        val shelf = dockShelfHeightPx(navBottom)
        val gap = dockBottomGapPx(navBottom)
        dockContainer?.let { dock ->
            (dock.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = gap
                val inset = if (glassDock()) dpToPx(12f) else 0
                params.marginStart = inset
                params.marginEnd = inset
                dock.layoutParams = params
            }
        }
        findViewById<View>(R.id.dock_background)?.let { glass ->
            glass.layoutParams = glass.layoutParams.apply { height = shelf }
        }
        findViewById<View>(R.id.dock_platter)?.let { platter ->
            platter.layoutParams = platter.layoutParams.apply {
                height = if (glassDock()) shelf + dpToPx(10f) else shelf
            }
        }
        findViewById<View>(R.id.dock_shelf)?.let { shelfView ->
            shelfView.layoutParams = shelfView.layoutParams.apply { height = dockFloorHeightPx() }
            (shelfView.background as? com.ioslauncher.launcher.ui.view.DockShelfDrawable)?.floorHeightPx =
                dockFloorHeightPx()
        }
        dockLayout?.let { layout ->
            layout.layoutParams = (layout.layoutParams as? FrameLayout.LayoutParams)?.apply {
                height = shelf
                // The glass platter is taller so its shadow can sit under the
                // pill. Keep the icons inside that pill instead of letting
                // them drop through the bottom edge.
                bottomMargin = if (glassDock()) dpToPx(10f) else 0
                gravity = Gravity.BOTTOM
            } ?: layout.layoutParams.apply { height = shelf }
            val sidePad = when {
                glassDock() -> 10f
                classicDock() -> 8f
                else -> 10f
            }
            val side = ResponsiveLayout.centeredSidePaddingPx(this, 480, sidePad)
            val top = when {
                glassDock() -> dpToPx(8f)
                classicDock() -> 0
                else -> dpToPx(10f)
            }
            val bottom = when {
                glassDock() -> dpToPx(8f)
                classicDock() -> navBottom
                else -> 0
            }
            layout.setPadding(side, top, side, bottom)
            layout.gravity = if (classicDock() || glassDock()) {
                Gravity.CENTER_VERTICAL
            } else {
                Gravity.BOTTOM
            }
            layout.clipChildren = false
            layout.clipToPadding = false
        }
        pageIndicator?.let { indicator ->
            (indicator.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = shelf + gap + dpToPx(10f)
                indicator.layoutParams = params
            }
        }
        searchPill?.let { pill ->
            (pill.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = shelf + gap + dpToPx(28f)
                pill.layoutParams = params
            }
        }
        val pageBottom = homeContentBottomPaddingPx(navBottom)
        viewPager?.let { pager ->
            val recycler = pager.getChildAt(0) as? RecyclerView
            recycler?.let { host ->
                for (i in 0 until host.childCount) {
                    val page = host.getChildAt(i) ?: continue
                    page.findViewById<View>(R.id.apps_grid)?.let { grid ->
                        grid.setPadding(grid.paddingLeft, grid.paddingTop, grid.paddingRight, pageBottom)
                    }
                    page.findViewById<View>(R.id.widget_page_scroll)?.let { widgets ->
                        widgets.setPadding(widgets.paddingLeft, widgets.paddingTop, widgets.paddingRight, pageBottom)
                    }
                }
            }
        }
        editModeBar?.let { bar ->
            (bar.layoutParams as? FrameLayout.LayoutParams)?.let { params ->
                params.bottomMargin = shelf + gap + dpToPx(48f)
                bar.layoutParams = params
            }
        }
    }

    fun applyNavigationInsetForScreenshot(bottomPx: Int) {
        applyDockMetrics(bottomPx)
        findViewById<View>(R.id.root_layout)?.requestLayout()
    }

    fun applyDockStyleForScreenshot(style: String) {
        dockStyle = when (style) {
            DOCK_STYLE_SHELF -> DOCK_STYLE_SHELF
            DOCK_STYLE_CLASSIC -> DOCK_STYLE_CLASSIC
            else -> DOCK_STYLE_GLASS
        }
        applyDockChrome()
        applyDockMetrics()
        updateDock()
        findViewById<View>(R.id.root_layout)?.requestLayout()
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

    /**
     * Pull down on an app page to open Spotlight-style search.
     * Horizontal page swipes stay with ViewPager2.
     */
    private fun handlePullSearch(event: MotionEvent): Boolean {
        if (!showSearchBar || isEditMode || isFolderOpen || sheetVisible() || currentPage == 0) {
            if (pullingSearch) cancelPullSearch()
            return false
        }
        val grid = currentGrid()
        if (grid != null && grid.canScrollVertically(-1)) {
            if (pullingSearch) cancelPullSearch()
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pullStartX = event.rawX
                pullStartY = event.rawY
                pullLastY = event.rawY
                pullLastTime = event.eventTime
                pullVelocityY = 0f
                pullingSearch = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - pullStartX
                val dy = event.rawY - pullStartY
                val dt = (event.eventTime - pullLastTime).coerceAtLeast(1L)
                pullVelocityY = (event.rawY - pullLastY) / dt * 1000f
                pullLastY = event.rawY
                pullLastTime = event.eventTime
                if (!pullingSearch && PullSearch.shouldStart(dx, dy, dpToPx(18f).toFloat())) {
                    pullingSearch = true
                    currentGrid()?.let { grid ->
                        grid.parent?.requestDisallowInterceptTouchEvent(true)
                        (grid.getTag(R.id.edit_hold) as? EditHold)?.onCancel?.invoke()
                        grid.setTag(R.id.edit_hold, null)
                        for (i in 0 until grid.childCount) pressIcon(grid.getChildAt(i), pressed = false)
                    }
                }
                if (pullingSearch) {
                    applyPullSearchProgress(PullSearch.progress(dy, dpToPx(140f).toFloat()))
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (pullingSearch) {
                    val dy = event.rawY - pullStartY
                    val commit = event.actionMasked == MotionEvent.ACTION_UP &&
                        PullSearch.shouldCommit(
                            dy,
                            pullVelocityY,
                            dpToPx(88f).toFloat(),
                            dpToPx(900f).toFloat()
                        )
                    pullingSearch = false
                    if (commit) {
                        resetPullSearchVisuals()
                        openSearch()
                    } else {
                        cancelPullSearch()
                    }
                    return true
                }
            }
        }
        return pullingSearch
    }

    private fun applyPullSearchProgress(progress: Float) {
        val pager = viewPager ?: return
        pager.translationY = dpToPxF(36f) * progress
        pager.alpha = 1f - 0.28f * progress
        searchPill?.alpha = 1f - progress
        dockContainer?.alpha = 1f - 0.2f * progress
    }

    private fun resetPullSearchVisuals() {
        viewPager?.translationY = 0f
        viewPager?.alpha = 1f
        searchPill?.alpha = 1f
        dockContainer?.alpha = 1f
    }

    private fun cancelPullSearch() {
        pullingSearch = false
        val pager = viewPager
        if (pager != null && animationsEnabled) {
            pager.animate().translationY(0f).alpha(1f).setDuration(animDuration(180)).start()
            searchPill?.animate()?.alpha(1f)?.setDuration(animDuration(180))?.start()
            dockContainer?.animate()?.alpha(1f)?.setDuration(animDuration(180))?.start()
        } else {
            resetPullSearchVisuals()
        }
    }

    private fun setupBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackStarted(backEvent: BackEventCompat) {
                previewBack(backEvent.progress)
            }

            override fun handleOnBackProgressed(backEvent: BackEventCompat) {
                previewBack(backEvent.progress)
            }

            override fun handleOnBackCancelled() {
                previewBack(0f)
            }

            override fun handleOnBackPressed() {
                previewBack(0f)
                when {
                    sheetVisible() -> hideSheet()
                    isFolderOpen -> closeFolder()
                    isEditMode -> exitEditMode()
                    // Home stays put; back never leaves the launcher.
                    else -> Unit
                }
            }
        })
    }

    private fun previewBack(progress: Float) {
        if (!animationsEnabled) return
        val amount = progress.coerceIn(0f, 1f)
        when {
            sheetVisible() -> {
                val sheet = findViewById<FrameLayout>(R.id.sheet_overlay)?.getChildAt(0)
                sheet?.translationY = dpToPxF(72f) * amount
                sheet?.scaleX = 1f - 0.04f * amount
                sheet?.scaleY = 1f - 0.04f * amount
                findViewById<View>(R.id.sheet_overlay)?.alpha = 1f - 0.35f * amount
            }
            isFolderOpen -> {
                folderCard?.scaleX = 1f - 0.08f * amount
                folderCard?.scaleY = 1f - 0.08f * amount
                folderOverlay?.alpha = 1f - 0.25f * amount
            }
            isEditMode -> editModeBar?.alpha = 1f - 0.4f * amount
        }
    }

    private fun closeTransientUi() {
        if (sheetVisible()) hideSheet()
        if (isFolderOpen) closeFolder()
        if (isEditMode) exitEditMode()
        previewBack(0f)
    }

    private fun landLastLaunchedIcon() {
        val packageName = lastLaunchedPackage ?: return
        lastLaunchedPackage = null
        val view = findOnScreenAppView(packageName) ?: return
        val icon = view.findViewById<View>(R.id.icon_box) ?: view
        if (!animationsEnabled) return
        icon.scaleX = 0.86f
        icon.scaleY = 0.86f
        Motion.springScale(icon, 1f, reduced = reducedMotion)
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

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
    }

    override fun onStop() {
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
        val previousDock = dockStyle
        val previousAnimations = animationsEnabled
        val previousReduced = reducedMotion
        val previousSearch = showSearchBar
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
            previousIcon != iconScale || previousDock != dockStyle ||
            previousAnimations != animationsEnabled || previousReduced != reducedMotion ||
            previousSearch != showSearchBar ||
            previousDots != showNotificationBadges || previousCount != showNotificationCount
        ) {
            if (previousIcon != iconScale || previousDock != dockStyle) {
                applyDockChrome()
                applyDockMetrics()
            }
            refreshAll()
        }
        loadSystemWallpaper()
        appRepository.loadApps()
        landLastLaunchedIcon()
        (findViewById<View>(R.id.dock_platter) as? com.ioslauncher.launcher.ui.view.DockLiquidGlassView)?.let { glass ->
            glass.setMotionEnabled(!reducedMotion && glassDock())
            if (glassDock()) glass.settleIn()
        }
    }

    override fun onPause() {
        (findViewById<View>(R.id.dock_platter) as? com.ioslauncher.launcher.ui.view.DockLiquidGlassView)
            ?.setMotionEnabled(false)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            closeTransientUi()
        }
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Tablets rotate in place (handled config changes): recompute the
        // grid for the new size and rebuild the pages. Open sheets were
        // padded for the old width, so dismiss them instead of leaving a
        // stale layout behind.
        if (sheetVisible()) hideSheet()
        LeaMaterial.clearShadowCache()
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
        val byPackage = apps.associateBy { it.packageName }
        val saved = layoutRepository.loadLayout()

        allApps.clear()
        dockApps.clear()
        folders.clear()
        folderItemCache.clear()

        if (saved == null) {
            allApps.addAll(apps)
            buildDefaultDock()
            return
        }

        val used = mutableSetOf<String>()

        saved.dock.forEach { pkg ->
            byPackage[pkg]?.let {
                if (used.add(pkg)) dockApps.add(it)
            }
        }

        saved.appOrder.forEach { pkg ->
            byPackage[pkg]?.let {
                if (used.add(pkg)) allApps.add(it)
            }
        }

        // Reserve the apps that belong to groups before adding leftovers, so a
        // grouped app is never shown twice (once in the grid and once in a group).
        saved.folders.forEach { savedFolder ->
            val folderApps = savedFolder.apps
                .mapNotNull { byPackage[it] }
                .filter { used.add(it.packageName) }
                .toMutableList()
            if (folderApps.size >= 2) {
                folders.add(FolderInfo(savedFolder.id, savedFolder.name, folderApps))
            } else {
                allApps.addAll(folderApps)
            }
        }

        apps.forEach { app ->
            if (used.add(app.packageName)) allApps.add(app)
        }

        val folderPackages = folders.flatMap { it.apps }.map { it.packageName }.toSet()
        allApps.removeAll { it.packageName in folderPackages }

        if (dockApps.isEmpty()) buildDefaultDock()
    }

    private fun mergeApps(apps: List<AppInfo>) {
        val fresh = apps.associateBy { it.packageName }
        val dockPackages = dockApps.map { it.packageName }.toSet()
        val newOrder = allApps
            .filter { it.packageName !in dockPackages }
            .mapNotNull { fresh[it.packageName] }
            .toMutableList()
        apps.forEach { app ->
            if (app.packageName !in dockPackages &&
                newOrder.none { it.packageName == app.packageName }
            ) {
                newOrder.add(app)
            }
        }

        // Refresh dock and folder entries with the freshly loaded AppInfos;
        // keeping the old objects left their icons in the previous style
        // (theme/icon-style switch) until the next cold start.
        for (i in dockApps.indices) {
            fresh[dockApps[i].packageName]?.let { dockApps[i] = it }
        }
        folders.forEach { folder ->
            for (i in folder.apps.indices) {
                fresh[folder.apps[i].packageName]?.let { folder.apps[i] = it }
            }
            folder.apps.removeAll { fresh[it.packageName] == null }
        }
        val dissolved = folders.filter { it.apps.size < 2 }
        folders.removeAll(dissolved)
        dissolved.forEach { folder -> newOrder.addAll(folder.apps) }

        dockApps.removeAll { fresh[it.packageName] == null }

        val folderPackages = folders.flatMap { it.apps }.map { it.packageName }.toSet()
        val dockPackagesNow = dockApps.map { it.packageName }.toSet()
        allApps.clear()
        allApps.addAll(newOrder.filter {
            it.packageName !in folderPackages && it.packageName !in dockPackagesNow
        })

        if (dockApps.isEmpty()) buildDefaultDock()
        folderItemCache.clear()
    }

    private fun buildDefaultDock() {
        val preferred = listOf(
            "dialer", "phone", "messaging", "messages", "mms",
            "chrome", "browser", "vanadium", "firefox", "camera", "gallery"
        )
        val chosen = mutableListOf<AppInfo>()
        preferred.forEach { token ->
            if (chosen.size >= 4) return@forEach
            allApps.firstOrNull { app ->
                chosen.none { it.packageName == app.packageName } &&
                    app.packageName.lowercase(Locale.getDefault()).contains(token)
            }?.let { chosen.add(it) }
        }
        allApps.forEach { app ->
            if (chosen.size < 4 && chosen.none { it.packageName == app.packageName }) {
                chosen.add(app)
            }
        }
        dockApps.addAll(chosen)
        allApps.removeAll { app -> chosen.any { it.packageName == app.packageName } }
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
        items.addAll(allApps)
        folders.forEach { items.add(folderToItem(it)) }
        return items
    }

    private fun placedWidgets(): List<HomeWidget> =
        homeWidgetRepository.widgets().filter { it.page >= 0 }

    private fun packedPages(): List<com.ioslauncher.launcher.widget.PackedPage> {
        val apps = homeItems()
        val widgets = placedWidgets()
        val pages = HomeGridPacker.pageCount(gridColumns, gridRows, widgets, apps.size)
        val result = mutableListOf<com.ioslauncher.launcher.widget.PackedPage>()
        var offset = 0
        for (page in 0 until pages) {
            val keys = apps.drop(offset).map { it.packageName }
            val packed = HomeGridPacker.packPage(
                gridColumns,
                gridRows,
                widgets.filter { it.page == page },
                keys
            )
            result += packed
            offset += packed.consumedApps
        }
        return result
    }

    /** Grid slots an item occupies: widgets span the full row. */
    private fun itemCost(item: AppInfo): Int =
        if (item.packageName.startsWith(WIDGET_PREFIX)) gridColumns else 1

    /** Splits [items] into pages of at most [iconsPerPage] grid slots. */
    private fun pageRanges(items: List<AppInfo>): List<Pair<Int, Int>> {
        if (items.isEmpty()) return listOf(0 to 0)
        val ranges = mutableListOf<Pair<Int, Int>>()
        var start = 0
        var cost = 0
        for (i in items.indices) {
            val itemSlots = itemCost(items[i])
            if (cost + itemSlots > iconsPerPage && i > start) {
                ranges.add(start to i)
                start = i
                cost = 0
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
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        val tileStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x40FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = dpToPx(1f).toFloat().coerceAtLeast(1f)
        }
        val tile = RectF(0f, 0f, size.toFloat(), size.toFloat())
        canvas.drawRoundRect(tile, radius, radius, tilePaint)
        canvas.drawRoundRect(tile, radius, radius, tileStroke)

        val count = folder.apps.size.coerceAtMost(4)
        val columns = 2
        val inner = size * 0.10f
        val gap = size * 0.035f
        val cell = (size - 2 * inner - gap) / columns
        val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1FFFFFFF }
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
        val appPages = packedPages().size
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
            val active = i == currentPage
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    dpToPx(if (active) 16f else 7f),
                    dpToPx(7f)
                ).apply {
                    marginStart = dpToPx(4f)
                    marginEnd = dpToPx(4f)
                }
                background = LauncherTheme.dotBackground(this@LauncherActivity, active)
                alpha = if (active) 1f else 0.7f
            }
            indicator.addView(dot)
        }
        updateSearchPillVisibility()
    }

    private fun updateSearchPillVisibility() {
        val pill = searchPill ?: return
        val show = showSearchBar && currentPage > 0 && !isEditMode && !isFolderOpen && !sheetVisible()
        pill.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun updateDock() {
        val dock = dockLayout ?: return
        applyDockMetrics()
        // Tablets: cluster the four icons in the middle (max ~480dp) like
        // the iPad dock instead of spreading them across the full width.
        // Phones keep the classic edge-to-edge distribution.
        val side = ResponsiveLayout.centeredSidePaddingPx(this, 480, if (glassDock()) 10f else 8f)
        dock.setPadding(side, dock.paddingTop, side, dock.paddingBottom)
        dock.removeAllViews()
        val recent = recentApps().map { it.packageName }.toSet()
        dockApps.forEach { app ->
            val item = createDockItem()
            bindItem(item, app, compact = true)
            if (shelfDock()) {
                addDockContactShadow(item)
                addDockReflection(item)
            }
            if (app.packageName in recent) addDockRunningDot(item)
            dock.addView(item)
        }
    }

    private fun addDockContactShadow(item: FrameLayout) {
        val icon = item.findViewById<View>(R.id.icon_box) ?: return
        if (item.findViewWithTag<View>("dock_contact") != null) return
        val size = icon.layoutParams?.width?.takeIf { it > 0 }
            ?: icon.width.takeIf { it > 0 }
            ?: dpToPx(64f)
        val reflectionH = (size * 0.40f).toInt()
        val shadowH = dpToPx(22f)
        val contactFromBottom = reflectionH + dpToPx(2f)
        val shadow = View(this).apply {
            tag = "dock_contact"
            background = com.ioslauncher.launcher.ui.view.DockContactShadowDrawable()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        // Wider than the icon so the oval peeks out on both sides of the
        // contact line instead of hiding entirely under the icon and reflection.
        item.addView(
            shadow,
            0,
            FrameLayout.LayoutParams((size * 1.24f).toInt(), shadowH).apply {
                gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                bottomMargin = (contactFromBottom - shadowH / 2).coerceAtLeast(0)
            }
        )
    }

    private fun addDockReflection(item: FrameLayout) {
        val icon = item.findViewById<ImageView>(R.id.app_icon) ?: return
        val attach = {
            val drawable = icon.drawable
            if (drawable != null && item.findViewWithTag<View>("dock_reflection") == null) {
                val size = icon.width.takeIf { it > 0 }
                    ?: item.findViewById<View>(R.id.icon_box)?.layoutParams?.width
                    ?: dpToPx(64f)
                val reflectionH = (size * 0.40f).toInt().coerceAtLeast(dpToPx(18f))
                val reflection = com.ioslauncher.launcher.ui.view.DockReflectionView(this).apply {
                    tag = "dock_reflection"
                    this.icon = drawable.constantState?.newDrawable()?.mutate() ?: drawable
                    iconHeightPx = size
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }
                item.addView(
                    reflection,
                    FrameLayout.LayoutParams(size, reflectionH).apply {
                        gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                        bottomMargin = dpToPx(10f)
                    }
                )
            }
        }
        if (icon.drawable != null && (icon.width > 0 || item.isLaidOut)) attach() else item.post { attach() }
    }

    private fun addDockRunningDot(item: FrameLayout) {
        val dot = View(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (shelfDock()) 0xF7FFFFFF.toInt() else 0xF2FFFFFF.toInt())
                setStroke(dpToPx(0.6f).coerceAtLeast(1), if (shelfDock()) 0x99FFFFFF.toInt() else 0x66FFFFFF)
            }
            elevation = dpToPxF(if (shelfDock()) 4f else 2f)
            if (shelfDock()) {
                outlineAmbientShadowColor = 0xCCFFFFFF.toInt()
                outlineSpotShadowColor = 0xE6FFFFFF.toInt()
            }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        item.addView(
            dot,
            FrameLayout.LayoutParams(dpToPx(5f), dpToPx(5f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                bottomMargin = dpToPx(2f)
            }
        )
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

        val iconSize = ResponsiveLayout.iconSizeDp(this@LauncherActivity, iconScale)
            .toInt().coerceAtLeast(40)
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
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundResource(R.drawable.notification_badge_bg)
            visibility = View.GONE
            typeface = Typeface.create("sans-serif-bold", Typeface.NORMAL)
        }

        val uninstall = TextView(this).apply {
            id = R.id.uninstall_badge
            layoutParams = FrameLayout.LayoutParams(dpToPx(21f), dpToPx(21f)).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = dpToPx(-4f)
                rightMargin = dpToPx(-4f)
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
            setTextColor(0xFFFFFFFF.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            setPadding(dpToPx(2f), 0, dpToPx(2f), 0)
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setShadowLayer(8f, 0f, 1.5f, 0xE6000000.toInt())
        }
        // Long app names ("Microsoft 365 (Office)", "ESET Password Manager")
        // used to be cut off on narrow screens. Shrink the text slightly
        // instead, like iOS does, before falling back to an ellipsis.
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            label, 8, 12, 1, TypedValue.COMPLEX_UNIT_SP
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
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }

        val iconSize = ResponsiveLayout.iconSizeDp(this@LauncherActivity, iconScale)
            .toInt().coerceAtLeast(44)
        val iconBox = FrameLayout(this).apply {
            id = R.id.icon_box
            clipChildren = false
            val reflectionH = if (shelfDock()) (dpToPx(iconSize.toFloat()) * 0.40f).toInt() else 0
            layoutParams = FrameLayout.LayoutParams(dpToPx(iconSize.toFloat()), dpToPx(iconSize.toFloat())).apply {
                gravity = if (shelfDock()) {
                    Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                } else {
                    Gravity.CENTER
                }
                bottomMargin = if (shelfDock()) reflectionH + dpToPx(2f) else 0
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
            setTextColor(0xFFFFFFFF.toInt())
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
                (view.getTag(R.id.edit_hold) as? EditHold)?.onCancel?.invoke()
                val x = event.rawX
                val y = event.rawY
                val runnable = Runnable { armed() }
                view.setTag(R.id.edit_hold, EditHold(x, y) { view.removeCallbacks(runnable) })
                view.postDelayed(runnable, editHoldTimeout)
            }
            MotionEvent.ACTION_MOVE -> {
                (view.getTag(R.id.edit_hold) as? EditHold)?.let { hold ->
                    val dx = event.rawX - hold.x
                    val dy = event.rawY - hold.y
                    if (dx * dx + dy * dy > editHoldSlopSq) hold.onCancel()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                (view.getTag(R.id.edit_hold) as? EditHold)?.onCancel?.invoke()
                view.setTag(R.id.edit_hold, null)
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
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    pressIcon(v, pressed = true)
                    notifyGlassPress(v, event, pressed = true)
                }
                MotionEvent.ACTION_MOVE -> notifyGlassPress(v, event, pressed = true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    pressIcon(v, pressed = false)
                    notifyGlassPress(v, event, pressed = false)
                }
            }
            feedEditHold(v, event, armed)
            false
        }
    }

    private fun restoreIconGestures(view: View, app: AppInfo) {
        val isFolder = app.packageName.startsWith(FOLDER_PREFIX)
        installEditHold(view) {
            if (isLayoutLocked) return@installEditHold
            if (isFolder) {
                HapticFeedback.medium(this)
                if (!isEditMode) enterEditMode(rebuild = true)
            } else {
                armIconHold(view, app)
            }
        }
        view.findViewById<View>(R.id.icon_box)?.apply {
            Motion.springScale(this, 1f, reduced = reducedMotion)
        }
    }

    private fun notifyGlassPress(view: View, event: MotionEvent, pressed: Boolean) {
        if (!glassDock()) return
        val glass = findViewById<com.ioslauncher.launcher.ui.view.DockLiquidGlassView>(R.id.dock_platter) ?: return
        if (glass.visibility != View.VISIBLE) return
        var node: View? = view
        var inDock = false
        while (node != null) {
            if (node === dockLayout) {
                inDock = true
                break
            }
            node = node.parent as? View
        }
        if (inDock) glass.pressAt(event.rawX, event.rawY, pressed)
    }

    /** iOS tap: the icon shrinks under the finger and springs back. */
    private fun pressIcon(view: View, pressed: Boolean) {
        if (isEditMode || draggedView === view) return
        val target = view.findViewById<View>(R.id.icon_box) ?: return
        Motion.springScale(
            target,
            if (pressed) 0.88f else 1f,
            stiffness = if (pressed) {
                androidx.dynamicanimation.animation.SpringForce.STIFFNESS_HIGH
            } else {
                androidx.dynamicanimation.animation.SpringForce.STIFFNESS_MEDIUM
            },
            damping = if (pressed) 0.86f else 0.62f,
            reduced = reducedMotion
        )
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
            if (isFolder) app.folderId?.let { openFolder(it, view) } else launchApp(app, view)
        }

        // A hold at the normal long-press duration (500 ms): long enough
        // not to fire on ordinary taps, short enough to feel immediate.
        // Lift without moving opens the iOS-style quick actions; moving
        // after the hold starts drag & drop.
        installEditHold(view) {
            if (isLayoutLocked) return@installEditHold
            if (isFolder) {
                HapticFeedback.medium(this)
                if (!isEditMode) enterEditMode(rebuild = true)
            } else {
                armIconHold(view, app)
            }
        }

        val showMinus = isEditMode && !isLayoutLocked && !isFolder && !app.isSystemApp
        uninstall?.visibility = if (showMinus) View.VISIBLE else View.GONE
        uninstall?.setOnClickListener {
            if (showMinus) uninstallApp(app)
        }

        if (isEditMode && animationsEnabled) startWiggle(view) else stopWiggle(view)
        view.findViewById<View>(R.id.icon_box)?.apply {
            scaleX = 1f
            scaleY = 1f
        }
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

    fun enterEditModeForScreenshot() {
        enterEditMode()
    }

    private fun enterEditMode(rebuild: Boolean = true) {
        if (isLayoutLocked || isEditMode) return
        isEditMode = true
        HapticFeedback.medium(this)
        showEditModeBar()
        updateSearchPillVisibility()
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
        updateSearchPillVisibility()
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
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    bottomMargin = dpToPx(182f)
                }
            }
            bar.addView(makePillButton(getString(R.string.done)) { exitEditMode() })
            bar.addView(makePillButton(getString(R.string.widget_add_short)) { showHomeWidgetPicker() }.apply {
                contentDescription = getString(R.string.add_widget)
            })
            bar.addView(makePillButton("⚙", round = true) {
                startActivity(Intent(this, SettingsActivity::class.java))
            }.apply { contentDescription = getString(R.string.settings_title) })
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
            minHeight = dpToPx(38f)
            if (round) {
                setPadding(dpToPx(14f), dpToPx(8f), dpToPx(14f), dpToPx(8f))
            } else {
                setPadding(dpToPx(18f), dpToPx(8f), dpToPx(18f), dpToPx(8f))
            }
            background = LeaFrostGlass.of(this@LauncherActivity, 18f)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dpToPx(8f) }
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> v.background = LeaFrostGlass.of(this@LauncherActivity, 18f)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.background = LeaFrostGlass.of(this@LauncherActivity, 18f)
                }
                false
            }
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
        overlay.alpha = 1f
        overlay.isClickable = true
        overlay.setBackgroundColor(0x66000000)
        overlay.setOnClickListener { hideSheet() }
        blurWallpaperForSheet(true)
        attachSheetDrag(content)
        // The sheet card would otherwise reveal the dock through its
        // translucent edges (and through the gap above "Cancel").
        setHomeChromeVisible(false)
        updateSearchPillVisibility()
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
            blurWallpaperForSheet(false)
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
                blurWallpaperForSheet(false)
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

    private fun blurWallpaperForSheet(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < 31) return
        val wallpaper = findViewById<View>(R.id.wallpaper) ?: return
        wallpaper.setRenderEffect(
            if (enabled) {
                android.graphics.RenderEffect.createBlurEffect(22f, 22f, android.graphics.Shader.TileMode.CLAMP)
            } else {
                null
            }
        )
    }

    /** Hides home-screen chrome that would show through or overlap a sheet. */
    private fun setHomeChromeVisible(visible: Boolean) {
        val state = if (visible) View.VISIBLE else View.INVISIBLE
        dockContainer?.visibility = state
        pageIndicator?.visibility = state
        if (!visible) searchPill?.visibility = View.INVISIBLE
        else updateSearchPillVisibility()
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
        setPadding(0, dpToPx(4f), 0, dpToPx(8f))
        addView(View(this@LauncherActivity).apply {
            background = LeaFrostGlass.of(this@LauncherActivity, 3f)
            layoutParams = LinearLayout.LayoutParams(dpToPx(42f), dpToPx(5f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dpToPx(8f)
                bottomMargin = dpToPx(6f)
            }
            contentDescription = getString(R.string.sheet_handle)
        })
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

    private fun sheetSection(label: String): TextView = TextView(this).apply {
        text = label
        textSize = 12f
        setTextColor(LauncherTheme.palette(this@LauncherActivity).textSecondary)
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        setPadding(dpToPx(18f), dpToPx(10f), dpToPx(18f), dpToPx(2f))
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
        val fieldHost = FrameLayout(this).apply {
            background = LeaFrostGlass.of(this@LauncherActivity, 18f)
            addView(
                inner,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                fieldHost,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(44f)
                )
            )
        }
        return row to field
    }

    private fun attachSheetDrag(content: View) {
        var downY = 0f
        var fromHandle = false
        content.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downY = event.rawY
                    fromHandle = event.y <= dpToPx(56f)
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = (event.rawY - downY).coerceAtLeast(0f)
                    if (fromHandle && dy > dpToPx(8f)) {
                        view.translationY = dy
                        true
                    } else false
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (fromHandle && view.translationY > dpToPx(96f)) hideSheet()
                    else if (view.translationY > 0f) {
                        view.animate().translationY(0f).setDuration(animDuration(160)).start()
                    }
                    fromHandle && view.translationY > 0f
                }
                else -> false
            }
        }
    }


    /**
     * After a hold, the icon lifts. A subsequent move starts drag & drop;
     * releasing without moving opens the quick-action sheet.
     */
    private fun armIconHold(view: View, app: AppInfo) {
        if (isLayoutLocked) return
        stopWiggle(view)
        draggedView = view
        draggedApp = app
        dragReferenceX = Float.NaN
        dragReferenceY = Float.NaN
        isDragging = false

        view.elevation = dpToPx(16f).toFloat()
        view.translationZ = dpToPx(16f).toFloat()
        Motion.springScale(
            view,
            1.12f,
            stiffness = androidx.dynamicanimation.animation.SpringForce.STIFFNESS_MEDIUM,
            damping = 0.72f,
            reduced = reducedMotion
        )
        view.setOnTouchListener { v, event -> handleDragTouch(v, event) }
        disallowParentIntercept(view)
        HapticFeedback.medium(this)
    }

    private fun startDrag(view: View, app: AppInfo) {
        if (!isEditMode) enterEditMode(rebuild = false)
        armIconHold(view, app)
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
                    if (!isEditMode) enterEditMode(rebuild = false)
                }
                if (isDragging) {
                    view.alpha = 0.28f
                    notifyGlassPress(view, event, pressed = true)
                    showDragShadow(view, event.rawX, event.rawY)
                    highlightDropTarget(event.rawX, event.rawY)
                    displaceNeighbours(event.rawX, event.rawY)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                notifyGlassPress(view, event, pressed = false)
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

    private fun showDragShadow(source: View, rawX: Float, rawY: Float) {
        val root = findViewById<FrameLayout>(R.id.root_layout) ?: return
        val icon = source.findViewById<ImageView>(R.id.app_icon)
        val drawable = icon?.drawable ?: return
        val shadow = dragShadow ?: ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            elevation = dpToPxF(18f)
            alpha = 0.92f
            root.addView(this)
            dragShadow = this
        }
        val size = (source.width * 1.08f).toInt().coerceAtLeast(dpToPx(48f))
        shadow.setImageDrawable(drawable.constantState?.newDrawable()?.mutate() ?: drawable)
        val loc = IntArray(2)
        root.getLocationOnScreen(loc)
        shadow.layoutParams = FrameLayout.LayoutParams(size, size).apply {
            leftMargin = (rawX - loc[0] - size / 2f).toInt()
            topMargin = (rawY - loc[1] - size / 2f).toInt()
        }
    }

    private fun clearDragShadow() {
        dragShadow?.let { shadow ->
            (shadow.parent as? ViewGroup)?.removeView(shadow)
        }
        dragShadow = null
    }

    private fun displaceNeighbours(rawX: Float, rawY: Float) {
        val grid = currentGrid() ?: return
        val dragged = draggedApp ?: return
        val from = (0 until grid.childCount).indexOfFirst {
            (grid.getChildAt(it).tag as? AppInfo)?.packageName == dragged.packageName
        }
        if (from < 0) return
        var hover = from
        for (i in 0 until grid.childCount) {
            val child = grid.getChildAt(i)
            val rect = Rect()
            child.getGlobalVisibleRect(rect)
            if (rect.contains(rawX.toInt(), rawY.toInt())) {
                hover = i
                break
            }
        }
        val slot = grid.getChildAt(0)?.width?.takeIf { it > 0 } ?: dpToPx(72f)
        for (i in 0 until grid.childCount) {
            val child = grid.getChildAt(i)
            if (child === draggedView) continue
            val shift = HomeReorder.shift(from, hover, i)
            val target = shift * slot * 0.18f
            if (child.translationX != target) {
                child.animate().translationX(target).setDuration(animDuration(120)).start()
            }
        }
    }

    private fun clearNeighbourDisplacement() {
        val grid = currentGrid() ?: return
        for (i in 0 until grid.childCount) {
            grid.getChildAt(i).animate().translationX(0f).setDuration(animDuration(120)).start()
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
        view.elevation = 0f
        view.translationZ = 0f
        view.alpha = 1f
        clearDragShadow()
        clearNeighbourDisplacement()
        Motion.springScale(view, 1f, reduced = reducedMotion)
        highlightedView?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(80)?.start()
        highlightedView = null

        if (!isDragging) {
            view.translationX = 0f
            view.translationY = 0f
            draggedView = null
            draggedApp = null
            if (app != null) restoreIconGestures(view, app)
            else view.setOnTouchListener(null)
            if (app != null && app.packageName.startsWith(HOME_WIDGET_PREFIX)) {
                showHomeWidgetMenu(app.packageName.removePrefix(HOME_WIDGET_PREFIX))
            } else if (app != null && !app.packageName.startsWith(FOLDER_PREFIX)) {
                showAppQuickActions(app, view)
            } else if (isEditMode) {
                pagerAdapter?.notifyDataSetChanged()
                updateDock()
            }
            return
        }
        if (app != null) restoreIconGestures(view, app)
        else view.setOnTouchListener(null)

        var handled = false
        if (app != null && app.packageName.startsWith(HOME_WIDGET_PREFIX)) {
            handled = dropHomeWidget(app.packageName.removePrefix(HOME_WIDGET_PREFIX), rawX, rawY)
        } else if (app != null) {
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

    private fun currentGrid(): ViewGroup? {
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

    private fun openFolder(folderId: String, source: View? = null) {
        val folder = folders.firstOrNull { it.id == folderId } ?: return
        val overlay = folderOverlay ?: return
        currentFolder = folder
        isFolderOpen = true
        folderAnchor = source?.let { view ->
            Rect().also { view.getGlobalVisibleRect(it) }
        }
        updateSearchPillVisibility()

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
            textSize = 22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(14f))
            setOnClickListener { showRenameGroupDialog(folder) }
        }

        val rows = ceil(folder.apps.size / 4.0).toInt().coerceIn(1, 3)
        val folderRowDp = ResponsiveLayout.folderItemHeightDp(this, iconScale)
        val grid = RecyclerView(this).apply {
            layoutManager = GridLayoutManager(this@LauncherActivity, 4)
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
                val side = ResponsiveLayout.centeredSidePaddingPx(this@LauncherActivity, 560, 28f)
                marginStart = side
                marginEnd = side
            }
        )

        if (animationsEnabled) {
            card.alpha = 0f
            card.post {
                val anchor = folderAnchor
                if (anchor != null && card.width > 0 && card.height > 0) {
                    val cardLoc = IntArray(2)
                    card.getLocationOnScreen(cardLoc)
                    card.pivotX = (anchor.exactCenterX() - cardLoc[0]).coerceIn(0f, card.width.toFloat())
                    card.pivotY = (anchor.exactCenterY() - cardLoc[1]).coerceIn(0f, card.height.toFloat())
                    card.scaleX = 0.28f
                    card.scaleY = 0.28f
                } else {
                    card.pivotX = card.width / 2f
                    card.pivotY = card.height / 2f
                    card.scaleX = 0.86f
                    card.scaleY = 0.86f
                }
                card.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(animDuration(280))
                    .setInterpolator(OvershootInterpolator(0.85f))
                    .start()
            }
        }
    }

    private fun closeFolder() {
        if (!isFolderOpen) return
        isFolderOpen = false
        currentFolder = null
        val overlay = folderOverlay ?: return
        folderCard?.animate()
            ?.scaleX(0.28f)
            ?.scaleY(0.28f)
            ?.alpha(0f)
            ?.setDuration(animDuration(180))
            ?.start()
        folderCard = null
        overlay.animate().alpha(0f).setDuration(animDuration(190)).withEndAction {
            overlay.visibility = View.GONE
            overlay.removeAllViews()
            folderAnchor = null
            updateSearchPillVisibility()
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

    private fun showAppQuickActions(app: AppInfo, anchor: View? = null) {
        HapticFeedback.selection(this)
        val overlay = findViewById<FrameLayout>(R.id.sheet_overlay) ?: return
        sheetSeq++
        overlay.removeAllViews()
        overlay.visibility = View.VISIBLE
        overlay.isClickable = true
        overlay.setBackgroundColor(0x66000000)
        overlay.setOnClickListener { dismissContextMenu(anchor) }
        setHomeChromeVisible(false)
        updateSearchPillVisibility()

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
                background = LeaFrostGlass.of(this@LauncherActivity, 24f)
            elevation = 0f
            clipToOutline = false
            setPadding(dpToPx(10f), dpToPx(14f), dpToPx(10f), dpToPx(16f))
        }
        menu.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(16f), dpToPx(6f), dpToPx(16f), dpToPx(10f))
            addView(TextView(this@LauncherActivity).apply {
                text = "LΞA"
                textSize = 11f
                letterSpacing = 0.16f
                setTextColor(0xCCFFFFFF.toInt())
            })
            addView(TextView(this@LauncherActivity).apply {
                text = app.label
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(dpToPx(10f), 0, 0, 0)
            })
        })
        fun addAction(label: String, icon: Int, destructive: Boolean = false, action: () -> Unit) {
            if (menu.childCount > 0) {
                menu.addView(View(this).apply {
                    setBackgroundColor(0x33FFFFFF)
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(0.5f).coerceAtLeast(1)
                    ).apply { marginStart = dpToPx(16f) }
                })
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpToPx(16f), 0, dpToPx(14f), 0)
                minimumHeight = dpToPx(44f)
                isClickable = true
                setOnClickListener {
                    HapticFeedback.light(this@LauncherActivity)
                    dismissContextMenu(anchor)
                    action()
                }
            }
            row.addView(TextView(this).apply {
                text = when (icon) {
                    R.drawable.ic_menu_info -> "i"
                    R.drawable.ic_menu_hide -> "–"
                    R.drawable.ic_menu_trash -> "×"
                    else -> "✎"
                }
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(if (destructive) 0xFFFF8A80.toInt() else 0xFFFFFFFF.toInt())
                background = LeaFrostGlass.of(this@LauncherActivity, 8f)
                layoutParams = LinearLayout.LayoutParams(dpToPx(26f), dpToPx(26f)).apply {
                    marginEnd = dpToPx(12f)
                }
            })
            row.addView(TextView(this).apply {
                text = label
                textSize = 16f
                maxLines = 1
                setTextColor(if (destructive) 0xFFFF8A80.toInt() else 0xFFFFFFFF.toInt())
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            menu.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(48f)))
        }
        addAction(getString(R.string.app_info), R.drawable.ic_menu_info) { showAppInfo(app) }
        addAction(getString(R.string.hide_app), R.drawable.ic_menu_hide) { hideApp(app) }
        if (!app.isSystemApp) {
            addAction(getString(R.string.uninstall_app), R.drawable.ic_menu_trash, destructive = true) {
                uninstallApp(app)
            }
        }
        addAction(getString(R.string.edit_home_screen), R.drawable.ic_menu_edit) {
            if (!isLayoutLocked) enterEditMode()
        }

        val root = FrameLayout(this)
        root.addView(menu, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        overlay.addView(root, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        val resolvedAnchor = anchor?.takeIf { viewOnScreen(it) }
            ?: findOnScreenAppView(app.packageName)
        if (Build.VERSION.SDK_INT >= 31) {
            findViewById<View>(R.id.wallpaper)?.setRenderEffect(
                android.graphics.RenderEffect.createBlurEffect(22f, 22f, android.graphics.Shader.TileMode.CLAMP)
            )
        }
        menu.measure(
            View.MeasureSpec.makeMeasureSpec(dpToPx(312f), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val lifted = liftIconOntoOverlay(root, resolvedAnchor)
        val place = Runnable {
            val liveAnchor = resolvedAnchor?.takeIf { it.isAttachedToWindow }
                ?: findTaggedAppView(window.decorView, app.packageName)
            positionContextMenu(menu, liveAnchor)
            liftIconOntoOverlay(root, liveAnchor, lifted)
        }
        place.run()
        overlay.post(place)
        overlay.postDelayed(place, 32)
        if (animationsEnabled) {
            menu.alpha = 0f
            menu.scaleX = 0.86f
            menu.scaleY = 0.86f
            menu.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(animDuration(220))
                .setInterpolator(android.view.animation.OvershootInterpolator(1.05f))
                .start()
        }
    }

    private fun findTaggedAppView(root: View?, packageName: String): View? {
        if (root == null) return null
        if ((root.tag as? AppInfo)?.packageName == packageName && viewOnScreen(root)) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findTaggedAppView(root.getChildAt(i), packageName)?.let { return it }
            }
        }
        return null
    }

    private fun positionContextMenu(menu: View, anchor: View?) {
        val parent = menu.parent as? View ?: return
        val menuW = menu.measuredWidth.takeIf { it > 0 } ?: menu.width.takeIf { it > 0 } ?: dpToPx(312f)
        val menuH = menu.measuredHeight.takeIf { it > 0 } ?: menu.height.takeIf { it > 0 } ?: dpToPx(180f)
        val margin = dpToPx(12f)
        val parentW = parent.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
        val parentH = parent.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        var left = margin
        var top = dpToPx(120f)
        if (anchor != null) {
            val loc = IntArray(2)
            anchor.getLocationOnScreen(loc)
            val parentLoc = IntArray(2)
            parent.getLocationOnScreen(parentLoc)
            left = (loc[0] + anchor.width / 2 - parentLoc[0] - menuW / 2)
                .coerceIn(margin, (parentW - menuW - margin).coerceAtLeast(margin))
            val below = loc[1] + anchor.height - parentLoc[1] + dpToPx(12f)
            val above = loc[1] - parentLoc[1] - menuH - dpToPx(12f)
            val preferAbove = loc[1] > parentH / 2
            top = if (preferAbove) above.coerceAtLeast(margin)
            else if (below + menuH < parentH - dpToPx(24f)) below
            else above.coerceAtLeast(margin)
        }
        val params = (menu.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(menuW, ViewGroup.LayoutParams.WRAP_CONTENT)
        params.leftMargin = left
        params.topMargin = top
        params.gravity = Gravity.TOP or Gravity.START
        menu.layoutParams = params
        menu.pivotX = menuW / 2f
        menu.pivotY = 0f
    }

    private fun liftIconOntoOverlay(
        host: FrameLayout,
        anchor: View?,
        existing: ImageView? = null
    ): ImageView? {
        val icon = anchor?.findViewById<ImageView>(R.id.app_icon) ?: return existing
        if (icon.width <= 0 || icon.height <= 0) return existing
        val drawable = icon.drawable?.constantState?.newDrawable()?.mutate() ?: icon.drawable ?: return existing
        val loc = IntArray(2)
        icon.getLocationOnScreen(loc)
        val hostLoc = IntArray(2)
        host.getLocationOnScreen(hostLoc)
        val size = (icon.width * 1.14f).toInt().coerceAtLeast(icon.width)
        val lifted = existing ?: ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            elevation = dpToPxF(22f)
            host.addView(this)
        }
        lifted.setImageDrawable(drawable)
        lifted.layoutParams = FrameLayout.LayoutParams(size, size).apply {
            leftMargin = loc[0] - hostLoc[0] - (size - icon.width) / 2
            topMargin = loc[1] - hostLoc[1] - (size - icon.height) / 2
        }
        if (animationsEnabled && existing == null) {
            lifted.scaleX = 0.92f
            lifted.scaleY = 0.92f
            lifted.animate().scaleX(1f).scaleY(1f).setDuration(animDuration(180)).start()
        }
        return lifted
    }

    private fun viewOnScreen(view: View): Boolean {
        if (!view.isAttachedToWindow || view.width <= 0) return false
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return loc[0] + view.width > 0 && loc[0] < resources.displayMetrics.widthPixels
    }

    private fun findOnScreenAppView(packageName: String): View? {
        val found = findTaggedAppView(window.decorView, packageName) ?: return null
        return found.takeIf { viewOnScreen(it) }
    }

    private fun dismissContextMenu(anchor: View?) {
        anchor?.animate()?.scaleX(1f)?.scaleY(1f)?.translationZ(0f)?.setDuration(140)?.start()
        val overlay = findViewById<FrameLayout>(R.id.sheet_overlay) ?: return
        overlay.setBackgroundColor(0x80000000.toInt())
        if (Build.VERSION.SDK_INT >= 31) {
            findViewById<View>(R.id.wallpaper)?.setRenderEffect(null)
        }
        hideSheet()
    }

    private fun showAppInfo(app: AppInfo) {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.fromParts("package", app.packageName, null)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "App info failed", e)
        }
    }

    private fun hideApp(app: AppInfo) {
        hiddenAppsRepository.hideApp(app.packageName)
        allApps.removeAll { it.packageName == app.packageName }
        dockApps.removeAll { it.packageName == app.packageName }
        removeFromAllFolders(app.packageName)
        folderItemCache.clear()
        refreshAll()
        saveLayout()
        appRepository.loadApps()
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
                    lastLaunchedPackage = app.packageName
                    val icon = source?.findViewById<View>(R.id.icon_box) ?: source
                    if (icon != null && icon.width > 0) {
                        val bounds = Rect()
                        icon.getGlobalVisibleRect(bounds)
                        intent.sourceBounds = bounds
                        val options = android.app.ActivityOptions.makeClipRevealAnimation(
                            icon, 0, 0, icon.width, icon.height
                        )
                        startActivity(intent, options.toBundle())
                    } else {
                        startActivity(intent)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch ${app.packageName}", e)
                    Toast.makeText(this, R.string.app_not_found, Toast.LENGTH_SHORT).show()
                }
            }
        }
        // Press-down already scaled the icon; launch immediately so the
        // tap never waits on a decorative shrink.
        source?.findViewById<View>(R.id.icon_box)?.let { icon ->
            Motion.springScale(icon, 1f, reduced = reducedMotion)
        }
        open()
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
        if (sheetVisible()) return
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
            if (query.isBlank()) {
                val recents = recentApps()
                val recentPackages = recents.map { it.packageName }.toSet()
                entries.addAll(recents.map { SearchEntry(it, it.label) })
                entries.addAll(
                    apps.filter { it.packageName !in recentPackages }
                        .take(12)
                        .map { SearchEntry(it, it.label) }
                )
            } else {
                entries.addAll(apps.take(25).map { SearchEntry(it, it.label) })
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
                setTextColor(LauncherTheme.palette(this@LauncherActivity).textPrimary)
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
        val card = sheetCard()
        card.addView(sheetSection(getString(R.string.menu_section_home)))
        card.addView(sheetRow(getString(R.string.edit_home_screen)) {
            enterEditMode()
            if (currentPage == 0) viewPager?.setCurrentItem(1, false)
        })
        card.addView(sheetHairline())
        card.addView(sheetRow(getString(R.string.add_widget)) { showHomeWidgetPicker() })
        card.addView(sheetHairline())
        card.addView(sheetRow(getString(R.string.wallpaper)) { pickWallpaper() })
        card.addView(sheetHairline())
        card.addView(
            sheetRow(if (isLayoutLocked) getString(R.string.unlock_layout) else getString(R.string.layout_lock)) {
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
        card.addView(sheetSection(getString(R.string.menu_section_launcher)))
        if (!isDefaultLauncher()) {
            card.addView(sheetRow(getString(R.string.set_default_launcher)) { requestDefaultLauncher() })
            card.addView(sheetHairline())
        }
        card.addView(sheetRow(getString(R.string.settings_title)) {
            startActivity(Intent(this, SettingsActivity::class.java))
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
        pendingWidgetId = -1
        widgetViews.remove(widgetId)
        val size = sizeForProvider(widgetHost.providerInfo(widgetId))
        placeHomeWidget(
            HomeWidget(
                id = homeWidgetRepository.newId(),
                kind = HomeWidget.KIND_APP,
                appWidgetId = widgetId,
                size = size,
                page = (currentPage - 1).coerceAtLeast(0)
            )
        )
        pendingWidgetOnAppPage = false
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
                setOnClickListener { showHomeWidgetPicker() }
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
        val addButton = makePillButton(getString(R.string.add_widget_button)) { showHomeWidgetPicker() }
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
            clipToOutline = true
        }
        LeaGlass.install(card, LauncherTheme.palette(this).widgetCardRadiusDp, ::installBackdropCapture)
        val inset = dpToPx(6f)
        widgetView.setPadding(inset, inset, inset, inset)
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
            setTextColor(0xCCFFFFFF.toInt())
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
            LeaGlass.install(this, LauncherTheme.palette(this@LauncherActivity).widgetCardRadiusDp, ::installBackdropCapture)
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
            pagerAdapter?.notifyDataSetChanged()
            updateDock()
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
        private val appsGrid: HomeGridLayout = view.findViewById(R.id.apps_grid)
        private var boundSignature: String = ""

        init {
            appsGrid.clipChildren = false
            appsGrid.clipToPadding = false
            val gesture = GestureDetector(
                this@LauncherActivity,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapUp(e: MotionEvent): Boolean {
                        if (isEditMode) exitEditMode()
                        return true
                    }
                }
            )
            appsGrid.setOnTouchListener { grid, event ->
                if (handlePullSearch(event)) return@setOnTouchListener pullingSearch
                if (gridChildUnder(grid as ViewGroup, event.x, event.y) == null) {
                    gesture.onTouchEvent(event)
                    feedEditHold(grid, event) {
                        if (!isEditMode && !isLayoutLocked) enterEditMode()
                    }
                }
                false
            }
        }

        fun bind(pageIndex: Int) {
            appsGrid.columns = gridColumns
            appsGrid.rows = gridRows
            appsGrid.setPadding(dpToPx(12f), dpToPx(4f), dpToPx(12f), homeContentBottomPaddingPx())
            val pages = packedPages()
            val packed = pages.getOrElse(pageIndex) {
                com.ioslauncher.launcher.widget.PackedPage(emptyList(), 0)
            }
            val signature = packed.placements.joinToString { "${it.key}:${it.row}:${it.col}" } +
                "|$isEditMode|${homeItems().joinToString { it.icon?.hashCode().toString() }}"
            if (signature == boundSignature && appsGrid.childCount == packed.placements.size) {
                refreshBadges()
                return
            }
            boundSignature = signature
            appsGrid.removeAllViews()
            val appsByKey = homeItems().associateBy { it.packageName }
            packed.placements.forEach { placement ->
                val child = if (placement.widgetId != null) {
                    buildHomeWidgetView(placement.widgetId)
                } else {
                    val app = appsByKey[placement.key] ?: return@forEach
                    createAppItem().also { bindItem(it, app) }
                }
                child.layoutParams = HomeGridLayout.LayoutParams(
                    placement.col, placement.row, placement.spanX, placement.spanY
                )
                appsGrid.addView(child)
            }
        }

        private fun refreshBadges() {
            for (i in 0 until appsGrid.childCount) {
                val child = appsGrid.getChildAt(i)
                val app = child.tag as? AppInfo ?: continue
                applyBadge(child, app)
            }
        }
    }

    private fun gridChildUnder(grid: ViewGroup, x: Float, y: Float): View? {
        for (i in grid.childCount - 1 downTo 0) {
            val child = grid.getChildAt(i)
            if (x >= child.left && x < child.right && y >= child.top && y < child.bottom) return child
        }
        return null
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

        fun isWidgetAt(position: Int): Boolean =
            items.getOrNull(position)?.packageName?.startsWith(WIDGET_PREFIX) == true

        fun sameItems(newItems: List<AppInfo>): Boolean {
            if (items.size != newItems.size) return false
            return items.indices.all { items[it].packageName == newItems[it].packageName }
        }

        fun setItems(newItems: List<AppInfo>) {
            items.clear()
            items.addAll(newItems)
        }

        override fun getItemViewType(position: Int): Int =
            if (items[position].packageName.startsWith(WIDGET_PREFIX)) {
                VIEW_TYPE_WIDGET_ITEM
            } else {
                VIEW_TYPE_APP_ITEM
            }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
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
                112f
            }
            item.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(rowHeightDp)
            )
            return AppViewHolder(item)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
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
                112f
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

    private fun migrateLegacyWidgets() {
        val legacy = widgetLayoutRepository.entries()
        if (legacy.isEmpty()) return
        val known = homeWidgetRepository.widgets().map { it.appWidgetId }.toSet()
        legacy.forEach { entry ->
            if (entry.id in known) return@forEach
            placeHomeWidget(
                HomeWidget(
                    id = homeWidgetRepository.newId(),
                    kind = HomeWidget.KIND_APP,
                    appWidgetId = entry.id,
                    size = WidgetSize.MEDIUM,
                    page = 0
                ),
                refresh = false
            )
            widgetLayoutRepository.remove(entry.id)
        }
    }

    fun showHomeWidgetPicker(initialQuery: String = "") {
        val sheet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = LeaFrostGlass.of(this@LauncherActivity, 28f)
            setPadding(dpToPx(16f), dpToPx(8f), dpToPx(16f), dpToPx(16f))
        }
        sheet.addView(View(this).apply {
            background = LeaFrostGlass.of(this@LauncherActivity, 3f)
            layoutParams = LinearLayout.LayoutParams(dpToPx(42f), dpToPx(5f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dpToPx(8f)
            }
            contentDescription = getString(R.string.sheet_handle)
        })
        sheet.addView(TextView(this).apply {
            text = "LΞA"
            textSize = 12f
            letterSpacing = 0.16f
            setTextColor(0xCCFFFFFF.toInt())
            setPadding(dpToPx(4f), dpToPx(6f), 0, 0)
        })
        sheet.addView(TextView(this).apply {
            text = getString(R.string.widget_gallery_title)
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(dpToPx(4f), dpToPx(2f), 0, 0)
        })
        sheet.addView(TextView(this).apply {
            text = getString(R.string.widget_gallery_subtitle)
            textSize = 13f
            setTextColor(0xCCFFFFFF.toInt())
            setPadding(dpToPx(4f), dpToPx(2f), 0, dpToPx(10f))
        })
        val (searchRow, queryField) = sheetSearchField(getString(R.string.widget_gallery_search))
        sheet.addView(searchRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(40f)
        ))

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = android.widget.ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(list)
        }
        sheet.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = dpToPx(12f) })

        val builtins = listOf(
            BuiltinWidget.CLOCK to R.string.widget_clock,
            BuiltinWidget.WEATHER to R.string.widget_weather,
            BuiltinWidget.CALENDAR to R.string.widget_calendar,
            BuiltinWidget.BATTERY to R.string.widget_battery,
            BuiltinWidget.PHOTOS to R.string.widget_photos
        )

        fun render(query: String) {
            list.removeAllViews()
            val needle = query.trim().lowercase(Locale.getDefault())
            list.addView(gallerySection(getString(R.string.widget_builtin_section)))
            builtins.forEach { (kind, labelRes) ->
                val label = getString(labelRes)
                if (needle.isEmpty() || label.lowercase(Locale.getDefault()).contains(needle)) {
                    list.addView(builtinGalleryCard(kind, label))
                }
            }
            val androidRows = androidAppWidgetRows(needle)
            if (androidRows.isNotEmpty()) {
                list.addView(gallerySection(getString(R.string.widget_android_section)))
                androidRows.forEach { list.addView(it) }
            }
        }

        queryField.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                render(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        if (initialQuery.isNotEmpty()) queryField.setText(initialQuery) else render("")

        val root = FrameLayout(this).apply {
            setPadding(dpToPx(8f), dpToPx(36f), dpToPx(8f), dpToPx(10f) + systemBarBottom)
        }
        root.addView(sheet, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        showSheet(root)
    }

    private fun gallerySection(title: String): TextView = TextView(this).apply {
        text = title
        textSize = 13f
        setTextColor(0xCCFFFFFF.toInt())
        setPadding(dpToPx(4f), dpToPx(14f), 0, dpToPx(8f))
    }

    private fun builtinGalleryCard(kind: BuiltinWidget, label: String): View {
        val sizes = listOf(WidgetSize.SMALL, WidgetSize.MEDIUM, WidgetSize.LARGE)
        var index = 1
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = LeaFrostGlass.of(this@LauncherActivity, 24f)
            setPadding(dpToPx(14f), dpToPx(12f), dpToPx(14f), dpToPx(12f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(12f) }
        }
        card.addView(TextView(this).apply {
            text = label
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
        })
        val previewHost = FrameLayout(this)
        val sizeLabel = TextView(this).apply {
            textSize = 13f
            setTextColor(0xCCFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val dots = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        fun bindPreview() {
            previewHost.removeAllViews()
            val size = sizes[index]
            val preview = builtinWidgetFactory.build(
                HomeWidget(
                    id = "preview",
                    kind = HomeWidget.KIND_BUILTIN,
                    builtin = kind.pref,
                    size = size
                )
            ) { }
            preview.background = LeaFrostGlass.of(this, LauncherTheme.palette(this).widgetCardRadiusDp)
            val width = when (size) {
                WidgetSize.SMALL -> dpToPx(148f)
                WidgetSize.MEDIUM -> dpToPx(300f)
                WidgetSize.LARGE -> dpToPx(300f)
            }
            val height = when (size) {
                WidgetSize.SMALL, WidgetSize.MEDIUM -> dpToPx(148f)
                WidgetSize.LARGE -> dpToPx(220f)
            }
            previewHost.addView(preview, FrameLayout.LayoutParams(width, height).apply {
                gravity = Gravity.CENTER
            })
            sizeLabel.visibility = View.GONE
            dots.removeAllViews()
            sizes.forEachIndexed { chipIndex, chipSize ->
                val chip = TextView(this).apply {
                    text = getString(
                        when (chipSize) {
                            WidgetSize.SMALL -> R.string.widget_size_small
                            WidgetSize.MEDIUM -> R.string.widget_size_medium
                            WidgetSize.LARGE -> R.string.widget_size_large
                        }
                    )
                    textSize = 13f
                    gravity = Gravity.CENTER
                    setTextColor(0xFFFFFFFF.toInt())
                    background = if (chipIndex == index) {
                        LeaFrostGlass(14f * resources.displayMetrics.density, 0x99FFFFFF.toInt(), 0x66FFFFFF)
                    } else {
                        LeaFrostGlass.of(this@LauncherActivity, 14f)
                    }
                    setPadding(dpToPx(12f), dpToPx(6f), dpToPx(12f), dpToPx(6f))
                    setOnClickListener {
                        index = chipIndex
                        bindPreview()
                    }
                }
                dots.addView(chip, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = dpToPx(4f)
                    marginEnd = dpToPx(4f)
                })
            }
        }
        var downX = 0f
        previewHost.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val dx = event.x - downX
                    if (dx < -dpToPx(24f) && index < sizes.lastIndex) index++
                    else if (dx > dpToPx(24f) && index > 0) index--
                    bindPreview()
                    true
                }
                else -> true
            }
        }
        card.addView(previewHost, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dpToPx(228f)
        ).apply { topMargin = dpToPx(8f) })
        card.addView(dots, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dpToPx(8f) })
        card.addView(sizeLabel)
        val add = TextView(this).apply {
            text = getString(R.string.widget_add_confirm)
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = LeaFrostGlass(16f * resources.displayMetrics.density, 0x99FFFFFF.toInt(), 0x66FFFFFF)
            setPadding(dpToPx(16f), dpToPx(10f), dpToPx(16f), dpToPx(10f))
            setOnClickListener {
                HapticFeedback.light(this@LauncherActivity)
                hideSheet()
                placeHomeWidget(
                    HomeWidget(
                        id = homeWidgetRepository.newId(),
                        kind = HomeWidget.KIND_BUILTIN,
                        builtin = kind.pref,
                        size = sizes[index],
                        page = (currentPage - 1).coerceAtLeast(0)
                    )
                )
            }
        }
        card.addView(add, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dpToPx(10f)
        })
        bindPreview()
        return card
    }

    private fun androidAppWidgetRows(needle: String): List<View> {
        val manager = AppWidgetManager.getInstance(this)
        val providers = runCatching { manager.installedProviders }.getOrDefault(emptyList())
        return providers.mapNotNull { provider ->
            val appLabel = runCatching {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(provider.provider.packageName, 0)
                ).toString()
            }.getOrElse { provider.provider.packageName }
            val widgetLabel = runCatching { provider.loadLabel(packageManager).toString() }
                .getOrElse { appLabel }
            if (needle.isNotEmpty() &&
                !widgetLabel.lowercase(Locale.getDefault()).contains(needle) &&
                !appLabel.lowercase(Locale.getDefault()).contains(needle)
            ) return@mapNotNull null
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dpToPx(8f), dpToPx(8f), dpToPx(8f), dpToPx(8f))
                setOnClickListener {
                    hideSheet()
                    bindWidget(provider)
                }
                val icon = runCatching {
                    packageManager.getApplicationIcon(provider.provider.packageName)
                }.getOrNull()
                addView(ImageView(this@LauncherActivity).apply {
                    setImageDrawable(icon)
                    layoutParams = LinearLayout.LayoutParams(dpToPx(36f), dpToPx(36f))
                })
                addView(LinearLayout(this@LauncherActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dpToPx(12f), 0, 0, 0)
                    addView(TextView(this@LauncherActivity).apply {
                        text = widgetLabel
                        textSize = 16f
                        setTextColor(0xFFFFFFFF.toInt())
                    })
                    addView(TextView(this@LauncherActivity).apply {
                        text = appLabel
                        textSize = 13f
                        setTextColor(0x99EBEBF5.toInt())
                    })
                })
            }
        }.sortedBy { (it as LinearLayout).let { row ->
            ((row.getChildAt(1) as LinearLayout).getChildAt(1) as TextView).text.toString()
        } }
    }

    private fun stackBuiltin(kind: BuiltinWidget, host: HomeWidget) {
        val child = HomeWidget(
            id = homeWidgetRepository.newId(),
            kind = HomeWidget.KIND_BUILTIN,
            builtin = kind.pref,
            size = host.size,
            page = -1
        )
        val members = if (host.isStack) {
            host.members + child.id
        } else {
            val frozen = host.copy(id = homeWidgetRepository.newId(), page = -1, members = emptyList())
            homeWidgetRepository.add(frozen)
            listOf(frozen.id, child.id)
        }
        homeWidgetRepository.add(child)
        homeWidgetRepository.update(
            host.copy(
                kind = HomeWidget.KIND_STACK,
                members = members,
                stackIndex = members.lastIndex,
                builtin = null
            )
        )
        refreshAll()
    }

    private fun placeHomeWidget(widget: HomeWidget, refresh: Boolean = true) {
        var page = widget.page.coerceAtLeast(0)
        var placed = widget
        var guard = 0
        while (guard < 12) {
            val others = homeWidgetRepository.widgets().filter { it.page == page && it.id != widget.id }
            var found = false
            rowLoop@ for (row in 0 until gridRows) {
                for (col in 0 until gridColumns) {
                    if (HomeGridPacker.canPlace(gridColumns, gridRows, others, widget.id, col, row, widget.size)) {
                        placed = widget.copy(page = page, row = row, col = col)
                        found = true
                        break@rowLoop
                    }
                }
            }
            if (found) break
            page++
            guard++
        }
        if (homeWidgetRepository.byId(placed.id) == null) homeWidgetRepository.add(placed)
        else homeWidgetRepository.update(placed)
        if (refresh) {
            currentPage = placed.page + 1
            viewPager?.setCurrentItem(currentPage, true)
            refreshAll()
        }
    }

    private fun sizeForProvider(info: AppWidgetProviderInfo?): WidgetSize {
        val width = info?.minWidth ?: 0
        val height = info?.minHeight ?: 0
        return when {
            width >= 250 && height >= 250 -> WidgetSize.LARGE
            width >= 250 || height >= 180 -> WidgetSize.MEDIUM
            else -> WidgetSize.SMALL
        }
    }

    private fun buildHomeWidgetView(widgetId: String): View {
        val widget = homeWidgetRepository.byId(widgetId)
            ?: return TextView(this).apply { text = getString(R.string.widget_unavailable) }
        val shown = visibleStackMember(widget)
        val card = FrameLayout(this).apply {
            clipToOutline = true
            tag = AppInfo(
                packageName = HOME_WIDGET_PREFIX + widget.id,
                label = widgetTitle(shown),
                isSystemApp = true
            )
        }
        LeaGlass.install(card, LauncherTheme.palette(this).widgetCardRadiusDp, ::installBackdropCapture)
        val content = if (shown.isAppWidget) {
            val host = widgetViews[shown.appWidgetId]
                ?: widgetHost.createWidgetView(shown.appWidgetId)?.also { widgetViews[shown.appWidgetId] = it }
            if (host == null) {
                TextView(this).apply {
                    text = getString(R.string.widget_unavailable)
                    setTextColor(0xCCFFFFFF.toInt())
                    gravity = Gravity.CENTER
                }
            } else {
                (host.parent as? ViewGroup)?.removeView(host)
                host
            }
        } else {
            builtinWidgetFactory.build(shown) { permission ->
                widgetPermission.launch(permission)
            }
        }
        if (shown.isAppWidget) {
            val inset = dpToPx(6f)
            content.setPadding(inset, inset, inset, inset)
        }
        card.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        if (isEditMode && !isLayoutLocked) {
            val minus = TextView(this).apply {
                text = "−"
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                setBackgroundResource(R.drawable.widget_handle_bg)
                setOnClickListener { removeHomeWidget(widget.id) }
            }
            card.addView(minus, FrameLayout.LayoutParams(dpToPx(28f), dpToPx(28f)).apply {
                gravity = Gravity.TOP or Gravity.START
            })
            card.setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        draggedView = view
                        draggedApp = view.tag as? AppInfo
                        dragReferenceX = Float.NaN
                        dragReferenceY = Float.NaN
                        isDragging = false
                        true
                    }
                    else -> {
                        handleDragTouch(view, event)
                        true
                    }
                }
            }
        } else if (widget.isStack) {
            var downX = 0f
            card.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = event.x - downX
                        if (kotlin.math.abs(dx) > dpToPx(28f)) {
                            val next = if (dx < 0) widget.stackIndex + 1 else widget.stackIndex - 1
                            val count = widget.members.size.coerceAtLeast(1)
                            homeWidgetRepository.update(
                                widget.copy(stackIndex = ((next % count) + count) % count)
                            )
                            refreshAll()
                        }
                        true
                    }
                    else -> true
                }
            }
        }
        return card
    }

    private fun visibleStackMember(widget: HomeWidget): HomeWidget {
        if (!widget.isStack) return widget
        val id = widget.members.getOrNull(widget.stackIndex) ?: widget.members.firstOrNull() ?: return widget
        return homeWidgetRepository.byId(id) ?: widget
    }

    private fun widgetTitle(widget: HomeWidget): String = when (BuiltinWidget.fromPref(widget.builtin)) {
        BuiltinWidget.CLOCK -> getString(R.string.widget_clock)
        BuiltinWidget.WEATHER -> getString(R.string.widget_weather)
        BuiltinWidget.CALENDAR -> getString(R.string.widget_calendar)
        BuiltinWidget.BATTERY -> getString(R.string.widget_battery)
        BuiltinWidget.PHOTOS -> getString(R.string.widget_photos)
        null -> widgetHost.providerInfo(widget.appWidgetId)?.loadLabel(packageManager)
            ?: getString(R.string.widgets)
    }

    private fun showHomeWidgetMenu(widgetId: String) {
        val widget = homeWidgetRepository.byId(widgetId) ?: return
        val card = sheetCard()
        card.addView(sheetTitle(widgetTitle(visibleStackMember(widget))))
        card.addView(sheetRow(getString(R.string.widget_remove_home), destructive = true) {
            removeHomeWidget(widgetId)
        })
        val root = sheetRoot()
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(sheetCancel(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        showSheet(root)
    }

    private fun removeHomeWidget(widgetId: String) {
        val widget = homeWidgetRepository.byId(widgetId)
        if (widget?.isAppWidget == true) widgetHost.deleteWidget(widget.appWidgetId)
        widget?.members?.forEach { memberId ->
            homeWidgetRepository.byId(memberId)?.takeIf { it.isAppWidget }?.let {
                widgetHost.deleteWidget(it.appWidgetId)
            }
        }
        homeWidgetRepository.remove(widgetId)
        refreshAll()
    }

    private fun dropHomeWidget(widgetId: String, rawX: Float, rawY: Float): Boolean {
        val widget = homeWidgetRepository.byId(widgetId) ?: return false
        val grid = currentGrid() as? HomeGridLayout ?: return false
        val rect = Rect()
        grid.getGlobalVisibleRect(rect)
        val cellW = grid.cellWidth().coerceAtLeast(1)
        val cellH = grid.cellHeight().coerceAtLeast(1)
        val col = ((rawX - rect.left - grid.paddingLeft) / cellW).toInt()
        val row = ((rawY - rect.top - grid.paddingTop) / cellH).toInt()
        val page = (currentPage - 1).coerceAtLeast(0)
        val others = homeWidgetRepository.widgets().filter { it.page == page }
        if (!HomeGridPacker.canPlace(gridColumns, gridRows, others, widgetId, col, row, widget.size)) {
            return false
        }
        homeWidgetRepository.update(widget.copy(page = page, col = col, row = row))
        refreshAll()
        return true
    }
}
