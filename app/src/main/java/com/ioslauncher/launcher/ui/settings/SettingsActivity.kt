package com.ioslauncher.launcher.ui.settings

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Switch
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreferenceCompat
import androidx.preference.ListPreference
import com.ioslauncher.launcher.LauncherApplication
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.util.ExtensionsKt.hideSystemBars

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars(window)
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
            
            // Wallpaper
            findPreference<Preference>("wallpaper")?.setOnPreferenceClickListener {
                val intent = Intent(Intent.ACTION_SET_WALLPAPER)
                startActivity(intent)
                true
            }
            
            // Grid size
            findPreference<ListPreference>("grid_size")?.setOnPreferenceChangeListener { _, newValue ->
                // Apply grid size change
                true
            }
            
            // Icon size
            findPreference<ListPreference>("icon_size")?.setOnPreferenceChangeListener { _, newValue ->
                // Apply icon size change
                true
            }
            
            // Animation speed
            findPreference<ListPreference>("animation_speed")?.setOnPreferenceChangeListener { _, newValue ->
                // Apply animation speed change
                true
            }
            
            // Show search bar
            findPreference<SwitchPreferenceCompat>("show_search_bar")?.setOnPreferenceChangeListener { _, newValue ->
                // Toggle search bar visibility
                true
            }
            
            // App suggestions
            findPreference<SwitchPreferenceCompat>("app_suggestions")?.setOnPreferenceChangeListener { _, newValue ->
                // Toggle app suggestions
                true
            }
            
            // Hidden apps
            findPreference<Preference>("hidden_apps")?.setOnPreferenceClickListener {
                startActivity(Intent(this@SettingsFragment.requireContext(), HiddenAppsActivity::class.java))
                true
            }
            
            // Backup & Restore
            findPreference<Preference>("backup_restore")?.setOnPreferenceClickListener {
                startActivity(Intent(this@SettingsFragment.requireContext(), BackupRestoreActivity::class.java))
                true
            }
            
            // About
            findPreference<Preference>("about")?.setOnPreferenceClickListener {
                showAboutDialog()
                true
            }
        }
        
        private fun showAboutDialog() {
            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.app_name)
                .setMessage(getString(R.string.version))
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }
}