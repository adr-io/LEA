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

        val colors = palette(packageName)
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

    private enum class Glyph {
        PHONE, CHAT, CAMERA, GLOBE, CLOCK, CALENDAR, PHOTO, GEAR, NOTE, PIN, MAIL, MARK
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

        private fun glyphFor(packageName: String, label: String): Glyph {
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
