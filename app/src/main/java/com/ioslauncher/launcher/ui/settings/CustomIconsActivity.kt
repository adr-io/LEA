package com.ioslauncher.launcher.ui.settings

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.data.CustomIconRepository
import com.ioslauncher.launcher.util.GlassUi
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
import com.ioslauncher.launcher.util.ResponsiveLayout
import com.ioslauncher.launcher.util.ScreenEdges
import com.ioslauncher.launcher.util.WallpaperPreview
import com.ioslauncher.launcher.ui.view.SquircleIconDrawable
import java.util.Locale

/**
 * Editor for a complete custom icon set: assign an image per app, reset single
 * icons, and export/import the whole set as a ZIP (one PNG per package name).
 */
class CustomIconsActivity : AppCompatActivity() {

    data class Item(
        val label: String,
        val packageName: String,
        val icon: Drawable?,
        val custom: Boolean
    )

    private lateinit var repository: CustomIconRepository
    private lateinit var adapter: IconAdapter
    private lateinit var search: EditText
    private val allItems = mutableListOf<Item>()
    private var pendingPackage: String? = null

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val packageName = pendingPackage
            pendingPackage = null
            if (uri == null || packageName == null) return@registerForActivityResult
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Not every provider supports persistable grants.
            }
            Toast.makeText(this, R.string.custom_icon_saving, Toast.LENGTH_SHORT).show()
            Thread {
                val saved = repository.saveIcon(packageName, uri)
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    Toast.makeText(
                        this,
                        if (saved) R.string.custom_icon_saved else R.string.custom_icon_save_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                    loadApps()
                }
            }.start()
        }

    private val exportZip =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Ignore.
            }
            Thread {
                val exported = repository.exportZip(uri)
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    Toast.makeText(
                        this,
                        if (exported) R.string.custom_icons_exported
                        else R.string.custom_icons_export_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }.start()
        }

    private val importZip =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Ignore.
            }
            Toast.makeText(this, R.string.custom_icons_importing, Toast.LENGTH_SHORT).show()
            Thread {
                val count = repository.importZip(uri)
                runOnUiThread {
                    if (isFinishing) return@runOnUiThread
                    Toast.makeText(
                        this,
                        if (count > 0) getString(R.string.custom_icons_imported, count)
                        else getString(R.string.custom_icons_import_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                    loadApps()
                }
            }.start()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (LauncherTheme.current(this) == LauncherThemeId.MATERIAL) {
            setTheme(R.style.Theme_IOSLauncher_Settings_Material)
        }
        setContentView(R.layout.activity_custom_icons)
        ScreenEdges.apply(this, findViewById(R.id.content_column), findViewById(R.id.icon_list))
        val themePalette = LauncherTheme.palette(this)
        GlassUi.prepare(
            findViewById(R.id.toolbar_glass),
            themePalette.toolbarRadiusDp,
            addSheen = true, adaptive = true, tintColor = themePalette.glassTint
        )
        GlassUi.prepare(
            findViewById(R.id.search_glass),
            themePalette.suggestionsRadiusDp,
            addSheen = true, adaptive = true, tintColor = themePalette.glassTint
        )
        // Tablets: centre the list and headers within 680dp.
        ResponsiveLayout.applyCenteredPadding(findViewById(R.id.icon_list), 680, 0f)
        ResponsiveLayout.applyCenteredMargins(findViewById(R.id.toolbar_glass), 680, 14f)
        ResponsiveLayout.applyCenteredMargins(findViewById(R.id.search_glass), 680, 14f)
        Thread {
            val bitmap = WallpaperPreview.load(this)
            runOnUiThread {
                if (!isDestroyed) {
                    WallpaperPreview.show(findViewById(R.id.wallpaper), bitmap)
                }
            }
        }.start()

        repository = CustomIconRepository(this)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.custom_icons)

        search = findViewById(R.id.icon_search)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) =
                Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) =
                Unit

            override fun afterTextChanged(s: Editable?) {
                adapter.applyFilter(s?.toString().orEmpty())
            }
        })

        val list = findViewById<ListView>(R.id.icon_list)
        list.emptyView = findViewById(R.id.icon_empty)
        list.clipToOutline = true
        adapter = IconAdapter()
        list.adapter = adapter

        findViewById<View>(R.id.icon_import).setOnClickListener {
            importZip.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
        }
        findViewById<View>(R.id.icon_export).setOnClickListener {
            if (repository.packages().isEmpty()) {
                Toast.makeText(this, R.string.custom_icons_export_empty, Toast.LENGTH_SHORT).show()
            } else {
                exportZip.launch("lea-icons.zip")
            }
        }
        findViewById<View>(R.id.icon_reset_all).setOnClickListener {
            if (repository.packages().isEmpty()) {
                Toast.makeText(this, R.string.custom_icons_export_empty, Toast.LENGTH_SHORT).show()
            } else {
                confirmResetAll()
            }
        }

        loadApps()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun loadApps() {
        val context = this
        Thread {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            val resolveInfos = pm.queryIntentActivities(intent, 0)
                        val iconPrefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
            val style = when {
                iconPrefs.getString("icon_pack", "plaguesur") == "legacy" ->
                    SquircleIconDrawable.STYLE_PLAIN
                LauncherTheme.current(context) == LauncherThemeId.MATERIAL ->
                    SquircleIconDrawable.STYLE_MATERIAL
                else -> SquircleIconDrawable.STYLE_GLASS
            }
            val tint = LauncherTheme.materialIconTint(context)

            val items = resolveInfos
                .asSequence()
                .mapNotNull { info ->
                    val activity = info.activityInfo ?: return@mapNotNull null
                    val packageName = activity.packageName
                    if (packageName == context.packageName) return@mapNotNull null
                    val custom = repository.hasIcon(packageName)
                    val base = if (custom) {
                        repository.loadIcon(packageName)
                    } else {
                        runCatching { info.loadIcon(pm) }.getOrNull()
                    }
                    Item(
                        label = runCatching { info.loadLabel(pm).toString() }
                            .getOrElse { packageName },
                        packageName = packageName,
                        icon = base?.let { SquircleIconDrawable(it, style, tint) },
                        custom = custom
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .toList()

            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                allItems.clear()
                allItems.addAll(items)
                adapter.applyFilter(search.text?.toString().orEmpty())
            }
        }.start()
    }

    private fun confirmReset(item: Item) {
        AlertDialog.Builder(this)
            .setTitle(R.string.custom_icon_reset)
            .setMessage(getString(R.string.custom_icon_reset_message, item.label))
            .setPositiveButton(R.string.remove) { _, _ ->
                repository.removeIcon(item.packageName)
                loadApps()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmResetAll() {
        AlertDialog.Builder(this)
            .setTitle(R.string.custom_icons_reset_all)
            .setMessage(R.string.custom_icons_reset_all_message)
            .setPositiveButton(R.string.remove) { _, _ ->
                repository.clearAll()
                loadApps()
                Toast.makeText(this, R.string.custom_icons_reset_done, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private inner class IconAdapter : BaseAdapter() {
        private val shown = mutableListOf<Item>()
        private val inflater = LayoutInflater.from(this@CustomIconsActivity)

        override fun getCount(): Int = shown.size

        override fun getItem(position: Int): Item? = shown.getOrNull(position)

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: inflater.inflate(
                R.layout.item_custom_icon,
                parent,
                false
            )
            val item = shown[position]
            view.findViewById<ImageView>(R.id.row_icon).setImageDrawable(item.icon)
            view.findViewById<TextView>(R.id.row_title).text = item.label
            view.findViewById<TextView>(R.id.row_subtitle).text = item.packageName
            view.findViewById<TextView>(R.id.row_badge).visibility =
                if (item.custom) View.VISIBLE else View.GONE

            val reset = view.findViewById<TextView>(R.id.row_reset)
            reset.visibility = if (item.custom) View.VISIBLE else View.GONE
            reset.setOnClickListener { confirmReset(item) }

            view.setOnClickListener {
                pendingPackage = item.packageName
                pickImage.launch(arrayOf("image/*"))
            }
            return view
        }

        fun applyFilter(query: String) {
            val needle = query.trim().lowercase(Locale.getDefault())
            shown.clear()
            if (needle.isEmpty()) {
                shown.addAll(allItems)
            } else {
                shown.addAll(allItems.filter {
                    it.label.lowercase(Locale.getDefault()).contains(needle) ||
                        it.packageName.lowercase(Locale.getDefault()).contains(needle)
                })
            }
            notifyDataSetChanged()
        }
    }
}
