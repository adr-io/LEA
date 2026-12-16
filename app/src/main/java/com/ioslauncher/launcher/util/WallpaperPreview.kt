package com.ioslauncher.launcher.util

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.widget.ImageView

/**
 * Loads the launcher's current wallpaper (custom URI or system wallpaper) so
 * screens like the settings can show the same background and use it as the
 * glass backdrop. Both sources are downsampled to the screen before decode.
 */
object WallpaperPreview {

    @SuppressLint("MissingPermission") // System wallpaper reads are skipped unless storage access was granted.
    fun load(context: Context): Bitmap? {
        val metrics = context.resources.displayMetrics
        val reqWidth = metrics.widthPixels.coerceAtLeast(1)
        val reqHeight = metrics.heightPixels.coerceAtLeast(1)
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val uri = prefs.getString("wallpaper_uri", null)
        if (!uri.isNullOrEmpty()) {
            return try {
                ImageUtils.decodeSampled(
                    { context.contentResolver.openInputStream(Uri.parse(uri)) },
                    reqWidth,
                    reqHeight
                )
            } catch (_: Throwable) {
                // Includes OutOfMemoryError on low-memory tablets.
                null
            }
        }
        return try {
            val manager = WallpaperManager.getInstance(context)
            val descriptor = manager.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
                ?: return null
            try {
                ImageUtils.decodeSampled(descriptor.fileDescriptor, reqWidth, reqHeight)
            } finally {
                runCatching { descriptor.close() }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /** Scales [bitmap] to the screen and shows it in [view]; no-op if null. */
    fun show(view: ImageView, bitmap: Bitmap?) {
        if (bitmap == null) return
        val size = android.graphics.Point(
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
        // Soften the backdrop so the translucent cards and the header read
        // as one surface. The radius stays moderate: a full wash-out made
        // the settings page feel grey and disconnected from the wallpaper.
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
