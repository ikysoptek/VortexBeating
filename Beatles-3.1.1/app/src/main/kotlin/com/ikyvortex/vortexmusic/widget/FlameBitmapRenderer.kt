/**
 * Vortex Music Project (C) 2026
 *
 * Render api streak ke Bitmap (untuk RemoteViews Home Widget). Tier visual sama dengan di aplikasi.
 */

package com.ikyvortex.vortexmusic.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

object FlameBitmapRenderer {
    private val TAU = (2.0 * PI).toFloat()

    /** -1 = padam, 0 = 1-6, 1 = 7-29, 2 = 30-99, 3 = 100-364, 4 = 365+ */
    fun tierIndex(days: Int): Int = when {
        days <= 0 -> -1
        days <= 6 -> 0
        days <= 29 -> 1
        days <= 99 -> 2
        days <= 364 -> 3
        else -> 4
    }

    private class Pal(val outer: Int, val mid: Int, val core: Int, val glow: Int, val scale: Float, val embers: Int)

    private fun pal(i: Int) = when (i) {
        0 -> Pal(0xFFFF5A00.toInt(), 0xFFFF9A1F.toInt(), 0xFFFFE9A8.toInt(), 0xFFFF8A1F.toInt(), 0.90f, 0)
        1 -> Pal(0xFFFF7A00.toInt(), 0xFFFFC62E.toInt(), 0xFFFFF6C8.toInt(), 0xFFFFB020.toInt(), 1.00f, 6)
        2 -> Pal(0xFF0284C7.toInt(), 0xFF22D3EE.toInt(), 0xFFFFFFFF.toInt(), 0xFF22D3EE.toInt(), 1.05f, 9)
        3 -> Pal(0xFF6D28D9.toInt(), 0xFFD946EF.toInt(), 0xFFFCE7FF.toInt(), 0xFFC026D3.toInt(), 1.10f, 10)
        else -> Pal(0xFF8B5CF6.toInt(), 0xFF22D3EE.toInt(), 0xFFFFF7D6.toInt(), 0xFF8B5CF6.toInt(), 1.15f, 14)
    }

    private fun flamePath(cx: Float, baseY: Float, h: Float, w: Float, tip: Float, sway: Float): Path = Path().apply {
        moveTo(cx + tip, baseY - h)
        cubicTo(cx + w * 0.30f + sway, baseY - h * 0.70f, cx + w * 1.20f, baseY - h * 0.45f, cx + w * 1.05f, baseY - h * 0.20f)
        cubicTo(cx + w * 0.95f, baseY - h * 0.02f, cx + w * 0.45f, baseY, cx, baseY)
        cubicTo(cx - w * 0.45f, baseY, cx - w * 0.95f, baseY - h * 0.02f, cx - w * 1.05f, baseY - h * 0.20f)
        cubicTo(cx - w * 1.20f, baseY - h * 0.45f, cx - w * 0.30f + sway, baseY - h * 0.70f, cx + tip, baseY - h)
        close()
    }

    private fun withAlpha(color: Int, a: Float): Int {
        val al = (a.coerceIn(0f, 1f) * 255f).toInt()
        return (al shl 24) or (color and 0x00FFFFFF)
    }

    fun render(days: Int, sizePx: Int = 256, phase: Float = 0.18f): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = sizePx.toFloat()
        val cx = s / 2f
        val baseY = s * 0.90f
        val idx = tierIndex(days)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        fun wv(k: Int, off: Float = 0f): Float = sin(TAU * (phase * k + off))

        if (idx < 0) {
            val h = s * 0.42f
            p.shader = LinearGradient(0f, baseY - h, 0f, baseY, 0xFF4B5160.toInt(), 0xFF7B8394.toInt(), Shader.TileMode.CLAMP)
            c.drawPath(flamePath(cx, baseY, h, s * 0.16f, 0f, 0f), p)
            return bmp
        }

        val pl = pal(idx)
        val h = s * 0.74f * pl.scale
        val w = s * 0.25f * pl.scale

        // Glow
        p.shader = RadialGradient(
            cx, baseY - h * 0.42f, s * 0.50f,
            intArrayOf(withAlpha(pl.glow, 0.42f), withAlpha(pl.glow, 0.13f), 0x00000000),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, baseY - h * 0.42f, s * 0.50f, p)
        p.shader = null

        if (idx >= 3) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = s * 0.012f
            p.color = withAlpha(pl.mid, 0.6f)
            c.drawOval(cx - s * 0.30f, baseY - s * 0.035f, cx + s * 0.30f, baseY + s * 0.065f, p)
            p.style = Paint.Style.FILL
        }

        if (idx >= 1) {
            p.shader = LinearGradient(0f, baseY - h * 0.6f, 0f, baseY, withAlpha(pl.outer, 0.85f), withAlpha(pl.mid, 0.9f), Shader.TileMode.CLAMP)
            c.drawPath(flamePath(cx - w * 0.85f, baseY, h * 0.58f, w * 0.55f, -w * 0.15f * wv(2, 0.3f), h * 0.02f * wv(3)), p)
            c.drawPath(flamePath(cx + w * 0.85f, baseY, h * 0.50f, w * 0.50f, w * 0.15f * wv(2, 0.6f), h * 0.02f * wv(3, 0.5f)), p)
        }

        val tip = w * 0.20f * wv(1)
        val sway = h * 0.045f * wv(2, 0.2f)
        if (idx == 4) {
            p.shader = LinearGradient(
                cx - w, baseY - h, cx + w, baseY,
                intArrayOf(0xFF22D3EE.toInt(), 0xFF8B5CF6.toInt(), 0xFFFFC857.toInt()),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.MIRROR
            )
        } else {
            p.shader = LinearGradient(0f, baseY - h, 0f, baseY, pl.outer, pl.mid, Shader.TileMode.CLAMP)
        }
        c.drawPath(flamePath(cx, baseY, h, w, tip, sway), p)
        p.shader = LinearGradient(0f, baseY - h * 0.72f, 0f, baseY, pl.mid, pl.core, Shader.TileMode.CLAMP)
        c.drawPath(flamePath(cx, baseY, h * 0.72f, w * 0.68f, tip * 0.7f, sway * 0.6f), p)
        p.shader = null
        p.color = withAlpha(pl.core, 0.96f)
        c.drawPath(flamePath(cx, baseY, h * (if (idx == 2) 0.50f else 0.40f), w * 0.40f, tip * 0.4f, sway * 0.3f), p)

        for (i in 0 until pl.embers) {
            val seed = (i * 0.61803f) % 1f
            val pr = (phase * (1 + i % 2) + seed) % 1f
            val ex = cx + sin(TAU * (pr * 1.2f + seed)) * w * 0.85f + ((i % 5) - 2) * w * 0.12f
            val ey = baseY - h * 0.32f - pr * h * 0.55f
            val a = ((1f - pr) * min(1f, pr * 7f)).coerceIn(0f, 1f)
            val r = s * (0.011f + 0.007f * (i % 3)) * (1f - 0.45f * pr)
            val ec = if (i % 2 == 0) pl.core else pl.mid
            p.color = withAlpha(ec, a * 0.35f)
            c.drawCircle(ex, ey, r * 2.6f, p)
            p.color = withAlpha(ec, a)
            c.drawCircle(ex, ey, r, p)
        }
        return bmp
    }
}
