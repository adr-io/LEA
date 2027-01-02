package com.ioslauncher.launcher.screenshot

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.ioslauncher.launcher.LauncherApplication
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.ui.main.LauncherActivity
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream
import java.time.Duration

/**
 * JVM screenshots of the real [LauncherActivity] at Pixel 7a size.
 *
 * These tests render the launcher's own views. They are skipped during the
 * normal unit-test run and only record when `-Plea.screenshots=true`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [34],
    qualifiers = "de-w411dp-h914dp-420dpi",
    application = LauncherApplication::class,
    shadows = [
        ShadowNativeGauss::class,
        ShadowNativeChromaticAberration::class,
        ShadowNativeChromaticDispersion::class,
        ShadowGlassRuntimeEffects::class,
        ShadowEdgeHighlightEffect::class
    ]
)
class HomeScreenScreenshotTest {

    private val screenshotDir: File
        get() = File(System.getProperty("lea.screenshotDir") ?: "build/screenshots")

    @Before
    fun requireScreenshotRun() {
        assumeTrue(
            "Screenshot recording is optional; pass -Plea.screenshots=true",
            System.getProperty("lea.screenshots") == "true"
        )
        screenshotDir.mkdirs()
    }

    @Test
    fun homeDockAndSearchPill() {
        launchHome("ios").use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.applyNavigationInsetForScreenshot((24 * activity.resources.displayMetrics.density).toInt())
                idle()
                capture(activity, "01-home-ios.png")
                captureDockCloseup(activity, "01-dock-closeup-ios.png")
                capture(activity, "01-home-gesture-nav-ios.png")
                captureDockCloseup(activity, "01-dock-closeup-gesture-ios.png")
                activity.applyNavigationInsetForScreenshot((48 * activity.resources.displayMetrics.density).toInt())
                idle()
                capture(activity, "01-home-three-button-nav-ios.png")
                captureDockCloseup(activity, "01-dock-closeup-three-button-ios.png")
            }
        }
    }

    @Test
    fun dockStyleVariants() {
        captureDockVariant("classic", light = false, home = "01-home-classic-ios.png", dock = "01-dock-closeup-classic-ios.png")
        captureDockVariant("classic", light = true, home = "01-home-classic-light-ios.png", dock = "01-dock-closeup-classic-light-ios.png")
        captureDockVariant("shelf", light = false, home = "01-home-shelf-ios.png", dock = "01-dock-closeup-shelf-ios.png")
        captureDockVariant("shelf", light = true, home = "01-home-shelf-light-ios.png", dock = "01-dock-closeup-shelf-light-ios.png")
        captureDockVariant("glass", light = false, home = "01-home-glass-ios.png", dock = "01-dock-closeup-glass-ios.png")
        captureDockVariant("glass", light = true, home = "01-home-glass-light-ios.png", dock = "01-dock-closeup-glass-light-ios.png")
        captureDockVariant("classic", light = false, home = "01-home-classic-three-button-ios.png", dock = "01-dock-closeup-classic-three-button-ios.png", navDp = 48)
        captureDockVariant("shelf", light = false, home = "01-home-shelf-three-button-ios.png", dock = "01-dock-closeup-shelf-three-button-ios.png", navDp = 48)
        captureDockVariant("glass", light = false, home = "01-home-glass-three-button-ios.png", dock = "01-dock-closeup-glass-three-button-ios.png", navDp = 48)
    }

    private fun captureDockVariant(
        style: String,
        light: Boolean,
        home: String,
        dock: String,
        navDp: Int = 24
    ) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        seedSampleApps(app)
        seedWallpaper(app, light = light)
        seedLayoutAndRecents(app, "ios")
        app.getSharedPreferences("launcher_prefs", 0).edit()
            .putString("dock_style", style)
            .apply()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.applyDockStyleForScreenshot(style)
                activity.applyNavigationInsetForScreenshot((navDp * activity.resources.displayMetrics.density).toInt())
                idle()
                capture(activity, home)
                captureDockCloseup(activity, dock)
            }
        }
    }

    @Test
    fun homeMaterialTheme() {
        launchHome("material").use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                capture(activity, "01-home-material.png")
            }
        }
    }

    @Test
    fun pullDownSearchWithRecents() {
        captureSearch("ios", "02-search-recents-ios.png")
        captureSearch("material", "02-search-recents-material.png")
    }

    @Test
    fun longPressQuickActions() {
        captureQuickActions("ios", "03-quick-actions-ios.png")
        captureQuickActions("material", "03-quick-actions-material.png")
    }

    @Test
    fun homeWithWidgets() {
        launchHome("ios").use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.applyNavigationInsetForScreenshot((24 * activity.resources.displayMetrics.density).toInt())
                idle()
                capture(activity, "05-home-widgets-ios.png")
            }
        }
        val largeApp = ApplicationProvider.getApplicationContext<Application>()
        seedSampleApps(largeApp)
        seedWallpaper(largeApp)
        seedLayoutAndRecents(largeApp, "ios")
        largeApp.getSharedPreferences("launcher_prefs", 0).edit()
            .putString("icon_size", "large")
            .apply()
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.applyNavigationInsetForScreenshot((24 * activity.resources.displayMetrics.density).toInt())
                idle()
                capture(activity, "01-home-large-icons-ios.png")
                captureDockCloseup(activity, "01-dock-closeup-large-icons-ios.png")
            }
        }
        val app = ApplicationProvider.getApplicationContext<Application>()
        seedSampleApps(app)
        seedWallpaper(app, light = true)
        seedLayoutAndRecents(app, "ios")
        ActivityScenario.launch(LauncherActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.applyNavigationInsetForScreenshot((24 * activity.resources.displayMetrics.density).toInt())
                idle()
                capture(activity, "05-home-widgets-light-ios.png")
            }
        }
    }

    @Test
    fun widgetPicker() {
        launchHome("ios").use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.showHomeWidgetPicker()
                idle()
                capture(activity, "06-widget-picker-ios.png")
            }
        }
        launchHome("ios").use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.showHomeWidgetPicker("Uhr")
                idle()
                capture(activity, "06-widget-picker-search-ios.png")
            }
        }
    }

    @Test
    fun settingsScreen() {
        captureSettings(night = false, top = "07-settings-light-ios.png", scrolled = "07-settings-light-scrolled-ios.png")
        captureSettings(night = false, top = "07-settings-ios.png", scrolled = "07-settings-scrolled-ios.png")
    }

    @Test
    fun settingsScreenDark() {
        captureSettings(night = true, top = "07-settings-dark-ios.png", scrolled = "07-settings-dark-scrolled-ios.png")
    }

    private fun captureSettings(night: Boolean, top: String, scrolled: String) {
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
            if (night) androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
            else androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
        )
        val app = ApplicationProvider.getApplicationContext<Application>()
        seedSampleApps(app)
        seedWallpaper(app)
        seedLayoutAndRecents(app, "ios")
        ActivityScenario.launch(com.ioslauncher.launcher.ui.settings.SettingsActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                idle()
                ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(700))
                capture(activity, top)
                val list = findRecycler(activity.window.decorView)
                list?.scrollBy(0, 1280)
                idle()
                (activity as? com.ioslauncher.launcher.ui.settings.SettingsActivity)
                    ?.collapseSettingsTitle(true)
                idle()
                ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(200))
                capture(activity, scrolled)
            }
        }
    }

    @Test
    fun editMode() {
        launchHome("ios").use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.enterEditModeForScreenshot()
                idle()
                capture(activity, "08-edit-mode-ios.png")
            }
        }
    }

    @Test
    fun openFolder() {
        captureFolder("ios", "04-folder-ios.png")
        captureFolder("material", "04-folder-material.png")
    }

    private fun captureSearch(theme: String, name: String) {
        launchHome(theme).use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                activity.findViewById<View>(R.id.search_pill).performClick()
                idle()
                capture(activity, name)
            }
        }
    }

    private fun captureQuickActions(theme: String, name: String) {
        launchHome(theme).use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                val icon = findLabeledApp(activity, "YouTube")
                    ?: error("YouTube icon was not bound on the home page")
                // The launcher arms edit/quick-actions from a 500 ms hold on
                // the touch listener, not from View.performLongClick().
                val downTime = android.os.SystemClock.uptimeMillis()
                icon.dispatchTouchEvent(
                    android.view.MotionEvent.obtain(
                        downTime, downTime, android.view.MotionEvent.ACTION_DOWN, 12f, 12f, 0
                    )
                )
                ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(600))
                icon.dispatchTouchEvent(
                    android.view.MotionEvent.obtain(
                        downTime, downTime + 600, android.view.MotionEvent.ACTION_UP, 12f, 12f, 0
                    )
                )
                idle()
                ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(80))
                capture(activity, name)
            }
        }
    }

    private fun captureFolder(theme: String, name: String) {
        launchHome(theme).use { scenario ->
            scenario.onActivity { activity ->
                waitForHome(activity)
                val folder = findLabeledApp(activity, "Medien")
                    ?: error("Folder tile was not bound on the home page")
                folder.performClick()
                idle()
                capture(activity, name)
            }
        }
    }

    private fun launchHome(theme: String): ActivityScenario<LauncherActivity> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        seedSampleApps(app)
        seedWallpaper(app)
        seedLayoutAndRecents(app, theme)
        val scenario = ActivityScenario.launch(LauncherActivity::class.java)
        scenario.onActivity { waitForHome(it) }
        return scenario
    }

    private fun waitForHome(activity: LauncherActivity) {
        val deadline = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < deadline) {
            idle()
            val dock = activity.findViewById<View>(R.id.dock_layout)
            val pager = activity.findViewById<View>(R.id.view_pager)
            if (dock != null && dock.width > 0 && pager != null && pager.width > 0) {
                val labels = mutableListOf<TextView>()
                collectLabels(activity.findViewById(R.id.root_layout), labels)
                if (labels.any { it.text?.isNotBlank() == true && it.visibility == View.VISIBLE }) {
                    idle()
                    return
                }
            }
            Thread.sleep(50)
        }
        val labels = mutableListOf<TextView>()
        collectLabels(activity.findViewById(R.id.root_layout), labels)
        val queried = activity.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            0
        ).size
        error(
            "Launcher home screen did not bind sample apps in time; " +
                "queried=$queried labels=${labels.map { it.text }}"
        )
    }

    private fun capture(activity: android.app.Activity, name: String) {
        idle()
        val root = activity.window.decorView
        val bitmap = Bitmap.createBitmap(
            root.width.coerceAtLeast(1),
            root.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.BLACK)
        root.draw(canvas)
        FileOutputStream(File(screenshotDir, name)).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun captureDockCloseup(activity: LauncherActivity, name: String) {
        idle()
        val root = activity.window.decorView
        val full = Bitmap.createBitmap(root.width.coerceAtLeast(1), root.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val fullCanvas = Canvas(full)
        fullCanvas.drawColor(android.graphics.Color.BLACK)
        root.draw(fullCanvas)
        val dock = activity.findViewById<View>(R.id.dock_container)
        val top = ((dock?.top ?: (full.height - 280)) - 12).coerceAtLeast(0)
        val height = (full.height - top).coerceAtLeast(1)
        val crop = Bitmap.createBitmap(full, 0, top, full.width, height)
        FileOutputStream(File(screenshotDir, name)).use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(32))
    }

    private fun hideSheetForScreenshot(activity: LauncherActivity) {
        activity.onBackPressedDispatcher.onBackPressed()
        idle()
    }

    private fun findRecycler(view: View?): androidx.recyclerview.widget.RecyclerView? {
        if (view is androidx.recyclerview.widget.RecyclerView) return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                findRecycler(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun hideLiquidGlass(view: View?) {
        if (view == null) return
        if (view.javaClass.name.contains("LiquidGlassView")) {
            view.visibility = View.INVISIBLE
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) hideLiquidGlass(view.getChildAt(i))
        }
    }

    private fun findByDescription(activity: LauncherActivity, description: String): View? {
        val views = mutableListOf<View>()
        fun walk(view: View?) {
            if (view == null) return
            views += view
            if (view is android.view.ViewGroup) {
                for (i in 0 until view.childCount) walk(view.getChildAt(i))
            }
        }
        walk(activity.findViewById(R.id.root_layout))
        return views.firstOrNull { it.contentDescription?.toString() == description }
    }

    private fun findLabeledApp(activity: LauncherActivity, label: String): View? {
        val labels = mutableListOf<TextView>()
        collectLabels(activity.findViewById(R.id.root_layout), labels)
        val match = labels.firstOrNull {
            it.visibility == View.VISIBLE && it.text?.toString() == label
        } ?: return null
        var current: View? = match
        while (current != null) {
            if (current.isClickable) return current
            current = current.parent as? View
        }
        return match
    }

    private fun collectLabels(view: View?, out: MutableList<TextView>) {
        if (view == null) return
        if (view is TextView && view.id == R.id.app_label) out += view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) collectLabels(view.getChildAt(i), out)
        }
    }

    private fun seedSampleApps(app: Application) {
        val pm = shadowOf(app.packageManager)
        SAMPLE_APPS.forEach { sample ->
            val appInfo = ApplicationInfo().apply {
                packageName = sample.packageName
                name = sample.label
                icon = sample.icon
                flags = 0
            }
            pm.installPackage(
                PackageInfo().apply {
                    packageName = sample.packageName
                    applicationInfo = appInfo
                }
            )
            val resolve = ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = sample.packageName
                    name = "${sample.packageName}.Main"
                    applicationInfo = appInfo
                    icon = sample.icon
                    exported = true
                    labelRes = 0
                    nonLocalizedLabel = sample.label
                }
                nonLocalizedLabel = sample.label
                icon = sample.icon
            }
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.addResolveInfoForIntent(launcherIntent, resolve)
            pm.addResolveInfoForIntent(
                Intent(launcherIntent).setComponent(
                    ComponentName(sample.packageName, "${sample.packageName}.Main")
                ),
                resolve
            )
            pm.addActivityIfNotPresent(
                ComponentName(sample.packageName, "${sample.packageName}.Main")
            )
        }
    }

    private fun seedWallpaper(app: Application, light: Boolean = false) {
        val file = File(app.cacheDir, "screenshot-wallpaper.png")
        val bitmap = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 1080f, 2400f,
                intArrayOf(
                    Color.parseColor(if (light) "#F4D7A8" else "#1B1030"),
                    Color.parseColor(if (light) "#7EB6E8" else "#3A1C5A"),
                    Color.parseColor(if (light) "#F7F1E6" else "#0E2A3A")
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 1080f, 2400f, paint)
        // Soft colour fields so the dock close-up can show the lens bending
        // the wallpaper. A flat gradient hides refraction in a still PNG.
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.color = Color.parseColor(if (light) "#66F08A6A" else "#663D1F78")
        canvas.drawCircle(220f, 1980f, 280f, glow)
        glow.color = Color.parseColor(if (light) "#667EB6E8" else "#552EC4B6")
        canvas.drawCircle(860f, 2140f, 320f, glow)
        glow.color = Color.parseColor(if (light) "#55FFFFFF" else "#443A1C5A")
        canvas.drawCircle(540f, 1860f, 240f, glow)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        app.getSharedPreferences("launcher_prefs", 0).edit()
            .putString("wallpaper_uri", file.toURI().toString())
            .putString("animation_speed", "off")
            .putBoolean("show_search_bar", true)
            .putBoolean("wallpaper_perm_asked", true)
            .apply()
    }

    private fun seedLayoutAndRecents(app: Application, theme: String) {
        app.getSharedPreferences("launcher_prefs", 0).edit()
            .putString("launcher_theme", theme)
            .putString("icon_pack", "lea")
            .putString("dock_style", "glass")
            .apply()

        val dock = listOf(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.android.chrome",
            "com.android.camera2"
        )
        val folderApps = listOf("com.spotify.music", "com.whatsapp", "com.instagram.android")
        val home = SAMPLE_APPS.map { it.packageName }
            .filter { it !in dock && it !in folderApps }
        val layout = """
            {"version":1,"apps":${jsonArray(home)},
             "dock":${jsonArray(dock)},
             "folders":[{"id":"utilities","name":"Medien","apps":${jsonArray(folderApps)}}]}
        """.trimIndent()
        app.getSharedPreferences("launcher_layout", 0).edit()
            .putString("layout_json", layout)
            .apply()

        val recents = setOf(
            "com.google.android.apps.maps",
            "com.google.android.youtube",
            "com.google.android.gm",
            "com.google.android.apps.photos"
        )
        val recentPrefs = app.getSharedPreferences("launcher_prefs", 0).edit()
            .putStringSet("recent_packages", recents)
        recents.forEachIndexed { index, pkg ->
            recentPrefs.putLong("used_$pkg", 1_700_000_000_000L + index)
        }
        recentPrefs.apply()
    }

    private fun jsonArray(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }

    private data class SampleApp(val packageName: String, val label: String, val icon: Int)

    private companion object {
        val SAMPLE_APPS = listOf(
            SampleApp("com.google.android.dialer", "Telefon", R.drawable.ip_ios18_phone),
            SampleApp("com.google.android.apps.messaging", "Nachrichten", R.drawable.ip_ios18_messages),
            SampleApp("com.android.chrome", "Chrome", R.drawable.ip_ios18_chrome),
            SampleApp("com.android.camera2", "Kamera", R.drawable.ip_ios18_camera),
            SampleApp("com.google.android.apps.maps", "Maps", R.drawable.ip_ios18_google_maps),
            SampleApp("com.google.android.youtube", "YouTube", R.drawable.ip_ios18_youtube),
            SampleApp("com.google.android.gm", "Gmail", R.drawable.ip_ios18_gmail),
            SampleApp("com.google.android.apps.photos", "Fotos", R.drawable.ip_ios18_google_photos),
            SampleApp("com.spotify.music", "Spotify", R.drawable.ip_ios18_music),
            SampleApp("com.whatsapp", "WhatsApp", R.drawable.ip_ios18_messages),
            SampleApp("com.instagram.android", "Instagram", R.drawable.ip_ios18_instagram),
            SampleApp("com.google.android.calendar", "Kalender", R.drawable.ip_ios18_google_calendar),
            SampleApp("com.google.android.keep", "Notizen", R.drawable.ip_ios18_notes),
            SampleApp("com.android.settings", "Einstellungen", R.drawable.ip_ios18_settings),
            SampleApp("com.google.android.deskclock", "Uhr", R.drawable.ip_ios18_clock),
            SampleApp("com.google.android.contacts", "Kontakte", R.drawable.ip_ios18_contacts),
            SampleApp("com.google.android.apps.docs", "Dateien", R.drawable.ip_ios18_files),
            SampleApp("com.netflix.mediaclient", "Netflix", R.drawable.ip_ios18_netflix),
            SampleApp("com.google.android.apps.translate", "Übersetzer", R.drawable.ip_ios18_google_translate),
            SampleApp("com.google.android.calculator", "Rechner", R.drawable.ip_ios18_calculator)
        )
    }
}
