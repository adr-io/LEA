package com.ioslauncher.launcher.ui.view

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import java.util.Locale
import kotlin.math.min

/**
 * Original glass icon: one squircle, one soft gradient, one rounded glyph.
 * Glyphs are drawn here. They are not copies of another vendor's artwork.
 */
class GlassIconDrawable(
    private val packageName: String,
    private val label: String
) : Drawable() {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val glyphFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tile = RectF()
    private val squircle = Path()

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        if (bounds.isEmpty) return
        val size = min(bounds.width(), bounds.height()).toFloat()
        val left = bounds.left + (bounds.width() - size) / 2f
        val top = bounds.top + (bounds.height() - size) / 2f
        tile.set(left, top, left + size, top + size)
        val radius = size * 0.28f
        squircle.reset()
        squircle.addRoundRect(tile, radius, radius, Path.Direction.CW)

        val colors = specialPalette(packageName) ?: palette(packageName)
        fill.shader = LinearGradient(
            tile.left, tile.top, tile.right, tile.bottom,
            colors[0], colors[1], Shader.TileMode.CLAMP
        )
        canvas.drawPath(squircle, fill)

        sheen.shader = LinearGradient(
            tile.left, tile.top, tile.left, tile.top + size * 0.55f,
            0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP
        )
        canvas.drawPath(squircle, sheen)

        val inset = size * 0.28f
        val g = RectF(tile.left + inset, tile.top + inset, tile.right - inset, tile.bottom - inset)
        glyph.strokeWidth = size * 0.045f
        canvas.save()
        canvas.clipPath(squircle)
        drawGlyph(canvas, g, glyphFor(packageName, label))
        canvas.restore()
    }

    private fun drawGlyph(canvas: Canvas, g: RectF, kind: Glyph) {
        when (kind) {
            Glyph.STORE_GRID, Glyph.STORE_ARCH, Glyph.STORE_TRAY,
            Glyph.STORE_SOURCE, Glyph.STORE_TOOL, Glyph.STORE_PARCEL ->
                drawStore(canvas, g, kind)
            Glyph.CAM_SHUTTER, Glyph.CAM_RANGE, Glyph.CAM_COMPACT,
            Glyph.CAM_SQUARE, Glyph.CAM_RING, Glyph.CAM_BAR, Glyph.CAM_CLASSIC ->
                drawCamera(canvas, g, kind)
            Glyph.PHONE -> {
                val body = RectF(g.left + g.width() * 0.28f, g.top, g.right - g.width() * 0.28f, g.bottom)
                canvas.drawRoundRect(body, g.width() * 0.18f, g.width() * 0.18f, glyph)
                canvas.drawCircle(g.centerX(), g.bottom - g.height() * 0.16f, g.width() * 0.045f, glyphFill)
            }
            Glyph.CHAT -> {
                val body = RectF(g.left, g.top, g.right, g.bottom - g.height() * 0.16f)
                canvas.drawRoundRect(body, g.width() * 0.28f, g.width() * 0.28f, glyph)
                canvas.drawCircle(g.left + g.width() * 0.28f, g.bottom - g.height() * 0.08f, g.width() * 0.08f, glyphFill)
            }
            Glyph.CAMERA -> {
                canvas.drawRoundRect(g, g.width() * 0.22f, g.width() * 0.22f, glyph)
                canvas.drawCircle(g.centerX(), g.centerY() + g.height() * 0.04f, g.width() * 0.16f, glyph)
            }
            Glyph.GLOBE -> {
                canvas.drawCircle(g.centerX(), g.centerY(), g.width() * 0.34f, glyph)
                canvas.drawOval(
                    RectF(g.centerX() - g.width() * 0.14f, g.top + g.height() * 0.16f, g.centerX() + g.width() * 0.14f, g.bottom - g.height() * 0.16f),
                    glyph
                )
                canvas.drawLine(g.left + g.width() * 0.16f, g.centerY(), g.right - g.width() * 0.16f, g.centerY(), glyph)
            }
            Glyph.CLOCK -> {
                canvas.drawCircle(g.centerX(), g.centerY(), g.width() * 0.34f, glyph)
                canvas.drawLine(g.centerX(), g.centerY(), g.centerX(), g.top + g.height() * 0.28f, glyph)
                canvas.drawLine(g.centerX(), g.centerY(), g.right - g.width() * 0.28f, g.centerY(), glyph)
            }
            Glyph.CALENDAR -> {
                canvas.drawRoundRect(RectF(g.left, g.top + g.height() * 0.12f, g.right, g.bottom), g.width() * 0.16f, g.width() * 0.16f, glyph)
                canvas.drawLine(g.left, g.top + g.height() * 0.32f, g.right, g.top + g.height() * 0.32f, glyph)
                canvas.drawCircle(g.left + g.width() * 0.32f, g.top + g.height() * 0.08f, g.width() * 0.05f, glyphFill)
                canvas.drawCircle(g.right - g.width() * 0.32f, g.top + g.height() * 0.08f, g.width() * 0.05f, glyphFill)
            }
            Glyph.PHOTO -> {
                canvas.drawRoundRect(g, g.width() * 0.16f, g.width() * 0.16f, glyph)
                canvas.drawCircle(g.centerX(), g.centerY(), g.width() * 0.14f, glyph)
            }
            Glyph.GEAR -> {
                canvas.drawCircle(g.centerX(), g.centerY(), g.width() * 0.16f, glyph)
                canvas.drawCircle(g.centerX(), g.centerY(), g.width() * 0.32f, glyph)
            }
            Glyph.NOTE -> {
                canvas.drawCircle(g.left + g.width() * 0.32f, g.bottom - g.height() * 0.28f, g.width() * 0.1f, glyph)
                canvas.drawCircle(g.right - g.width() * 0.28f, g.bottom - g.height() * 0.4f, g.width() * 0.1f, glyph)
                canvas.drawLine(g.left + g.width() * 0.42f, g.bottom - g.height() * 0.28f, g.left + g.width() * 0.42f, g.top + g.height() * 0.18f, glyph)
                canvas.drawLine(g.right - g.width() * 0.18f, g.bottom - g.height() * 0.4f, g.right - g.width() * 0.18f, g.top + g.height() * 0.08f, glyph)
                canvas.drawLine(g.left + g.width() * 0.42f, g.top + g.height() * 0.18f, g.right - g.width() * 0.18f, g.top + g.height() * 0.08f, glyph)
            }
            Glyph.PIN -> {
                canvas.drawCircle(g.centerX(), g.top + g.height() * 0.32f, g.width() * 0.16f, glyph)
                val pin = Path().apply {
                    moveTo(g.centerX(), g.bottom)
                    lineTo(g.centerX() - g.width() * 0.12f, g.centerY())
                    lineTo(g.centerX() + g.width() * 0.12f, g.centerY())
                    close()
                }
                canvas.drawPath(pin, glyph)
            }
            Glyph.MAIL -> {
                canvas.drawRoundRect(g, g.width() * 0.14f, g.width() * 0.14f, glyph)
                canvas.drawLine(g.left, g.top + g.height() * 0.2f, g.centerX(), g.centerY(), glyph)
                canvas.drawLine(g.right, g.top + g.height() * 0.2f, g.centerX(), g.centerY(), glyph)
            }
            Glyph.MARK -> {
                val letter = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•"
                glyphFill.textAlign = Paint.Align.CENTER
                glyphFill.textSize = g.height() * 0.72f
                val baseline = g.centerY() - (glyphFill.descent() + glyphFill.ascent()) / 2f
                canvas.drawText(letter, g.centerX(), baseline, glyphFill)
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        glyph.alpha = alpha
        glyphFill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    /**
     * Store and camera marks are original metal-and-glass drawings.
     * They are not the trademarks of those apps.
     */
    private fun drawStore(canvas: Canvas, r: RectF, glyph: Glyph) {
        val metal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                r.left, r.top, r.left, r.bottom,
                0xFFF7F8FA.toInt(), 0xFF9AA3B0.toInt(), Shader.TileMode.CLAMP
            )
        }
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2C333C.toInt() }
        val gloss = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFFFFF }
        when (glyph) {
            Glyph.STORE_GRID -> {
                val gap = r.width() * 0.1f
                val cell = (r.width() - gap) / 2f
                for (row in 0..1) {
                    for (col in 0..1) {
                        val left = r.left + col * (cell + gap)
                        val top = r.top + row * (cell + gap)
                        val tile = RectF(left, top, left + cell, top + cell)
                        canvas.drawRoundRect(tile, cell * 0.22f, cell * 0.22f, metal)
                        canvas.drawRect(left, top, left + cell, top + cell * 0.28f, gloss)
                    }
                }
            }
            Glyph.STORE_ARCH -> {
                val arch = RectF(r.left, r.top, r.right, r.bottom - r.height() * 0.08f)
                canvas.drawRoundRect(arch, arch.width() * 0.5f, arch.height() * 0.62f, metal)
                canvas.drawRect(
                    r.left + r.width() * 0.22f, r.centerY(),
                    r.right - r.width() * 0.22f, r.bottom, dark
                )
                canvas.drawRect(r.left, r.top, r.right, r.top + r.height() * 0.16f, gloss)
            }
            Glyph.STORE_TRAY -> {
                val body = RectF(r.left, r.top + r.height() * 0.28f, r.right, r.bottom)
                canvas.drawRoundRect(body, r.width() * 0.12f, r.width() * 0.12f, metal)
                canvas.drawRoundRect(
                    RectF(r.left + r.width() * 0.12f, r.top, r.right - r.width() * 0.12f, r.top + r.height() * 0.22f),
                    r.width() * 0.08f, r.width() * 0.08f, dark
                )
            }
            Glyph.STORE_SOURCE -> {
                val tray = RectF(r.left, r.bottom - r.height() * 0.28f, r.right, r.bottom)
                canvas.drawRoundRect(tray, r.width() * 0.1f, r.width() * 0.1f, metal)
                val path = Path().apply {
                    moveTo(r.centerX(), r.top)
                    lineTo(r.right - r.width() * 0.12f, r.centerY())
                    lineTo(r.centerX() + r.width() * 0.12f, r.centerY())
                    lineTo(r.centerX() + r.width() * 0.12f, r.bottom - r.height() * 0.34f)
                    lineTo(r.centerX() - r.width() * 0.12f, r.bottom - r.height() * 0.34f)
                    lineTo(r.centerX() - r.width() * 0.12f, r.centerY())
                    lineTo(r.left + r.width() * 0.12f, r.centerY())
                    close()
                }
                canvas.drawPath(path, dark)
            }
            Glyph.STORE_TOOL -> {
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.18f, metal)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.08f, dark)
                canvas.drawRoundRect(
                    RectF(
                        r.centerX() - r.width() * 0.08f, r.top,
                        r.centerX() + r.width() * 0.08f, r.centerY()
                    ),
                    r.width() * 0.04f, r.width() * 0.04f, metal
                )
            }
            else -> {
                canvas.drawRoundRect(r, r.width() * 0.16f, r.width() * 0.16f, metal)
                canvas.drawRect(
                    r.centerX() - r.width() * 0.08f, r.top,
                    r.centerX() + r.width() * 0.08f, r.bottom, dark
                )
                canvas.drawRect(
                    r.left, r.centerY() - r.height() * 0.08f,
                    r.right, r.centerY() + r.height() * 0.08f, dark
                )
            }
        }
    }

    private fun drawCamera(canvas: Canvas, r: RectF, glyph: Glyph) {
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2A3038.toInt() }
        val lens = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                r.left, r.top, r.right, r.bottom,
                0xFF7EB6FF.toInt(), 0xFF243044.toInt(), Shader.TileMode.CLAMP
            )
        }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD7DCE3.toInt()
            style = Paint.Style.STROKE
            strokeWidth = r.width() * 0.06f
        }
        when (glyph) {
            Glyph.CAM_SHUTTER -> {
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.48f, body)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.28f, lens)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.36f, ring)
            }
            Glyph.CAM_RANGE -> {
                canvas.drawRoundRect(r, r.width() * 0.16f, r.width() * 0.16f, body)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.22f, lens)
                canvas.drawRect(
                    r.left + r.width() * 0.12f, r.top + r.height() * 0.12f,
                    r.right - r.width() * 0.12f, r.top + r.height() * 0.22f, ring
                )
            }
            Glyph.CAM_COMPACT -> {
                val compact = RectF(r.left, r.centerY() - r.height() * 0.28f, r.right, r.centerY() + r.height() * 0.28f)
                canvas.drawRoundRect(compact, r.width() * 0.2f, r.width() * 0.2f, body)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.16f, lens)
            }
            Glyph.CAM_SQUARE -> {
                canvas.drawRoundRect(r, r.width() * 0.08f, r.width() * 0.08f, body)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.24f, lens)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.32f, ring)
            }
            Glyph.CAM_RING -> {
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.46f, ring)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.30f, ring)
                canvas.drawCircle(r.centerX(), r.centerY(), r.width() * 0.12f, lens)
            }
            Glyph.CAM_BAR -> {
                val bar = RectF(r.left, r.centerY() - r.height() * 0.16f, r.right, r.centerY() + r.height() * 0.16f)
                canvas.drawRoundRect(bar, r.height() * 0.16f, r.height() * 0.16f, body)
                canvas.drawCircle(r.centerX() - r.width() * 0.22f, r.centerY(), r.width() * 0.1f, lens)
                canvas.drawCircle(r.centerX() + r.width() * 0.22f, r.centerY(), r.width() * 0.1f, lens)
            }
            else -> {
                canvas.drawRoundRect(r, r.width() * 0.18f, r.width() * 0.18f, body)
                canvas.drawCircle(r.centerX(), r.centerY() + r.height() * 0.06f, r.width() * 0.22f, lens)
            }
        }
    }

    private enum class Glyph {
        PHONE, CHAT, CAMERA, GLOBE, CLOCK, CALENDAR, PHOTO, GEAR, NOTE, PIN, MAIL, MARK,
        STORE_GRID, STORE_ARCH, STORE_TRAY, STORE_SOURCE, STORE_TOOL, STORE_PARCEL,
        CAM_SHUTTER, CAM_RANGE, CAM_COMPACT, CAM_SQUARE, CAM_RING, CAM_BAR, CAM_CLASSIC
    }

    companion object {
        private val tiles = arrayOf(
            intArrayOf(0xFF7EB6FF.toInt(), 0xFF5B8DEF.toInt()),
            intArrayOf(0xFF8FD3C8.toInt(), 0xFF5BB8A8.toInt()),
            intArrayOf(0xFFF0B27A.toInt(), 0xFFE08A5A.toInt()),
            intArrayOf(0xFFC7B4F5.toInt(), 0xFF9B86E0.toInt()),
            intArrayOf(0xFFF3A6B8.toInt(), 0xFFE07A96.toInt()),
            intArrayOf(0xFF9ED0F5.toInt(), 0xFF6AA8D8.toInt())
        )

        fun palette(packageName: String): IntArray {
            val index = (packageName.hashCode() and Int.MAX_VALUE) % tiles.size
            return tiles[index]
        }

        private fun specialPalette(packageName: String): IntArray? = when (packageName.lowercase(Locale.ROOT)) {
            "app.grapheneos.apps" -> intArrayOf(0xFFE7ECF2.toInt(), 0xFF8E99A8.toInt())
            "com.aurora.store" -> intArrayOf(0xFFD7E4F2.toInt(), 0xFF6E8EAE.toInt())
            "org.fdroid.fdroid" -> intArrayOf(0xFFE4F0E6.toInt(), 0xFF6E9A78.toInt())
            "dev.imranr.obtainium", "dev.imranr.obtainium.fdroid" -> intArrayOf(0xFFF3E6D4.toInt(), 0xFFC4894A.toInt())
            "org.fossify.store" -> intArrayOf(0xFFE8F2EA.toInt(), 0xFF4F8F62.toInt())
            "com.android.vending" -> intArrayOf(0xFFF6E8EA.toInt(), 0xFFC46A78.toInt())
            "app.grapheneos.camera" -> intArrayOf(0xFFD5DCE6.toInt(), 0xFF4C5968.toInt())
            "net.sourceforge.opencamera" -> intArrayOf(0xFFDCE8D8.toInt(), 0xFF5C7A52.toInt())
            "org.fossify.camera" -> intArrayOf(0xFFE4EFE6.toInt(), 0xFF3E7A55.toInt())
            "com.simplemobiletools.camera" -> intArrayOf(0xFFE8E4F2.toInt(), 0xFF6A6288.toInt())
            "com.google.android.googlecamera" -> intArrayOf(0xFFE4EEF6.toInt(), 0xFF5C7C98.toInt())
            "com.sec.android.app.camera" -> intArrayOf(0xFFE8E8EC.toInt(), 0xFF5A5E68.toInt())
            "com.android.camera2" -> intArrayOf(0xFFE6E2DC.toInt(), 0xFF7A7268.toInt())
            else -> null
        }

        private fun glyphFor(packageName: String, label: String): Glyph {
            val pkg = packageName.lowercase(Locale.ROOT)
            when (pkg) {
                "app.grapheneos.apps" -> return Glyph.STORE_GRID
                "com.aurora.store" -> return Glyph.STORE_ARCH
                "org.fdroid.fdroid" -> return Glyph.STORE_TRAY
                "dev.imranr.obtainium", "dev.imranr.obtainium.fdroid" -> return Glyph.STORE_SOURCE
                "org.fossify.store" -> return Glyph.STORE_TOOL
                "com.android.vending" -> return Glyph.STORE_PARCEL
                "app.grapheneos.camera" -> return Glyph.CAM_SHUTTER
                "net.sourceforge.opencamera" -> return Glyph.CAM_RANGE
                "org.fossify.camera" -> return Glyph.CAM_COMPACT
                "com.simplemobiletools.camera" -> return Glyph.CAM_SQUARE
                "com.google.android.googlecamera" -> return Glyph.CAM_RING
                "com.sec.android.app.camera" -> return Glyph.CAM_BAR
                "com.android.camera2" -> return Glyph.CAM_CLASSIC
            }
            if (pkg.contains("store") || pkg.contains("market") || pkg.contains("appstore") || pkg.contains("vending")) {
                return Glyph.STORE_PARCEL
            }
            val hay = (packageName + " " + label).lowercase(Locale.ROOT)
            return when {
                listOf("dialer", "phone", "telecom").any { hay.contains(it) } -> Glyph.PHONE
                listOf("messag", "mms", "sms", "chat", "telegram", "signal").any { hay.contains(it) } -> Glyph.CHAT
                listOf("camera").any { hay.contains(it) } -> Glyph.CAMERA
                listOf("clock", "alarm", "deskclock").any { hay.contains(it) } -> Glyph.CLOCK
                listOf("calendar").any { hay.contains(it) } -> Glyph.CALENDAR
                listOf("gallery", "photo", "photos").any { hay.contains(it) } -> Glyph.PHOTO
                listOf("setting", "config").any { hay.contains(it) } -> Glyph.GEAR
                listOf("music", "audio", "player").any { hay.contains(it) } -> Glyph.NOTE
                listOf("map", "nav", "geo").any { hay.contains(it) } -> Glyph.PIN
                listOf("mail", "gmail", "outlook").any { hay.contains(it) } -> Glyph.MAIL
                listOf("browser", "chrome", "firefox", "web").any { hay.contains(it) } -> Glyph.GLOBE
                else -> Glyph.MARK
            }
        }
    }
}
