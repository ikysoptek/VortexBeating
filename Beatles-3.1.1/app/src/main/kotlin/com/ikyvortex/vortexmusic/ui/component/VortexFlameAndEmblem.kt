/**
 * Vortex Music Project (C) 2026
 *
 * Api Streak prosedural (Canvas, 60fps, tanpa GIF) + Emblem Level bersayap (Canvas).
 * Semua animasi berbasis satu fase 0..1 yang berulang mulus (tanpa loncatan).
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import com.ikyvortex.vortexmusic.streak.StreakFlameVisual
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val TAU = (2.0 * PI).toFloat()

// =====================================================================================
// API STREAK
// =====================================================================================

/** Tier visual: -1 = padam, 0 = 1-6 hari, 1 = 7-29, 2 = 30-99, 3 = 100-364, 4 = 365+ */
internal fun flameTierIndex(f: StreakFlameVisual): Int {
    if (f.isUnlit) return -1
    val d = if (f.days > 0) f.days else f.minLevel.coerceAtLeast(1)
    return when {
        d <= 6 -> 0
        d <= 29 -> 1
        d <= 99 -> 2
        d <= 364 -> 3
        else -> 4
    }
}

/** Warna glow ambient sesuai tier (untuk latar kartu/progress bar). */
fun flameTierGlowColor(days: Int): Color = when {
    days <= 0 -> Color(0xFF7B8394)
    days <= 6 -> Color(0xFFFF8A1F)
    days <= 29 -> Color(0xFFFFB020)
    days <= 99 -> Color(0xFF22D3EE)
    days <= 364 -> Color(0xFFC026D3)
    else -> Color(0xFF8B5CF6)
}

private class FlamePal(
    val outer: Color,
    val mid: Color,
    val core: Color,
    val glow: Color,
    val scale: Float,
    val embers: Int,
    val tongues: Int,
)

private fun flamePal(idx: Int): FlamePal = when (idx) {
    0 -> FlamePal(Color(0xFFFF5A00), Color(0xFFFF9A1F), Color(0xFFFFE9A8), Color(0xFFFF8A1F), 0.90f, 0, 1)
    1 -> FlamePal(Color(0xFFFF7A00), Color(0xFFFFC62E), Color(0xFFFFF6C8), Color(0xFFFFB020), 1.00f, 6, 2)
    2 -> FlamePal(Color(0xFF0284C7), Color(0xFF22D3EE), Color(0xFFFFFFFF), Color(0xFF22D3EE), 1.05f, 9, 3)
    3 -> FlamePal(Color(0xFF6D28D9), Color(0xFFD946EF), Color(0xFFFCE7FF), Color(0xFFC026D3), 1.10f, 10, 3)
    else -> FlamePal(Color(0xFF8B5CF6), Color(0xFF22D3EE), Color(0xFFFFF7D6), Color(0xFF8B5CF6), 1.15f, 14, 3)
}

private fun flamePath(cx: Float, baseY: Float, h: Float, w: Float, tip: Float, sway: Float): Path = Path().apply {
    moveTo(cx + tip, baseY - h)
    cubicTo(cx + w * 0.30f + sway, baseY - h * 0.70f, cx + w * 1.20f, baseY - h * 0.45f, cx + w * 1.05f, baseY - h * 0.20f)
    cubicTo(cx + w * 0.95f, baseY - h * 0.02f, cx + w * 0.45f, baseY, cx, baseY)
    cubicTo(cx - w * 0.45f, baseY, cx - w * 0.95f, baseY - h * 0.02f, cx - w * 1.05f, baseY - h * 0.20f)
    cubicTo(cx - w * 1.20f, baseY - h * 0.45f, cx - w * 0.30f + sway, baseY - h * 0.70f, cx + tip, baseY - h)
    close()
}

@Composable
internal fun VortexFlame(
    flame: StreakFlameVisual,
    modifier: Modifier = Modifier,
    size: Dp,
    animated: Boolean = true,
) {
    val idx = flameTierIndex(flame)
    val transition = rememberInfiniteTransition(label = "vortexFlame")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "vortexFlamePhase",
    )
    Box(modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawVortexFlame(idx, if (animated && idx >= 0) phase else 0.15f)
        }
    }
}

private fun DrawScope.drawVortexFlame(idx: Int, t: Float) {
    val s = size.minDimension
    val cx = size.width / 2f
    val baseY = size.height * 0.90f
    fun wv(k: Int, off: Float = 0f): Float = sin(TAU * (t * k + off))

    if (idx < 0) {
        val h = s * 0.42f
        val w = s * 0.16f
        drawPath(
            flamePath(cx, baseY, h, w, 0f, 0f),
            brush = Brush.verticalGradient(listOf(Color(0xFF4B5160), Color(0xFF7B8394)), startY = baseY - h, endY = baseY),
            alpha = 0.9f
        )
        return
    }

    val pal = flamePal(idx)
    val h = s * 0.74f * pal.scale
    val w = s * 0.25f * pal.scale
    val gc = Offset(cx, baseY - h * 0.42f)

    // Ambient radial glow (warna ikut tier)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(pal.glow.copy(alpha = 0.40f + 0.08f * wv(1)), pal.glow.copy(alpha = 0.13f), Color.Transparent),
            center = gc,
            radius = s * 0.50f
        ),
        radius = s * 0.50f,
        center = gc
    )

    // Cincin aura (plasma & abadi)
    if (idx >= 3) {
        val a = 0.45f + 0.25f * wv(1, 0.25f)
        drawOval(
            color = pal.mid.copy(alpha = a),
            topLeft = Offset(cx - s * 0.30f, baseY - s * 0.035f),
            size = Size(s * 0.60f, s * 0.10f),
            style = Stroke(width = s * 0.012f)
        )
        drawOval(
            color = pal.glow.copy(alpha = a * 0.6f),
            topLeft = Offset(cx - s * 0.22f, baseY - s * 0.015f),
            size = Size(s * 0.44f, s * 0.07f),
            style = Stroke(width = s * 0.008f)
        )
    }

    // Lidah api samping
    if (pal.tongues >= 2) {
        val side = Brush.verticalGradient(
            listOf(pal.outer.copy(alpha = 0.85f), pal.mid.copy(alpha = 0.90f)),
            startY = baseY - h * 0.6f,
            endY = baseY
        )
        drawPath(flamePath(cx - w * 0.85f, baseY, h * 0.58f, w * 0.55f, -w * 0.15f * wv(2, 0.3f), h * 0.02f * wv(3)), brush = side)
        drawPath(flamePath(cx + w * 0.85f, baseY, h * 0.50f, w * 0.50f, w * 0.15f * wv(2, 0.6f), h * 0.02f * wv(3, 0.5f)), brush = side)
    }

    val tip = w * 0.20f * wv(1)
    val sway = h * 0.045f * wv(2, 0.2f)
    val flick = 1f + 0.03f * wv(2, 0.1f)

    val outerBrush: Brush = if (idx == 4) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF22D3EE), Color(0xFF8B5CF6), Color(0xFFFFC857), Color(0xFF22D3EE)),
            start = Offset(cx - w, baseY - h + s * 0.25f * wv(1)),
            end = Offset(cx + w, baseY + s * 0.25f * wv(1)),
            tileMode = TileMode.Mirror
        )
    } else {
        Brush.verticalGradient(listOf(pal.outer, pal.mid), startY = baseY - h, endY = baseY)
    }
    drawPath(flamePath(cx, baseY, h * flick, w, tip, sway), brush = outerBrush)
    drawPath(
        flamePath(cx, baseY, h * 0.72f * flick, w * 0.68f, tip * 0.7f, sway * 0.6f),
        brush = Brush.verticalGradient(listOf(pal.mid, pal.core), startY = baseY - h * 0.72f, endY = baseY)
    )
    val coreH = if (idx == 2) 0.50f else 0.40f
    drawPath(flamePath(cx, baseY, h * coreH * flick, w * 0.40f, tip * 0.4f, sway * 0.3f), color = pal.core.copy(alpha = 0.96f))

    // Inti kristal (Api Abadi)
    if (idx == 4) {
        val cy2 = baseY - h * 0.30f
        val r = s * (0.055f + 0.006f * wv(2))
        val d = Path().apply {
            moveTo(cx, cy2 - r * 1.3f)
            lineTo(cx + r, cy2)
            lineTo(cx, cy2 + r * 1.3f)
            lineTo(cx - r, cy2)
            close()
        }
        drawPath(
            d,
            brush = Brush.linearGradient(
                listOf(Color.White, Color(0xFF67E8F9), Color(0xFFA78BFA)),
                start = Offset(cx - r, cy2 - r),
                end = Offset(cx + r, cy2 + r)
            )
        )
        drawPath(d, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = s * 0.006f))
    }

    // Percikan bara naik perlahan
    for (i in 0 until pal.embers) {
        val seed = (i * 0.61803f) % 1f
        val spd = 1 + (i % 2)
        val p = (t * spd + seed) % 1f
        val ex = cx + sin(TAU * (p * 1.2f + seed)) * w * 0.85f + ((i % 5) - 2) * w * 0.12f
        val ey = baseY - h * 0.32f - p * h * 0.55f
        val a = ((1f - p) * min(1f, p * 7f)).coerceIn(0f, 1f)
        val r = s * (0.011f + 0.007f * (i % 3)) * (1f - 0.45f * p)
        val ec = if (idx == 4) {
            when (i % 3) {
                0 -> Color(0xFF67E8F9)
                1 -> Color(0xFFC4B5FD)
                else -> Color(0xFFFFD166)
            }
        } else if (i % 2 == 0) pal.core else pal.mid
        drawCircle(color = ec.copy(alpha = a * 0.35f), radius = r * 2.6f, center = Offset(ex, ey))
        drawCircle(color = ec.copy(alpha = a), radius = r, center = Offset(ex, ey))
    }
}

// =====================================================================================
// EMBLEM LEVEL (SAYAP BERLAPIS)
// =====================================================================================

/** Warna aksen tier level (untuk bar progres XP agar selaras). */
fun levelTierAccentColor(level: Int): Color = when {
    level <= 2 -> Color(0xFFFF9F43)
    level <= 4 -> Color(0xFF93C5FD)
    level <= 6 -> Color(0xFFFCD34D)
    level <= 8 -> Color(0xFF22D3EE)
    else -> Color(0xFF38BDF8)
}

private class EmblemPal(val hi: Color, val base: Color, val lo: Color, val trim: Color, val accent: Color)

private fun emblemPal(lv: Int): EmblemPal = when {
    lv <= 2 -> EmblemPal(Color(0xFFF6C8A0), Color(0xFFCD7F32), Color(0xFF6B3E14), Color(0xFFFFE2BF), Color(0xFFFF9F43))
    lv <= 4 -> EmblemPal(Color(0xFFFFFFFF), Color(0xFFC7CDD8), Color(0xFF6B7383), Color(0xFFF1F5F9), Color(0xFF93C5FD))
    lv <= 6 -> EmblemPal(Color(0xFFFFF3C4), Color(0xFFE2C46A), Color(0xFF8A6A1A), Color(0xFFFFF8E1), Color(0xFFFCD34D))
    lv <= 8 -> EmblemPal(Color(0xFFFFF1A8), Color(0xFFFFC83D), Color(0xFFA8730A), Color(0xFFFFF8D6), Color(0xFF22D3EE))
    else -> EmblemPal(Color(0xFFFFF6BF), Color(0xFFFFCC4D), Color(0xFF9A6A05), Color(0xFFFFFFFF), Color(0xFF38BDF8))
}

@Composable
internal fun VortexLevelEmblem(level: Int, modifier: Modifier = Modifier) {
    val lv = level.coerceIn(1, 10)
    val transition = rememberInfiniteTransition(label = "vortexEmblem")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "vortexEmblemPhase",
    )
    Canvas(modifier = modifier) {
        drawVortexEmblem(lv, phase)
    }
}

private fun DrawScope.drawVortexEmblem(lv: Int, phase: Float) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height * 0.56f
    val pal = emblemPal(lv)
    val bw = s * 0.30f
    val bh = s * 0.40f
    val pi = PI.toFloat()

    // Ambient glow
    drawCircle(
        brush = Brush.radialGradient(
            listOf(pal.accent.copy(alpha = 0.22f + 0.05f * sin(TAU * phase)), Color.Transparent),
            center = Offset(cx, cy),
            radius = s * 0.5f
        ),
        radius = s * 0.5f,
        center = Offset(cx, cy)
    )

    // Sayap berlapis (bernapas lembut)
    val layers = when {
        lv <= 2 -> 1
        lv <= 4 -> 2
        lv <= 8 -> 3
        else -> 4
    }
    val feathers = 4 + lv / 3
    val flap = 3.0f * sin(TAU * phase)
    val breathe = 1f + 0.018f * sin(TAU * phase + 1f)
    val shoulder = Offset(cx - bw * 0.45f, cy - bh * 0.22f)

    for (side in 0..1) {
        withTransform({
            if (side == 1) scale(-1f, 1f, Offset(cx, 0f))
            rotate(-flap, shoulder)
            scale(breathe, breathe, shoulder)
        }) {
            for (j in 0 until layers) {
                val len = s * (0.33f - 0.045f * j)
                val aMax = 58f - 6f * j
                val aMin = -16f + 5f * j
                for (k in 0 until feathers) {
                    val f = k / (feathers - 1f)
                    val a = aMin + (aMax - aMin) * f
                    val l = len * (0.78f + 0.22f * sin(pi * (0.15f + 0.7f * f)))
                    val fw = l * 0.17f
                    withTransform({
                        translate(shoulder.x, shoulder.y)
                        rotate(180f + a, Offset.Zero)
                    }) {
                        val leaf = Path().apply {
                            moveTo(0f, 0f)
                            quadraticBezierTo(l * 0.45f, -fw, l, 0f)
                            quadraticBezierTo(l * 0.45f, fw * 0.55f, 0f, 0f)
                            close()
                        }
                        val br = if (j % 2 == 0) {
                            Brush.linearGradient(listOf(pal.base, pal.lo), start = Offset(0f, -fw), end = Offset(l, fw))
                        } else {
                            Brush.linearGradient(listOf(pal.hi, pal.base), start = Offset(0f, -fw), end = Offset(l, fw))
                        }
                        drawPath(leaf, brush = br)
                        drawPath(leaf, color = pal.trim.copy(alpha = 0.45f), style = Stroke(width = s * 0.004f))
                    }
                }
            }
        }
    }

    // Perisai / medali metalik
    fun shield(k: Float): Path = Path().apply {
        val w2 = bw * k
        val h2 = bh * k
        moveTo(cx - w2 / 2f, cy - h2 * 0.38f)
        quadraticBezierTo(cx, cy - h2 * 0.58f, cx + w2 / 2f, cy - h2 * 0.38f)
        lineTo(cx + w2 / 2f, cy + h2 * 0.05f)
        cubicTo(cx + w2 / 2f, cy + h2 * 0.30f, cx + w2 * 0.18f, cy + h2 * 0.44f, cx, cy + h2 * 0.56f)
        cubicTo(cx - w2 * 0.18f, cy + h2 * 0.44f, cx - w2 / 2f, cy + h2 * 0.30f, cx - w2 / 2f, cy + h2 * 0.05f)
        close()
    }
    val outerShield = shield(1f)
    drawPath(
        outerShield,
        brush = Brush.linearGradient(
            listOf(pal.hi, pal.base, pal.lo),
            start = Offset(cx - bw / 2f, cy - bh / 2f),
            end = Offset(cx + bw / 2f, cy + bh / 2f)
        )
    )
    drawPath(outerShield, color = pal.trim.copy(alpha = 0.8f), style = Stroke(width = s * 0.007f))
    val inner = shield(0.80f)
    drawPath(
        inner,
        brush = Brush.verticalGradient(listOf(Color(0xFF262B3D), Color(0xFF0D0F17)), startY = cy - bh * 0.4f, endY = cy + bh * 0.5f)
    )
    drawPath(inner, color = pal.accent.copy(alpha = 0.55f), style = Stroke(width = s * 0.006f))

    // Not musik
    val nr = s * 0.032f
    val nx = cx
    val ny = cy + bh * 0.02f
    drawOval(color = pal.hi, topLeft = Offset(nx - nr * 1.55f, ny + nr * 0.4f), size = Size(nr * 2.2f, nr * 1.6f))
    drawRect(color = pal.hi, topLeft = Offset(nx + nr * 0.55f, ny - nr * 2.6f), size = Size(nr * 0.38f, nr * 3.6f))
    val flag = Path().apply {
        moveTo(nx + nr * 0.93f, ny - nr * 2.6f)
        quadraticBezierTo(nx + nr * 2.8f, ny - nr * 2.1f, nx + nr * 2.1f, ny - nr * 0.7f)
    }
    drawPath(flag, color = pal.hi, style = Stroke(width = nr * 0.45f))

    // Kristal aksen (Lv 7+)
    if (lv >= 7) {
        val ky = cy - bh * 0.56f
        val kr = s * 0.028f
        val d = Path().apply {
            moveTo(cx, ky - kr * 1.3f)
            lineTo(cx + kr, ky)
            lineTo(cx, ky + kr * 1.3f)
            lineTo(cx - kr, ky)
            close()
        }
        drawPath(
            d,
            brush = Brush.linearGradient(
                listOf(Color.White, pal.accent),
                start = Offset(cx - kr, ky - kr),
                end = Offset(cx + kr, ky + kr)
            )
        )
    }

    // Halo cahaya (Lv 9+)
    if (lv >= 9) {
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(pal.accent.copy(alpha = 0f), pal.trim, pal.accent.copy(alpha = 0f)),
                startX = cx - s * 0.19f,
                endX = cx + s * 0.19f
            ),
            topLeft = Offset(cx - s * 0.19f, cy - bh * 0.83f),
            size = Size(s * 0.38f, s * 0.085f),
            alpha = 0.75f + 0.25f * sin(TAU * phase),
            style = Stroke(width = s * 0.012f)
        )
    }

    // Mahkota (Lv 10 Ikon Musik)
    if (lv >= 10) {
        val y = cy - bh * 0.50f
        val crown = Path().apply {
            moveTo(cx - s * 0.07f, y)
            lineTo(cx - s * 0.07f, y - s * 0.045f)
            lineTo(cx - s * 0.035f, y - s * 0.020f)
            lineTo(cx, y - s * 0.060f)
            lineTo(cx + s * 0.035f, y - s * 0.020f)
            lineTo(cx + s * 0.07f, y - s * 0.045f)
            lineTo(cx + s * 0.07f, y)
            close()
        }
        drawPath(
            crown,
            brush = Brush.verticalGradient(listOf(pal.hi, pal.base, pal.lo), startY = y - s * 0.06f, endY = y)
        )
        drawPath(crown, color = pal.trim.copy(alpha = 0.9f), style = Stroke(width = s * 0.005f))
    }

    // Kilau metalik melintas berkala
    val sw = (phase * 2f) % 1f
    val env = sin(pi * sw)
    val bx = (cx - bw) + (2f * bw) * sw
    clipPath(outerShield) {
        drawRect(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.60f * env), Color.Transparent),
                start = Offset(bx - s * 0.10f, cy - bh * 0.5f),
                end = Offset(bx + s * 0.10f, cy + bh * 0.1f)
            )
        )
    }

    // Kilau bintang
    val n = (3 + lv / 2).coerceAtMost(8)
    for (i in 0 until n) {
        val ang = i * 2.39996f
        val rad = s * (0.30f + 0.12f * (((i * 37) % 10) / 10f))
        val px = cx + cos(ang) * rad
        val py = cy - s * 0.05f + sin(ang) * rad * 0.75f
        val ph = (phase * 2f + i * 0.173f) % 1f
        val kk = sin(pi * ph)
        val sc = kk * kk
        if (sc < 0.02f) continue
        val r = s * 0.032f * sc
        val star = Path().apply {
            moveTo(px, py - r)
            quadraticBezierTo(px, py, px + r, py)
            quadraticBezierTo(px, py, px, py + r)
            quadraticBezierTo(px, py, px - r, py)
            quadraticBezierTo(px, py, px, py - r)
            close()
        }
        drawPath(star, color = Color.White.copy(alpha = 0.9f * sc))
        drawCircle(color = pal.accent.copy(alpha = 0.25f * sc), radius = r * 1.6f, center = Offset(px, py))
    }
}
