package com.ioslauncher.launcher.ui.view

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Liquid-glass lens for the LEA dock.
 *
 * On Android 13+ the same signed-distance field runs as an AGSL RuntimeShader.
 * Older devices and JVM screenshots use [refract] on a padded wallpaper crop
 * so the rim still magnifies and bends the wallpaper around the dock.
 */
object DockLiquidGlass {

    const val AGSL = """
        uniform shader content;
        uniform float2 origin;
        uniform float2 size;
        uniform float pad;
        uniform float radius;
        uniform float edgePx;
        uniform float refractPx;
        uniform float dispersion;
        uniform float2 light;
        uniform float highlight;
        uniform float3 tint;
        uniform float tintMix;
        uniform float2 press;
        uniform float pressAmt;
        uniform float settle;

        float sdRoundBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r, r);
            return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
        }

        float2 boxNormal(float2 p, float2 b, float r) {
            float2 s = float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
            float2 q = abs(p) - b + float2(r, r);
            if (q.x > 0.0 && q.y > 0.0) {
                return normalize(max(q, float2(0.001))) * s;
            }
            if (q.x > q.y) {
                return float2(s.x, 0.0);
            }
            return float2(0.0, s.y);
        }

        half4 main(float2 xy) {
            float2 local = xy - origin;
            float2 halfSize = size * 0.5;
            float2 p = local - halfSize;
            float2 bounds = halfSize - float2(1.0);
            float d = sdRoundBox(p, bounds, radius);
            float edge = smoothstep(-edgePx, 0.0, d);
            float2 n = boxNormal(p, bounds, radius);
            float mag = 1.12 + edge * 0.36 + settle * 0.06;
            float bend = edge * edge;
            float2 sampleLocal = halfSize + p / mag + n * bend * refractPx;
            float2 toPress = xy - press;
            float pr = length(toPress);
            float bulge = pressAmt * exp(-pr * pr / (2.0 * 52.0 * 52.0));
            sampleLocal -= (toPress / max(pr, 0.001)) * bulge * 14.0;
            float2 sampleAt = origin + sampleLocal + float2(pad, pad);
            float2 split = n * edge * dispersion;
            half4 cr = content.eval(sampleAt + split);
            half4 cg = content.eval(sampleAt);
            half4 cb = content.eval(sampleAt - split);
            half3 rgb = half3(cr.r, cg.g, cb.b);
            rgb = mix(rgb, half3(tint), half(tintMix));
            float lip = smoothstep(-edgePx * 0.55, -1.0, d) * (1.0 - smoothstep(-1.2, 0.8, d));
            rgb *= half(1.0 - lip * 0.16);
            float caustic = exp(-pow((d + 1.5) / 1.25, 2.0));
            float lit = 0.42 + 0.58 * max(dot(n, light), 0.0);
            rgb += half3(caustic * lit * 0.62);
            rgb += half3(
                edge * 0.10 * max(n.x, 0.0),
                edge * 0.05,
                edge * 0.12 * max(-n.x, 0.0)
            );
            float2 hp = origin + size * (float2(0.50, 0.38) + light * 0.20);
            float2 hd = xy - hp;
            float specR = size.y * 0.42;
            float spec = exp(-dot(hd, hd) / (2.0 * specR * specR)) * highlight;
            rgb += half3(spec * 0.34);
            float alpha = 1.0 - smoothstep(-0.7, 1.15, d);
            return half4(rgb * alpha, alpha);
        }
    """

    fun refract(
        source: Bitmap,
        pad: Int,
        glassLeft: Float,
        glassTop: Float,
        glassRight: Float,
        glassBottom: Float,
        radiusPx: Float,
        edgePx: Float,
        refractPx: Float,
        dispersionPx: Float
    ): Bitmap {
        val outW = (source.width - pad * 2).coerceAtLeast(1)
        val outH = (source.height - pad * 2).coerceAtLeast(1)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val out = IntArray(outW * outH)
        val glassW = (glassRight - glassLeft).coerceAtLeast(1f)
        val glassH = (glassBottom - glassTop).coerceAtLeast(1f)
        val hw = glassW * 0.5f
        val hh = glassH * 0.5f
        val radius = radiusPx.coerceAtMost(min(hw, hh) - 1f)
        val cx = glassLeft + hw
        val cy = glassTop + hh
        for (y in 0 until outH) {
            for (x in 0 until outW) {
                val px = x + 0.5f
                val py = y + 0.5f
                val lx = px - cx
                val ly = py - cy
                val d = sdRoundBox(lx, ly, hw - 1f, hh - 1f, radius)
                if (d > 1.2f) {
                    out[y * outW + x] = Color.TRANSPARENT
                    continue
                }
                val edge = smoothstep(-edgePx, 0f, d)
                val normal = boxNormal(lx, ly, hw - 1f, hh - 1f, radius)
                val mag = 1.12f + edge * 0.36f
                val bend = edge * edge
                val sx = cx + lx / mag + normal.first * bend * refractPx
                val sy = cy + ly / mag + normal.second * bend * refractPx
                val split = edge * dispersionPx
                val r = sample(pixels, source.width, source.height, sx + pad + normal.first * split, sy + pad + normal.second * split)
                val g = sample(pixels, source.width, source.height, sx + pad, sy + pad)
                val b = sample(pixels, source.width, source.height, sx + pad - normal.first * split, sy + pad - normal.second * split)
                val lip = smoothstep(-edgePx * 0.55f, -1f, d) * (1f - smoothstep(-1.2f, 0.8f, d))
                val shade = 1f - lip * 0.16f
                val caustic = caustic(d) * 150f
                val spectralR = edge * 26f * normal.first.coerceAtLeast(0f)
                val spectralB = edge * 32f * (-normal.first).coerceAtLeast(0f)
                val spectralG = edge * 12f
                val alpha = ((1f - smoothstep(-0.7f, 1.15f, d)) * 255f).roundToInt().coerceIn(0, 255)
                out[y * outW + x] = Color.argb(
                    alpha,
                    ((Color.red(r) * shade) + caustic + spectralR).roundToInt().coerceIn(0, 255),
                    ((Color.green(g) * shade) + caustic + spectralG).roundToInt().coerceIn(0, 255),
                    ((Color.blue(b) * shade) + caustic + spectralB).roundToInt().coerceIn(0, 255)
                )
            }
        }
        return Bitmap.createBitmap(out, outW, outH, Bitmap.Config.ARGB_8888)
    }

    fun blur(source: Bitmap, radiusPx: Int): Bitmap {
        val radius = radiusPx.coerceIn(1, 18)
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val dst = IntArray(w * h)
        boxBlur(src, tmp, w, h, radius, horizontal = true)
        boxBlur(tmp, dst, w, h, radius, horizontal = false)
        return Bitmap.createBitmap(dst, w, h, Bitmap.Config.ARGB_8888)
    }

    fun sampleAverage(bitmap: Bitmap): Pair<Int, Int> {
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0
        val stepX = (bitmap.width / 16).coerceAtLeast(1)
        val stepY = (bitmap.height / 10).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val color = bitmap.getPixel(x, y)
                if (Color.alpha(color) > 8) {
                    r += Color.red(color)
                    g += Color.green(color)
                    b += Color.blue(color)
                    count++
                }
                x += stepX
            }
            y += stepY
        }
        if (count == 0) return 80 to 0xFF2A3148.toInt()
        val ar = (r / count).toInt()
        val ag = (g / count).toInt()
        val ab = (b / count).toInt()
        val luma = (ar + ag + ab) / 3
        val color = (0xFF shl 24) or (ar shl 16) or (ag shl 8) or ab
        return luma to color
    }

    fun adaptiveVeil(luma: Int, average: Int): Int {
        return if (luma > 140) {
            val a = (0x22 + ((luma - 140) * 0x18 / 115)).coerceIn(0x22, 0x3C)
            Color.argb(a, 16, 20, 30)
        } else {
            val lift = (16 + (140 - luma) / 8).coerceIn(16, 34)
            Color.argb(
                0x18,
                lift + Color.red(average) / 12,
                lift + Color.green(average) / 12,
                lift + 6 + Color.blue(average) / 12
            )
        }
    }

    fun shadowColor(average: Int): Int {
        val r = (Color.red(average) * 0.42f).roundToInt().coerceIn(10, 90)
        val g = (Color.green(average) * 0.42f).roundToInt().coerceIn(10, 90)
        val b = (Color.blue(average) * 0.48f).roundToInt().coerceIn(14, 100)
        return Color.argb(0x80, r, g, b)
    }

    internal fun sdRoundBox(px: Float, py: Float, bx: Float, by: Float, r: Float): Float {
        val qx = abs(px) - bx + r
        val qy = abs(py) - by + r
        val ox = max(qx, 0f)
        val oy = max(qy, 0f)
        return hypot(ox, oy) + min(max(qx, qy), 0f) - r
    }

    internal fun boxNormal(px: Float, py: Float, bx: Float, by: Float, r: Float): Pair<Float, Float> {
        val sx = if (px < 0f) -1f else 1f
        val sy = if (py < 0f) -1f else 1f
        val qx = abs(px) - bx + r
        val qy = abs(py) - by + r
        return if (qx > 0f && qy > 0f) {
            val len = hypot(qx, qy).coerceAtLeast(0.001f)
            (sx * qx / len) to (sy * qy / len)
        } else if (qx > qy) {
            sx to 0f
        } else {
            0f to sy
        }
    }

    private fun boxBlur(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
        val span = radius * 2 + 1
        for (y in 0 until h) {
            for (x in 0 until w) {
                var r = 0
                var g = 0
                var b = 0
                var a = 0
                for (k in -radius..radius) {
                    val sx = if (horizontal) (x + k).coerceIn(0, w - 1) else x
                    val sy = if (horizontal) y else (y + k).coerceIn(0, h - 1)
                    val c = src[sy * w + sx]
                    a += c ushr 24
                    r += (c shr 16) and 0xFF
                    g += (c shr 8) and 0xFF
                    b += c and 0xFF
                }
                dst[y * w + x] = ((a / span) shl 24) or ((r / span) shl 16) or ((g / span) shl 8) or (b / span)
            }
        }
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun caustic(d: Float): Float {
        val t = (d + 1.5f) / 1.25f
        return kotlin.math.exp(-t * t)
    }

    private fun sample(pixels: IntArray, w: Int, h: Int, x: Float, y: Float): Int {
        val x0 = x.toInt().coerceIn(0, w - 1)
        val y0 = y.toInt().coerceIn(0, h - 1)
        val x1 = (x0 + 1).coerceAtMost(w - 1)
        val y1 = (y0 + 1).coerceAtMost(h - 1)
        val fx = (x - x0).coerceIn(0f, 1f)
        val fy = (y - y0).coerceIn(0f, 1f)
        val c00 = pixels[y0 * w + x0]
        val c10 = pixels[y0 * w + x1]
        val c01 = pixels[y1 * w + x0]
        val c11 = pixels[y1 * w + x1]
        return Color.rgb(
            bilerp(Color.red(c00), Color.red(c10), Color.red(c01), Color.red(c11), fx, fy),
            bilerp(Color.green(c00), Color.green(c10), Color.green(c01), Color.green(c11), fx, fy),
            bilerp(Color.blue(c00), Color.blue(c10), Color.blue(c01), Color.blue(c11), fx, fy)
        )
    }

    private fun bilerp(c00: Int, c10: Int, c01: Int, c11: Int, fx: Float, fy: Float): Int {
        val top = c00 + (c10 - c00) * fx
        val bot = c01 + (c11 - c01) * fx
        return (top + (bot - top) * fy).roundToInt().coerceIn(0, 255)
    }
}
