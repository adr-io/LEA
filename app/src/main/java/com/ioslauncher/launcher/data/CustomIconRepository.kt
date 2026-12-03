package com.ioslauncher.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Log
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.min

/**
 * Own icon set support: the user can assign an image to any app and export or
 * import the whole set as a ZIP file (one PNG per package).
 *
 * Files live in the app's private storage, so no storage permission is needed.
 */
class CustomIconRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
    private val iconDir: File
        get() = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun version(): Int = prefs.getInt(KEY_VERSION, 0)

    fun packages(): Set<String> =
        prefs.getStringSet(KEY_PACKAGES, emptySet()).orEmpty().toSet()

    fun hasIcon(packageName: String): Boolean =
        iconFile(packageName)?.isFile == true

    fun loadIcon(packageName: String): Drawable? {
        val file = iconFile(packageName)?.takeIf { it.isFile } ?: return null
        val bitmap = try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        } ?: return null
        return BitmapDrawable(context.resources, bitmap)
    }

    fun saveIcon(packageName: String, uri: Uri): Boolean {
        val bitmap = decodeSquare(uri, ICON_SIZE) ?: return false
        val file = iconFile(packageName) ?: return false
        return try {
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            addPackage(packageName)
            bumpVersion()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not save custom icon for $packageName", e)
            false
        }
    }

    fun removeIcon(packageName: String): Boolean {
        val removed = iconFile(packageName)?.delete() == true
        if (removed || hasIconRecord(packageName)) {
            val set = packages().toMutableSet()
            set.remove(packageName)
            prefs.edit().putStringSet(KEY_PACKAGES, set).apply()
            bumpVersion()
        }
        return removed
    }

    fun clearAll() {
        iconDir.listFiles()?.forEach { it.delete() }
        prefs.edit()
            .remove(KEY_PACKAGES)
            .putInt(KEY_VERSION, version() + 1)
            .apply()
    }

    fun exportZip(uri: Uri): Boolean {
        val packages = packages().filter { hasIcon(it) }.sorted()
        if (packages.isEmpty()) return false
        return try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                ZipOutputStream(output.buffered()).use { zip ->
                    packages.forEach { pkg ->
                        val file = iconFile(pkg) ?: return@forEach
                        zip.putNextEntry(ZipEntry("$pkg.png"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                    zip.putNextEntry(ZipEntry(MANIFEST_NAME))
                    val manifest = JSONObject()
                        .put("format", 1)
                        .put("app", context.packageName)
                        .put("count", packages.size)
                        .toString()
                    zip.write(manifest.toByteArray())
                    zip.closeEntry()
                }
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not export custom icons", e)
            false
        }
    }

    /** Imports PNG files named after their package (`com.example.app.png`). */
    fun importZip(uri: Uri): Int {
        var imported = 0
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input.buffered()).use { zip ->
                    var entry: ZipEntry? = zip.nextEntry
                    var inspected = 0
                    while (entry != null && inspected < MAX_ENTRIES) {
                        inspected++
                        val name = entry.name
                        if (!entry.isDirectory && name.lowercase().endsWith(".png")) {
                            val packageName = name.substringAfterLast('/').removeSuffix(".png")
                            if (safeName(packageName) != null) {
                                val bitmap = BitmapFactory.decodeStream(zip)
                                if (bitmap != null) {
                                    val scaled = scaleToSquare(bitmap, ICON_SIZE)
                                    val file = iconFile(packageName)
                                    if (file != null) {
                                        file.outputStream().use {
                                            scaled.compress(Bitmap.CompressFormat.PNG, 100, it)
                                        }
                                        addPackage(packageName)
                                        imported++
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not import custom icons", e)
        }
        if (imported > 0) bumpVersion()
        return imported
    }

    private fun iconFile(packageName: String): File? {
        val name = safeName(packageName) ?: return null
        return File(iconDir, "$name.png")
    }

    private fun safeName(packageName: String): String? {
        val cleaned = packageName.trim()
        if (cleaned.isEmpty() || cleaned.length > 150 || cleaned.contains("..")) return null
        return cleaned.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }

    private fun hasIconRecord(packageName: String): Boolean =
        packageName in packages()

    private fun addPackage(packageName: String) {
        val set = packages().toMutableSet()
        set.add(packageName)
        prefs.edit().putStringSet(KEY_PACKAGES, set).apply()
    }

    private fun bumpVersion() {
        prefs.edit().putInt(KEY_VERSION, version() + 1).apply()
    }

    private fun decodeSquare(uri: Uri, size: Int): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val source = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null
            scaleToSquare(source, size)
        } catch (e: Exception) {
            Log.w(TAG, "Could not decode icon $uri", e)
            null
        }
    }

    private fun scaleToSquare(source: Bitmap, size: Int): Bitmap {
        val side = min(source.width, source.height)
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val square = if (side == source.width && side == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, x, y, side, side)
        }
        return if (square.width == size && square.height == size) {
            square
        } else {
            Bitmap.createScaledBitmap(square, size, size, true)
        }
    }

    private companion object {
        const val TAG = "CustomIconRepository"
        const val DIR_NAME = "custom_icons"
        const val KEY_PACKAGES = "custom_icon_packages"
        const val KEY_VERSION = "custom_icons_version"
        const val MANIFEST_NAME = "manifest.json"
        const val ICON_SIZE = 512
        const val MAX_ENTRIES = 5000
    }
}
