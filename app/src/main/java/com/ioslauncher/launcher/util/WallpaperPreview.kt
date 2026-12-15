package com.ioslauncher.launcher.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Point
import android.net.Uri
import android.view.View
import android.widget.ImageView
import com.ioslauncher.launcher.util.ImageUtils

/**
 * Loads the launcher's current wallpaper (custom URI or system wallpaper) so
 * screens like the settings can show the same background and use it as the
 * Liquid Glass backdrop.
 */
object WallpaperPreview {

    fun load(context: Context): Bitmap? {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val uri = prefs.getString("wallpaper_uri", null)
        if (!uri.isNullOrEmpty()) {
            return try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } catch (_: Throwable) {
                // Includes OutOfMemoryError on low-memory tablets.
                null
            }
        }
        return try {
            val manager = WallpaperManager.getInstance(context)
            manager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)?.let { pfd ->
                try {
                    BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor)
                } finally {
                    runCatching { pfd.close() }
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /** Scales [bitmap] to the screen and shows it in [view]; no-op if null. */
    fun show(view: ImageView, bitmap: Bitmap?) {
        if (bitmap == null) return
        val size = Point(
            view.resources.displayMetrics.widthPixels,
            view.resources.displayMetrics.heightPixels
        )
        val scaled = try {
            if (bitmap.width > size.x * 1.5f || bitmap.height > size.y * 1.5f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * 0.5f).toInt().coerceAtLeast(1),
                    (bitmap.height * 0.5f).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== bitmap) bitmap.recycle() }
            } else {
                bitmap
            }
        } catch (_: Throwable) {
            // Low-memory tablets: fall back to the unscaled bitmap; the
            // ImageView centre-crops it instead of crashing the settings.
            bitmap
        }
        // Soften the backdrop so the translucent glass cards and the liquid
        // glass header read as one frosted surface. The radius stays moderate:
        // a full wash-out made the settings page feel grey and disconnected
        // from the launcher's colourful blurred wallpaper.
        val blurred = try {
            ImageUtils.blur(scaled, size.y / 55)
        } catch (_: Throwable) {
            scaled
        }
        val canvas = android.graphics.Canvas(blurred)
        canvas.drawColor(0x14000000) // 8% dark scrim, keeps the colours vivid
        view.setImageBitmap(blurred)
        view.visibility = View.VISIBLE
    }
}
