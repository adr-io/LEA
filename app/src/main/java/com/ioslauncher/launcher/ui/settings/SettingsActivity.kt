package com.ioslauncher.launcher.ui.settings

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.preference.CheckBoxPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.HiddenAppsRepository
import com.ioslauncher.launcher.data.IconPackRepository
import com.ioslauncher.launcher.data.LayoutRepository
import com.ioslauncher.launcher.service.isNotificationAccessGranted
import com.ioslauncher.launcher.ui.IosSheets
import com.ioslauncher.launcher.util.GlassUi
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
import com.ioslauncher.launcher.util.ResponsiveLayout
import com.ioslauncher.launcher.util.ScreenEdges
import com.ioslauncher.launcher.util.WallpaperPreview

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The Material U theme carries its own Material accent/preference palette;
        // the iOS styling stays untouched and remains the default.
        if (LauncherTheme.current(this) == LauncherThemeId.MATERIAL) {
            setTheme(R.style.Theme_IOSLauncher_Settings_Material)
        }
        setContentView(R.layout.activity_settings)
        ScreenEdges.apply(
            this,
            findViewById(R.id.app_bar),
            findViewById(R.id.settings_container)
        )
        // The glass header must render once and stay inside its rounded shape;
        // dynamic re-rendering made it flicker like a loose box.
        val themePalette = LauncherTheme.palette(this)
        GlassUi.prepare(
            findViewById(R.id.toolbar_glass),
            themePalette.toolbarRadiusDp,
            addSheen = true,
            adaptive = true,
            tintColor = themePalette.glassTint
        )
        // Tablets: centre the settings column and header instead of
        // stretching the cards across the whole width.
        ResponsiveLayout.applyCenteredPadding(findViewById(R.id.settings_container), 680, 0f)
        ResponsiveLayout.applyCenteredMargins(findViewById(R.id.toolbar_glass), 680, 14f)
        Thread {
            val bitmap = WallpaperPreview.load(this)
            runOnUiThread {
                if (!isDestroyed) {
                    WallpaperPreview.show(findViewById(R.id.wallpaper), bitmap)
                }
            }
        }.start()

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings_title)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, SettingsFragment())
                .commit()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    class SettingsFragment : PreferenceFragmentCompat() {

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)
            listView?.addItemDecoration(GroupedPreferenceDecoration(requireContext()))
        }


        private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) setWallpaper(uri)
        }

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            // The launcher reads every setting from "launcher_prefs"; storing
            // them in the default file would silently disconnect the switches.
            preferenceManager.sharedPreferencesName = "launcher_prefs"
            preferenceManager.sharedPreferencesMode = Context.MODE_PRIVATE
            setPreferencesFromResource(R.xml.preferences, rootKey)

            findPreference<Preference>("wallpaper")?.apply {
                updateWallpaperSummary()
                setOnPreferenceClickListener {
                    try {
                        wallpaperPicker.launch(arrayOf("image/*"))
                    } catch (_: Exception) {
                        Toast.makeText(requireContext(), R.string.wallpaper_picker_missing, Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }

            findPreference<Preference>("set_default")?.apply {
                updateDefaultLauncherSummary()
                setOnPreferenceClickListener {
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val roleManager = requireContext()
                                .getSystemService(android.app.role.RoleManager::class.java)
                            if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                                startActivity(roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME))
                            } else {
                                startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
                            }
                        } else {
                            startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
                        }
                    } catch (_: Exception) {
                        Toast.makeText(requireContext(), R.string.set_default_launcher, Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }

            findPreference<Preference>("notification_access")?.apply {
                updateNotificationAccessSummary()
                setOnPreferenceClickListener {
                    try {
                        startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    } catch (_: Exception) {
                        Toast.makeText(requireContext(), R.string.notification_access, Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }

            findPreference<Preference>("custom_icons")?.setOnPreferenceClickListener {
                startActivity(Intent(requireContext(), CustomIconsActivity::class.java))
                true
            }

            findPreference<Preference>("hidden_apps")?.setOnPreferenceClickListener {
                startActivity(Intent(requireContext(), HiddenAppsActivity::class.java))
                true
            }

            findPreference<Preference>("wallpaper_dim")?.setOnPreferenceClickListener {
                showSliderDialog(
                    key = "wallpaper_dim",
                    titleRes = R.string.wallpaper_dim,
                    min = 0,
                    max = 80,
                    step = 10,
                    format = { value ->
                        if (value == 0) getString(R.string.value_off)
                        else getString(R.string.value_percent, value)
                    }
                )
                true
            }

            findPreference<Preference>("wallpaper_blur")?.setOnPreferenceClickListener {
                val prefs = requireContext()
                    .getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
                val hasCustomWallpaper = prefs.getString("wallpaper_uri", null) != null
                if (!hasCustomWallpaper && !hasWallpaperAccess()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        showCustomWallpaperBlurDialog()
                    } else {
                        showWallpaperAccessDialog()
                    }
                } else {
                    showSliderDialog(
                        key = "wallpaper_blur",
                        titleRes = R.string.wallpaper_blur,
                        min = 0,
                        max = 30,
                        step = 5,
                        format = { value ->
                            if (value == 0) getString(R.string.value_off)
                            else getString(R.string.value_dp, value)
                        }
                    )
                }
                true
            }

            findPreference<Preference>("wallpaper_reset")?.setOnPreferenceClickListener {
                requireContext()
                    .getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .remove("wallpaper_uri")
                    .remove("wallpaper_blur")
                    .remove("wallpaper_dim")
                    .apply()
                updateWallpaperSummary()
                Toast.makeText(requireContext(), R.string.wallpaper_reset_done, Toast.LENGTH_SHORT).show()
                true
            }

            findPreference<ListPreference>("app_language")?.apply {
                summary = entry?.toString() ?: getString(R.string.language_system)
                setOnPreferenceChangeListener { pref, newValue ->
                    val tag = newValue?.toString() ?: "system"
                    val index = findIndexOfValue(tag)
                    pref.summary = if (index >= 0) entries.getOrNull(index) else getString(R.string.language_system)
                    applyLanguage(tag)
                    true
                }
            }

            findPreference<ListPreference>("launcher_theme")?.let { preference ->
                fun labelFor(value: String?): String {
                    val index = preference.entryValues.indexOfFirst { it.toString() == value }
                    return if (index >= 0) preference.entries.getOrNull(index)?.toString().orEmpty()
                    else getString(R.string.launcher_theme_summary)
                }
                preference.summary = labelFor(preference.value)
                preference.setOnPreferenceChangeListener { pref, newValue ->
                    pref.summary = labelFor(newValue?.toString())
                    // Recreate so the Material U activity theme, toolbar glass and
                    // grouped-card decoration pick the new palette up at
                    // once. The launcher re-reads the preference in
                    // onResume and re-skins its own chrome.
                    Handler(Looper.getMainLooper()).post {
                        if (isAdded) requireActivity().recreate()
                    }
                    true
                }
            }

            findPreference<Preference>("backup_restore")?.setOnPreferenceClickListener {
                startActivity(Intent(requireContext(), BackupRestoreActivity::class.java))
                true
            }

            findPreference<Preference>("about")?.apply {
                val version = try {
                    requireContext().packageManager
                        .getPackageInfo(requireContext().packageName, 0).versionName
                } catch (_: Exception) {
                    "?"
                }
                summary = getString(R.string.about_summary) + "\n" +
                    getString(R.string.version_format, version)
                setOnPreferenceClickListener {
                    showAboutDialog()
                    true
                }
            }

            findPreference<ListPreference>("icon_pack")?.let { preference ->
                val packs = IconPackRepository(requireContext()).installedPacks()
                val entries = mutableListOf(
                    getString(R.string.icon_pack_auto),
                    getString(R.string.icon_pack_system)
                )
                val values = mutableListOf("auto", "system")
                packs.forEach { pack ->
                    entries.add(pack.label)
                    values.add(pack.packageName)
                }
                preference.entries = entries.toTypedArray()
                preference.entryValues = values.toTypedArray()
                fun labelFor(value: String?): String {
                    val index = values.indexOf(value ?: "auto")
                    return if (index >= 0) entries[index] else getString(R.string.icon_pack_auto)
                }
                preference.summary = labelFor(preference.value)
                preference.setOnPreferenceChangeListener { pref, newValue ->
                    pref.summary = labelFor(newValue?.toString())
                    true
                }
            }

            findPreference<ListPreference>("icon_style")?.let { preference ->
                val entries = preference.entries ?: return@let
                val values = preference.entryValues ?: return@let
                fun labelFor(value: String?): String {
                    val index = values.indexOfFirst { it == value }
                    return if (index >= 0) entries[index].toString()
                    else entries.first().toString()
                }
                preference.summary = labelFor(preference.value)
                preference.setOnPreferenceChangeListener { pref, newValue ->
                    pref.summary = labelFor(newValue?.toString())
                    true
                }
            }

            findPreference<ListPreference>("grid_size")?.let { preference ->
                fun labelFor(value: String?): String {
                    val preferred = (value ?: "4").toIntOrNull() ?: 4
                    val effective = ResponsiveLayout.effectiveColumns(requireContext(), preferred)
                    val index = preference.entryValues.indexOfFirst {
                        it.toString() == effective.toString()
                    }
                    return if (index >= 0) {
                        preference.entries.getOrNull(index)?.toString().orEmpty()
                    } else {
                        effective.toString()
                    }
                }
                preference.summary = labelFor(preference.value)
                preference.setOnPreferenceChangeListener { pref, newValue ->
                    pref.summary = labelFor(newValue?.toString())
                    true
                }
            }

            // Keep the summaries of list preferences up to date.
            listOf("icon_size", "animation_speed").forEach { key ->
                val preference = findPreference<ListPreference>(key) ?: return@forEach
                preference.summary = preference.entry?.toString().orEmpty()
                preference.setOnPreferenceChangeListener { pref, newValue ->
                    val list = pref as ListPreference
                    val index = list.findIndexOfValue(newValue?.toString().orEmpty())
                    pref.summary = if (index >= 0) {
                        list.entries.getOrNull(index)?.toString().orEmpty()
                    } else {
                        newValue?.toString().orEmpty()
                    }
                    true
                }
            }
        }

        override fun onResume() {
            super.onResume()
            updateNotificationAccessSummary()
            updateDefaultLauncherSummary()
            updateWallpaperSummary()
        }

        private fun updateNotificationAccessSummary() {
            findPreference<Preference>("notification_access")?.summary =
                if (isNotificationAccessGranted(requireContext())) {
                    getString(R.string.notification_access_enabled)
                } else {
                    getString(R.string.notification_access_disabled)
                }
        }

        private fun updateDefaultLauncherSummary() {
            val context = requireContext()
            val isDefault = try {
                val roleManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.getSystemService(android.app.role.RoleManager::class.java)
                } else {
                    null
                }
                if (roleManager != null && roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                    roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
                } else {
                    context.packageManager
                        .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                        ?.activityInfo?.packageName == context.packageName
                }
            } catch (_: Exception) {
                false
            }
            findPreference<Preference>("set_default")?.summary =
                getString(
                    if (isDefault) R.string.set_default_done else R.string.set_default_pending
                )
        }

        private fun updateWallpaperSummary() {
            val prefs = requireContext()
                .getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
            val hasCustomWallpaper = prefs.getString("wallpaper_uri", null) != null
            findPreference<Preference>("wallpaper")?.summary =
                if (hasCustomWallpaper) {
                    getString(R.string.wallpaper_summary_custom)
                } else {
                    getString(R.string.wallpaper_summary_default)
                }
            findPreference<Preference>("wallpaper_reset")?.apply {
                isEnabled = hasCustomWallpaper
                isVisible = hasCustomWallpaper
            }

            val dim = prefs.getInt("wallpaper_dim", 0).coerceIn(0, 80)
            findPreference<Preference>("wallpaper_dim")?.summary =
                if (dim == 0) getString(R.string.value_off)
                else getString(R.string.value_percent, dim)

            findPreference<Preference>("wallpaper_blur")?.apply {
                isEnabled = true
                val hasCustomWallpaper = prefs.getString("wallpaper_uri", null) != null
                if (!hasCustomWallpaper && !hasWallpaperAccess()) {
                    summary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        getString(R.string.wallpaper_blur_custom_only_summary)
                    } else {
                        getString(R.string.wallpaper_access_summary)
                    }
                } else {
                    val blur = prefs.getInt("wallpaper_blur", 0).coerceIn(0, 30)
                    summary = if (blur == 0) getString(R.string.value_off)
                    else getString(R.string.value_dp, blur)
                }
            }
        }

        private fun hasWallpaperAccess(): Boolean {
            // WallpaperManager checks READ_EXTERNAL_STORAGE even on Android 13+.
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                requireContext().checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        }

        private fun showWallpaperAccessDialog() {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.wallpaper_blur)
                .setMessage(R.string.wallpaper_access_explanation)
                .setPositiveButton(R.string.wallpaper_access_open) { _, _ ->
                    val activity = activity as? android.app.Activity ?: return@setPositiveButton
                    activity.requestPermissions(
                        arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE),
                        4701
                    )
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        private fun showCustomWallpaperBlurDialog() {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.wallpaper_blur)
                .setMessage(R.string.wallpaper_blur_custom_only_explanation)
                .setPositiveButton(R.string.wallpaper_blur_custom_only_action) { _, _ ->
                    try {
                        wallpaperPicker.launch(arrayOf("image/*"))
                    } catch (_: Exception) {
                        Toast.makeText(
                            requireContext(),
                            R.string.wallpaper_picker_missing,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        private fun showSliderDialog(
            key: String,
            titleRes: Int,
            min: Int,
            max: Int,
            step: Int,
            format: (Int) -> String
        ) {
            val context = requireContext()
            val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
            val current = prefs.getInt(key, min).coerceIn(min, max)
            IosSheets.slider(
                context,
                context.getString(titleRes),
                current,
                min,
                max,
                step,
                format,
                { value ->
                    prefs.edit().putInt(key, value).apply()
                    updateWallpaperSummary()
                }
            )
        }

        private fun dpToPx(dp: Int): Int =
            (dp * resources.displayMetrics.density).toInt()

        private fun applyLanguage(tag: String) {
            val locales = if (tag == "system") {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(tag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
            Handler(Looper.getMainLooper()).post {
                if (isAdded) requireActivity().recreate()
            }
        }

        private fun setWallpaper(uri: Uri) {
            val context = requireContext()
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Not every provider supports persistable grants.
            }
            val bitmap = try {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
            if (bitmap == null) {
                Toast.makeText(context, R.string.wallpaper_load_failed, Toast.LENGTH_SHORT).show()
                return
            }
            context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("wallpaper_uri", uri.toString())
                .apply()
            updateWallpaperSummary()
            Toast.makeText(context, R.string.wallpaper, Toast.LENGTH_SHORT).show()
        }

        private fun showAboutDialog() {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.app_name)
                .setMessage(
                    getString(R.string.about_summary) + "\n\n" +
                        getString(R.string.about_author_line)
                )
                .setPositiveButton(R.string.ok, null)
                .show()
        }
    }
}

/** Allows hiding apps from the home screen without uninstalling them. */
class HiddenAppsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The Material U theme carries its own Material accent/preference palette;
        // the iOS styling stays untouched and remains the default.
        if (LauncherTheme.current(this) == LauncherThemeId.MATERIAL) {
            setTheme(R.style.Theme_IOSLauncher_Settings_Material)
        }
        setContentView(R.layout.activity_settings)
        ScreenEdges.apply(
            this,
            findViewById(R.id.app_bar),
            findViewById(R.id.settings_container)
        )
        // The glass header must render once and stay inside its rounded shape;
        // dynamic re-rendering made it flicker like a loose box.
        val themePalette = LauncherTheme.palette(this)
        GlassUi.prepare(
            findViewById(R.id.toolbar_glass),
            themePalette.toolbarRadiusDp,
            addSheen = true,
            adaptive = true,
            tintColor = themePalette.glassTint
        )
        // Tablets: centre the settings column and header instead of
        // stretching the cards across the whole width.
        ResponsiveLayout.applyCenteredPadding(findViewById(R.id.settings_container), 680, 0f)
        ResponsiveLayout.applyCenteredMargins(findViewById(R.id.toolbar_glass), 680, 14f)
        Thread {
            val bitmap = WallpaperPreview.load(this)
            runOnUiThread {
                if (!isDestroyed) {
                    WallpaperPreview.show(findViewById(R.id.wallpaper), bitmap)
                }
            }
        }.start()

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.hidden_apps)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, HiddenAppsFragment())
                .commit()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    class HiddenAppsFragment : PreferenceFragmentCompat() {

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)
            listView?.addItemDecoration(GroupedPreferenceDecoration(requireContext()))
        }


        private val handler = Handler(Looper.getMainLooper())

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val screen = preferenceManager.createPreferenceScreen(requireContext())
            preferenceScreen = screen

            val context = requireContext()
            Thread {
                val pm = context.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                @Suppress("DEPRECATION")
                val resolveInfos = pm.queryIntentActivities(intent, 0)
                val hiddenRepo = HiddenAppsRepository(context)
                val hidden = hiddenRepo.getHiddenApps()

                val entries = resolveInfos
                    .map { Triple(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.loadIcon(pm)) }
                    .distinctBy { it.second }
                    .sortedBy { it.first.lowercase() }

                handler.post {
                    if (!isAdded) return@post
                    entries.forEach { (label, packageName, appIcon) ->
                        val checkBox = CheckBoxPreference(context).apply {
                            title = label
                            summary = packageName
                            icon = appIcon
                            isChecked = packageName in hidden
                            setOnPreferenceChangeListener { _, newValue ->
                                if (newValue as Boolean) hiddenRepo.hideApp(packageName)
                                else hiddenRepo.unhideApp(packageName)
                                true
                            }
                        }
                        screen.addPreference(checkBox)
                    }
                    if (entries.isEmpty()) {
                        screen.addPreference(Preference(context).apply {
                            title = getString(R.string.no_apps_found)
                            isEnabled = false
                        })
                    }
                }
            }.start()
        }

        override fun onDestroyView() {
            handler.removeCallbacksAndMessages(null)
            super.onDestroyView()
        }
    }
}

/** Share, restore or reset the home screen layout. */
class BackupRestoreActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The Material U theme carries its own Material accent/preference palette;
        // the iOS styling stays untouched and remains the default.
        if (LauncherTheme.current(this) == LauncherThemeId.MATERIAL) {
            setTheme(R.style.Theme_IOSLauncher_Settings_Material)
        }
        setContentView(R.layout.activity_settings)
        ScreenEdges.apply(
            this,
            findViewById(R.id.app_bar),
            findViewById(R.id.settings_container)
        )
        // The glass header must render once and stay inside its rounded shape;
        // dynamic re-rendering made it flicker like a loose box.
        val themePalette = LauncherTheme.palette(this)
        GlassUi.prepare(
            findViewById(R.id.toolbar_glass),
            themePalette.toolbarRadiusDp,
            addSheen = true,
            adaptive = true,
            tintColor = themePalette.glassTint
        )
        // Tablets: centre the settings column and header instead of
        // stretching the cards across the whole width.
        ResponsiveLayout.applyCenteredPadding(findViewById(R.id.settings_container), 680, 0f)
        ResponsiveLayout.applyCenteredMargins(findViewById(R.id.toolbar_glass), 680, 14f)
        Thread {
            val bitmap = WallpaperPreview.load(this)
            runOnUiThread {
                if (!isDestroyed) {
                    WallpaperPreview.show(findViewById(R.id.wallpaper), bitmap)
                }
            }
        }.start()

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.backup_restore)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, BackupFragment())
                .commit()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    class BackupFragment : PreferenceFragmentCompat() {

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)
            listView?.addItemDecoration(GroupedPreferenceDecoration(requireContext()))
        }


        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val screen: PreferenceScreen = preferenceManager.createPreferenceScreen(requireContext())
            preferenceScreen = screen

            val layoutRepository = LayoutRepository(requireContext())

            screen.addPreference(Preference(requireContext()).apply {
                key = "backup_share"
                icon = ContextCompat.getDrawable(requireContext(), R.drawable.settings_ic_share)
                title = getString(R.string.backup_share)
                summary = getString(R.string.backup_restore)
                setOnPreferenceClickListener {
                    val json = layoutRepository.exportJson()
                    if (json == null) {
                        Toast.makeText(requireContext(), R.string.backup_empty, Toast.LENGTH_SHORT).show()
                    } else {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        startActivity(Intent.createChooser(share, getString(R.string.backup_share)))
                    }
                    true
                }
            })

            screen.addPreference(Preference(requireContext()).apply {
                key = "backup_restore_clipboard"
                icon = ContextCompat.getDrawable(requireContext(), R.drawable.settings_ic_restore)
                title = getString(R.string.backup_restore_clipboard)
                setOnPreferenceClickListener {
                    val clipboard = requireContext()
                        .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val text = clipboard.primaryClip
                        ?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)
                        ?.coerceToText(requireContext())
                        ?.toString()
                        .orEmpty()
                    if (text.isBlank() || !layoutRepository.importJson(text)) {
                        Toast.makeText(requireContext(), R.string.restore_failed, Toast.LENGTH_SHORT).show()
                    } else {
                        markLauncherReload()
                        Toast.makeText(requireContext(), R.string.restore_success, Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            })

            screen.addPreference(Preference(requireContext()).apply {
                key = "reset_layout"
                icon = ContextCompat.getDrawable(requireContext(), R.drawable.settings_ic_reset_layout)
                title = getString(R.string.reset_layout)
                setOnPreferenceClickListener {
                    androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setMessage(R.string.reset_layout)
                        .setPositiveButton(R.string.ok) { _, _ ->
                            layoutRepository.clearLayout()
                            markLauncherReload()
                            Toast.makeText(requireContext(), R.string.layout_reset, Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                    true
                }
            })
        }

        private fun markLauncherReload() {
            requireContext()
                .getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("reload_layout", true)
                .apply()
        }
    }
}
