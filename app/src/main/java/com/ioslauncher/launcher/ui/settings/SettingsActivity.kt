package com.ioslauncher.launcher.ui.settings

import android.content.ClipboardManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.ImageView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ioslauncher.launcher.util.ThemePalette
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
import android.view.ViewGroup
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
import com.ioslauncher.launcher.util.LeaGlassBackdrop
import com.ioslauncher.launcher.util.WallpaperPreview

class SettingsActivity : AppCompatActivity() {

    private companion object {
        const val KEY_SIDEBAR_SELECTED = "sidebar_selected"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The Material U theme carries its own Material accent/preference palette;
        // the iOS styling stays untouched and remains the default.
        if (LauncherTheme.current(this) == LauncherThemeId.MATERIAL) {
            setTheme(R.style.Theme_IOSLauncher_Settings_Material)
        }
        setContentView(R.layout.activity_settings_main)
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
        // Tablets single-pane: centre the settings column and header
        // instead of stretching the cards across the whole width. In the
        // two-pane landscape layout the detail pane gets the full width
        // (like the iPad Settings detail column), so no centring there.
        val twoPane = findViewById<RecyclerView>(R.id.sidebar_list) != null
        if (!twoPane) {
            ResponsiveLayout.applyCenteredPadding(findViewById(R.id.settings_container), 680, 0f)
            ResponsiveLayout.applyCenteredMargins(findViewById(R.id.toolbar_glass), 680, 14f)
        }
        Thread {
            val bitmap = WallpaperPreview.load(this)
            runOnUiThread {
                if (!isDestroyed) {
                    WallpaperPreview.show(findViewById(R.id.wallpaper), bitmap)
                    LeaGlassBackdrop.update(bitmap)
                }
            }
        }.start()

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = getString(R.string.settings_title)

        val sidebarList = findViewById<RecyclerView>(R.id.sidebar_list)
        if (twoPane && sidebarList != null) {
            // iPad-style two-pane layout (tablet landscape): categories in
            // the sidebar, the selected section in the detail pane.
            supportActionBar?.setDisplayHomeAsUpEnabled(false)
            setupSidebar(sidebarList, savedInstanceState)
        } else {
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
            if (savedInstanceState == null) {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.settings_container, SettingsFragment())
                    .commit()
            }
            supportActionBar?.title = ""
            findViewById<android.widget.TextView>(R.id.settings_profile_version)?.text =
                getString(R.string.version_format, runCatching {
                    packageManager.getPackageInfo(packageName, 0).versionName
                }.getOrNull() ?: "")
            findViewById<View>(R.id.settings_hero)?.post { bindSettingsChrome(0) }
        }
    }

    private fun bindSettingsChrome(attempt: Int) {
        val list = findSettingsList()
        if (list == null) {
            if (attempt < 12) {
                findViewById<View>(R.id.settings_hero)?.postDelayed({ bindSettingsChrome(attempt + 1) }, 40)
            }
            return
        }
        val hero = findViewById<View>(R.id.settings_hero)
        val largeTitle = findViewById<android.widget.TextView>(R.id.settings_large_title)
        val search = findViewById<android.widget.EditText>(R.id.settings_search)
        val toolbarGlass = findViewById<View>(R.id.toolbar_glass)
        toolbarGlass?.alpha = 0.35f
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val collapsed = recyclerView.computeVerticalScrollOffset() > 24
                largeTitle?.animate()?.cancel()
                largeTitle?.alpha = if (collapsed) 0f else 1f
                largeTitle?.visibility = if (collapsed) View.GONE else View.VISIBLE
                findViewById<View>(R.id.settings_eyebrow)?.visibility =
                    if (collapsed) View.GONE else View.VISIBLE
                toolbarGlass?.alpha = if (collapsed) 1f else 0.35f
                supportActionBar?.title = if (collapsed) getString(R.string.settings_title) else ""
                hero?.translationY = 0f
            }
        })
        search?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterSettings(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        styleVisibleSettingsRows(list)
        list.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                styleSettingsRow(view)
            }
            override fun onChildViewDetachedFromWindow(view: View) {}
        })
    }

    private fun findSettingsList(): RecyclerView? {
        val container = findViewById<ViewGroup>(R.id.settings_container) ?: return null
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child is RecyclerView) return child
            if (child is ViewGroup) {
                for (j in 0 until child.childCount) {
                    val nested = child.getChildAt(j)
                    if (nested is RecyclerView) return nested
                }
            }
        }
        return null
    }

    private fun styleVisibleSettingsRows(list: RecyclerView) {
        for (i in 0 until list.childCount) styleSettingsRow(list.getChildAt(i))
    }

    fun collapseSettingsTitle(collapsed: Boolean) {
        val largeTitle = findViewById<android.widget.TextView>(R.id.settings_large_title)
        largeTitle?.visibility = if (collapsed) View.GONE else View.VISIBLE
        findViewById<View>(R.id.settings_eyebrow)?.visibility =
            if (collapsed) View.GONE else View.VISIBLE
        findViewById<View>(R.id.toolbar_glass)?.alpha = if (collapsed) 1f else 0.35f
        supportActionBar?.title = if (collapsed) getString(R.string.settings_title) else ""
    }

    fun styleSettingsRow(view: View) {
        val chevron = view.findViewById<View>(R.id.ios_chevron) ?: return
        val widget = view.findViewById<ViewGroup>(android.R.id.widget_frame)
        val hasSwitch = widget != null && widget.childCount > 0
        if (hasSwitch) {
            val toggle = widget?.getChildAt(0)
            if (toggle is androidx.appcompat.widget.SwitchCompat) {
                toggle.thumbTintList = null
                toggle.trackTintList = null
                toggle.thumbDrawable = ContextCompat.getDrawable(this, R.drawable.lea_toggle_thumb)
                toggle.trackDrawable = ContextCompat.getDrawable(this, R.drawable.lea_toggle_track)
                toggle.showText = false
                toggle.switchMinWidth = sidebarDp(46)
            }
        }
        if (!hasSwitch && chevron.visibility != View.VISIBLE) {
            chevron.visibility = View.VISIBLE
        }
        val summary = view.findViewById<android.widget.TextView>(android.R.id.summary)
        val value = view.findViewById<android.widget.TextView>(R.id.ios_value)
        val summaryText = summary?.text?.toString().orEmpty()
        if (value != null && summaryText.isNotBlank() && summaryText.length <= 28 && !summaryText.contains('\n')) {
            value.text = summaryText
            value.visibility = View.VISIBLE
            value.setBackgroundResource(R.drawable.lea_value_chip)
            summary?.visibility = View.GONE
            chevron.visibility = View.GONE
        }
    }

    private fun filterSettings(query: String) {
        val fragment = supportFragmentManager.findFragmentById(R.id.settings_container) as? SettingsFragment
        fragment?.filter(query)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }


    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SIDEBAR_SELECTED, sidebarSelected)
    }

    private data class SidebarCategory(
        val key: String,
        val titleRes: Int,
        val iconRes: Int
    )

    private val sidebarCategories = listOf(
        SidebarCategory("general", R.string.settings_general, R.drawable.settings_ic_language),
        SidebarCategory("appearance", R.string.settings_appearance, R.drawable.settings_ic_theme),
        SidebarCategory("behaviour", R.string.settings_behaviour, R.drawable.settings_ic_grid),
        SidebarCategory("notifications", R.string.settings_notifications, R.drawable.settings_ic_badges),
        SidebarCategory("apps", R.string.settings_apps, R.drawable.settings_ic_custom_icons),
        SidebarCategory("backup", R.string.settings_backup, R.drawable.settings_ic_backup),
        SidebarCategory("about", R.string.settings_about, R.drawable.settings_ic_about)
    )

    private var sidebarSelected = 0

    private fun sidebarDp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun setupSidebar(list: RecyclerView, savedInstanceState: Bundle?) {
        val palette = LauncherTheme.palette(this)
        findViewById<View>(R.id.sidebar)?.setBackgroundColor(palette.settingsCardFill)
        findViewById<View>(R.id.sidebar_divider)?.setBackgroundColor(palette.hairline)
        findViewById<View>(R.id.sidebar)?.let { sidebar ->
            ViewCompat.setOnApplyWindowInsetsListener(sidebar) { v, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(v.paddingLeft, bars.top, v.paddingRight, bars.bottom)
                insets
            }
        }
        sidebarSelected = savedInstanceState?.getInt(KEY_SIDEBAR_SELECTED, 0) ?: 0
        val adapter = SidebarCategoryAdapter(palette) { index ->
            sidebarSelected = index
            val item = sidebarCategories[index]
            supportActionBar?.title = getString(item.titleRes)
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, SettingsFragment.newInstance(item.key))
                .commit()
        }
        adapter.selected = sidebarSelected
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        list.itemAnimator = null
        supportActionBar?.title = getString(sidebarCategories[sidebarSelected].titleRes)
        if (savedInstanceState == null) {
            val item = sidebarCategories[sidebarSelected]
            supportFragmentManager.beginTransaction()
                .replace(R.id.settings_container, SettingsFragment.newInstance(item.key))
                .commit()
        }
    }

    private inner class SidebarCategoryAdapter(
        private val palette: ThemePalette,
        private val onSelect: (Int) -> Unit
    ) : RecyclerView.Adapter<SidebarCategoryAdapter.RowHolder>() {

        var selected = 0

        inner class RowHolder(
            val root: LinearLayout,
            val icon: ImageView,
            val label: TextView
        ) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RowHolder {
            val root = LinearLayout(parent.context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(sidebarDp(12), sidebarDp(10), sidebarDp(12), sidebarDp(10))
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = sidebarDp(4) }
            }
            val icon = ImageView(parent.context).apply {
                layoutParams = LinearLayout.LayoutParams(sidebarDp(29), sidebarDp(29))
            }
            val label = TextView(parent.context).apply {
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(palette.textPrimary)
                layoutParams = LinearLayout.LayoutParams(
                    RecyclerView.LayoutParams.WRAP_CONTENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = sidebarDp(14) }
            }
            root.addView(icon)
            root.addView(label)
            return RowHolder(root, icon, label)
        }

        override fun onBindViewHolder(holder: RowHolder, position: Int) {
            val item = sidebarCategories[position]
            holder.icon.setImageResource(item.iconRes)
            holder.label.text = holder.root.context.getString(item.titleRes)
            val isSelected = position == selected
            holder.root.background = if (isSelected) {
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = sidebarDp(10).toFloat()
                    if (palette.theme == LauncherThemeId.MATERIAL) {
                        // M3 navigation rail/drawer selection: tonal pill.
                        setColor(palette.pillFill)
                    } else {
                        setColor(
                            Color.argb(
                                56,
                                Color.red(palette.accent),
                                Color.green(palette.accent),
                                Color.blue(palette.accent)
                            )
                        )
                    }
                }
            } else {
                ColorDrawable(Color.TRANSPARENT)
            }
            holder.label.setTextColor(
                if (isSelected && palette.theme == LauncherThemeId.MATERIAL) {
                    0xFFD3E3FD.toInt() // onPrimaryContainer
                } else {
                    palette.textPrimary
                }
            )
            holder.root.setOnClickListener {
                selected = position
                notifyDataSetChanged()
                onSelect(position)
            }
        }

        override fun getItemCount(): Int = sidebarCategories.size
    }

    class SettingsFragment : PreferenceFragmentCompat() {

        companion object {
            private const val ARG_CATEGORY = "category_key"

            /** Full settings screen (phones, tablet portrait) when
             *  [categoryKey] is null; a single category section in the
             *  tablet two-pane layout otherwise. */
            fun newInstance(categoryKey: String?): SettingsFragment =
                SettingsFragment().apply {
                    arguments = Bundle().apply { putString(ARG_CATEGORY, categoryKey) }
                }
        }

        private fun categoryTitleRes(key: String): Int = when (key) {
            "general" -> R.string.settings_general
            "appearance" -> R.string.settings_appearance
            "behaviour" -> R.string.settings_behaviour
            "notifications" -> R.string.settings_notifications
            "apps" -> R.string.settings_apps
            "backup" -> R.string.settings_backup
            "about" -> R.string.settings_about
            else -> R.string.settings_title
        }

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)
            listView?.addItemDecoration(GroupedPreferenceDecoration(requireContext()))
            listView?.clipToPadding = false
            listView?.setPadding(0, 0, 0, (24 * resources.displayMetrics.density).toInt())
            listView?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    (activity as? SettingsActivity)?.collapseSettingsTitle(
                        recyclerView.computeVerticalScrollOffset() > 24
                    )
                }
            })
            listView?.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) {
                    (activity as? SettingsActivity)?.styleSettingsRow(view)
                }
                override fun onChildViewDetachedFromWindow(view: View) {}
            })
            listView?.post {
                val list = listView ?: return@post
                for (i in 0 until list.childCount) {
                    (activity as? SettingsActivity)?.styleSettingsRow(list.getChildAt(i))
                }
            }
        }

        fun filter(query: String) {
            val screen = preferenceScreen ?: return
            val needle = query.trim().lowercase()
            fun matches(preference: Preference): Boolean {
                if (needle.isEmpty()) return true
                val title = preference.title?.toString()?.lowercase().orEmpty()
                val summary = preference.summary?.toString()?.lowercase().orEmpty()
                return title.contains(needle) || summary.contains(needle)
            }
            for (i in 0 until screen.preferenceCount) {
                val child = screen.getPreference(i)
                if (child is androidx.preference.PreferenceCategory) {
                    var any = false
                    for (j in 0 until child.preferenceCount) {
                        val row = child.getPreference(j)
                        val visible = matches(row)
                        row.isVisible = visible
                        if (visible) any = true
                    }
                    child.isVisible = needle.isEmpty() || any
                } else {
                    child.isVisible = matches(child)
                }
            }
        }


        private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) setWallpaper(uri)
        }

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            // The launcher reads every setting from "launcher_prefs"; storing
            // them in the default file would silently disconnect the switches.
            preferenceManager.sharedPreferencesName = "launcher_prefs"
            preferenceManager.sharedPreferencesMode = Context.MODE_PRIVATE
            val effectiveRootKey = arguments?.getString(ARG_CATEGORY) ?: rootKey
            if (effectiveRootKey == null) {
                // Phones show every group on one page, iOS Settings style.
                setPreferencesFromResource(R.xml.preferences_phone, null)
            } else {
                setPreferencesFromResource(R.xml.preferences, effectiveRootKey)
            }

            // Full-list mode: category rows swap in their category screen
            // (the two-pane sidebar selects categories directly instead).
            if (false && effectiveRootKey == null) {
                preferenceScreen?.let { screen ->
                    for (i in 0 until screen.preferenceCount) {
                        val child = screen.getPreference(i)
                        if (child is PreferenceScreen) {
                            val categoryKey = child.key
                            child.setOnPreferenceClickListener {
                                val host = activity as? SettingsActivity
                                host?.supportFragmentManager?.beginTransaction()
                                    ?.replace(
                                        R.id.settings_container,
                                        newInstance(categoryKey)
                                    )
                                    ?.addToBackStack(null)
                                    ?.commit()
                                true
                            }
                        }
                    }
                }
            }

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

            findPreference<Preference>("material_icon_color")?.apply {
                updateTintSummary()
                setOnPreferenceClickListener {
                    showMaterialTintDialog()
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
                // Exactly the three essentials. Older values (auto, the
                // removed built-in pack, system, external packs) migrate
                // once: PlagueSur for auto/builtin, Material U otherwise.
                fun migrate(value: String?): String = when (value) {
                    "lea", "plaguesur", "materialu", "legacy" -> value
                    "system" -> "materialu"
                    else -> "lea"
                }
                val current = migrate(preference.value)
                if (current != preference.value) preference.value = current
                fun labelFor(value: String?): String {
                    val index = preference.entryValues.indexOfFirst { it.toString() == value }
                    return if (index >= 0) preference.entries.getOrNull(index)?.toString().orEmpty()
                    else preference.entries.firstOrNull()?.toString().orEmpty()
                }
                preference.summary = labelFor(current)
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
            // Single-pane only: keep the toolbar title and back affordance
            // in sync with the visible screen (full list vs. category).
            val host = activity as? SettingsActivity
            if (host != null && host.findViewById<View>(R.id.sidebar_list) == null) {
                val categoryKey = arguments?.getString(ARG_CATEGORY)
                host.supportActionBar?.title = if (categoryKey == null) {
                    getString(R.string.settings_title)
                } else {
                    getString(categoryTitleRes(categoryKey))
                }
                host.supportActionBar?.setDisplayHomeAsUpEnabled(categoryKey != null)
            }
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

        private fun updateTintSummary() {
            val prefs = requireContext()
                .getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
            val value = prefs.getString(LauncherTheme.PREF_TINT, "auto") ?: "auto"
            val names = resources.getStringArray(R.array.material_tint_names)
            val values = resources.getStringArray(R.array.material_tint_values)
            val index = values.indexOfFirst { it.toString() == value }
            findPreference<Preference>("material_icon_color")?.summary =
                if (index >= 0) names[index] else getString(R.string.material_icon_color_summary)
        }

        /** Colour choice for Material U icons: automatic dynamic colour
         *  from the system wallpaper, or one of the fixed tonal presets.
         *  Picking a colour re-skins the Material U theme accent and all
         *  tinted icons at once (settings recreate; the launcher picks the
         *  new tint up in onResume). */
        private fun showMaterialTintDialog() {
            val context = requireContext()
            val palette = LauncherTheme.palette(context)
            val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
            val current = prefs.getString(LauncherTheme.PREF_TINT, "auto") ?: "auto"
            val names = resources.getStringArray(R.array.material_tint_names)
            val values = resources.getStringArray(R.array.material_tint_values)
            var dialog: android.app.Dialog? = null

            val card = IosSheets.card(context)
            card.addView(IosSheets.title(context, getString(R.string.material_icon_color)))
            // Explicit 1dp height: a wrap_height plain View measures to
            // the full remaining height in this dialog and would push
            // every row below the fold.
            card.addView(
                IosSheets.hairline(context),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(1)
                )
            )
            values.forEachIndexed { index, rawValue ->
                val value = rawValue.toString()
                val swatch = if (value == "auto") {
                    LauncherTheme.materialIconTint(context)
                } else {
                    try {
                        Color.parseColor(value)
                    } catch (_: Exception) {
                        palette.accent
                    }
                }
                if (index > 0) {
                    card.addView(
                        IosSheets.hairline(context),
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dpToPx(1)
                        )
                    )
                }
                card.addView(
                    tintRow(context, names[index], swatch, value == current, palette) {
                        prefs.edit().putString(LauncherTheme.PREF_TINT, value).apply()
                        LauncherTheme.invalidateTintCache()
                        updateTintSummary()
                        dialog?.dismiss()
                        Handler(Looper.getMainLooper()).post {
                            if (isAdded) requireActivity().recreate()
                        }
                    },
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            val root = IosSheets.root(context)
            root.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            root.addView(IosSheets.spacer(context))
            root.addView(
                IosSheets.standalone(context, getString(R.string.cancel)) {
                    dialog?.dismiss()
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            dialog = IosSheets.show(context, root)
        }

        private fun tintRow(
            context: Context,
            label: String,
            swatch: Int,
            selected: Boolean,
            palette: ThemePalette,
            onClick: () -> Unit
        ): TextView = TextView(context).apply {
            text = if (selected) "$label  \u2713" else label
            textSize = 16f
            setTextColor(palette.textPrimary)
            gravity = Gravity.CENTER_VERTICAL
            minHeight = dpToPx(54)
            setPadding(dpToPx(18), 0, dpToPx(18), 0)
            val dot = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(swatch)
                setStroke(dpToPx(1), palette.cardStroke)
                setBounds(0, 0, dpToPx(30), dpToPx(30))
            }
            setCompoundDrawables(dot, null, null, null)
            compoundDrawablePadding = dpToPx(14)
            setOnClickListener { onClick() }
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
                    LeaGlassBackdrop.update(bitmap)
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
                    LeaGlassBackdrop.update(bitmap)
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
