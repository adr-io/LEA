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
            } catch (_: Exception) {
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
        } catch (_: Exception) {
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
        val scaled = if (bitmap.width > size.x * 1.5f || bitmap.height > size.y * 1.5f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * 0.5f).toInt().coerceAtLeast(1),
                (bitmap.height * 0.5f).toInt().coerceAtLeast(1),
                true
            ).also { if (it !== bitmap) bitmap.recycle() }
        } else {
            bitmap
        }
        // Soften the backdrop so the translucent glass cards and the liquid
        // glass header read as one frosted surface instead of floating boxes,
        // and dim it slightly so white header text stays legible over the
        // bright upper areas (HIG: control contrast).
        val blurred = try {
            ImageUtils.blur(scaled, size.y / 24)
        } catch (_: Exception) {
            scaled
        }
        val canvas = android.graphics.Canvas(blurred)
        canvas.drawColor(0x26000000) // 15% dark scrim
        view.setImageBitmap(blurred)
        view.visibility = View.VISIBLE
    }
}
