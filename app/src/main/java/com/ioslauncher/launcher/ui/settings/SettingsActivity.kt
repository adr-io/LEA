package com.ioslauncher.launcher.ui.settings

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.preference.CheckBoxPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreferenceCompat
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.HiddenAppsRepository
import com.ioslauncher.launcher.data.LayoutRepository
import com.ioslauncher.launcher.service.isNotificationAccessGranted

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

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

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)

            findPreference<Preference>("wallpaper")?.setOnPreferenceClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                } catch (_: Exception) {
                    Toast.makeText(requireContext(), R.string.wallpaper, Toast.LENGTH_SHORT).show()
                }
                true
            }

            findPreference<Preference>("notification_access")?.apply {
                summary = if (isNotificationAccessGranted(requireContext())) {
                    getString(R.string.notification_access_enabled)
                } else {
                    getString(R.string.notification_access_disabled)
                }
                setOnPreferenceClickListener {
                    try {
                        startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    } catch (_: Exception) {
                        Toast.makeText(requireContext(), R.string.notification_access, Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }

            findPreference<Preference>("hidden_apps")?.setOnPreferenceClickListener {
                startActivity(Intent(requireContext(), HiddenAppsActivity::class.java))
                true
            }

            findPreference<Preference>("backup_restore")?.setOnPreferenceClickListener {
                startActivity(Intent(requireContext(), BackupRestoreActivity::class.java))
                true
            }

            findPreference<Preference>("about")?.setOnPreferenceClickListener {
                showAboutDialog()
                true
            }

            // Keep the summaries of list preferences up to date.
            listOf("grid_size", "icon_size", "animation_speed").forEach { key ->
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

        private fun showAboutDialog() {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.app_name)
                .setMessage(
                    getString(R.string.version) + "\n\n" +
                        "Ein iOS-inspirierter Android-Launcher mit Liquid-Glass-Oberfläche."
                )
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }
}

/** Allows hiding apps from the home screen without uninstalling them. */
class HiddenAppsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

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
                    .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
                    .distinctBy { it.second }
                    .sortedBy { it.first.lowercase() }

                handler.post {
                    if (!isAdded) return@post
                    entries.forEach { (label, packageName) ->
                        val checkBox = CheckBoxPreference(context).apply {
                            title = label
                            summary = packageName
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
        setContentView(R.layout.activity_settings)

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

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val screen: PreferenceScreen = preferenceManager.createPreferenceScreen(requireContext())
            preferenceScreen = screen

            val layoutRepository = LayoutRepository(requireContext())

            screen.addPreference(Preference(requireContext()).apply {
                key = "backup_share"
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
                title = getString(R.string.reset_layout)
                setOnPreferenceClickListener {
                    androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setMessage(R.string.reset_layout)
                        .setPositiveButton(android.R.string.ok) { _, _ ->
                            layoutRepository.clearLayout()
                            markLauncherReload()
                            Toast.makeText(requireContext(), R.string.layout_reset, Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton(android.R.string.cancel, null)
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
