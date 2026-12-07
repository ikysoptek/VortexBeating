/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 *
 * 6 Tema Video Lirik Sinematik untuk Studio Video Lirik:
 * 1. 3D Moon Orbit      (MotionParams.MOON_ORBIT_3D)
 * 2. Y2K Duotone        (MotionParams.Y2K_DUOTONE)
 * 3. Kinetic Mograph    (MotionParams.KINETIC_MOGRAPH)
 * 4. CRT Repeat         (MotionParams.CRT_REPEAT)
 * 5. Poster Type        (MotionParams.POSTER_TYPE)
 * 6. Concert Caption    (MotionParams.CONCERT_CAPTION)
 *
 * Semua fungsi render bersifat murni deterministik terhadap (tMs, durMs, startMs)
 * sehingga preview langsung di editor dan hasil export 720p/1080p 100% identik.
 */
package com.ikyvortex.vortexmusic.tools

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal class MotionCinemaThemes(
    private val sansBold: Typeface,
    private val sansMed: Typeface,
    private val mono: Typeface,
    private val logo: Bitmap?,
) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val boldMono = Typeface.create(mono, Typeface.BOLD)

    fun draw(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams): Boolean {
        return when (m.codeTheme) {
            MotionParams.MOON_ORBIT_3D -> { drawMoonOrbit3D(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.Y2K_DUOTONE -> { drawY2kDuotone(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.KINETIC_MOGRAPH -> { drawKineticMograph(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.CRT_REPEAT -> { drawCrtRepeat(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.POSTER_TYPE -> { drawPosterType(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.CONCERT_CAPTION -> { drawConcertCaption(c, w, h, tMs, durMs, startMs, m); true }
            else -> false
        }
    }

    // -----------------------------------------------------------------------------------------
    // Helper Bersama (Timing, Auto-Scale, Beat Pulse, Watermark)
    // -----------------------------------------------------------------------------------------

    private data class LyricState(
        val lines: List<Pair<Long, String>>,
        val activeIdx: Int,
        val text: String,
        val lineProg: Float,
        val elapsedMs: Float,
        val lineDurMs: Float,
        val clipProg: Float,
    )

    private fun resolveLyricState(tMs: Float, durMs: Long, startMs: Long, m: MotionParams): LyricState {
        val safeDur = durMs.coerceAtLeast(1000L).toFloat()
        val clipProg = (tMs / safeDur).coerceIn(0f, 1f)
        val curSongMs = startMs + min(tMs, durMs.toFloat() + LyricTiming.TAIL_MS - 1f).toLong() + LyricTiming.LEAD_MS

        val raw = m.lyrics.filter { LyricTiming.isTypeable(it.second) }
        val lines = if (raw.isNotEmpty()) {
            raw
        } else {
            listOf(
                startMs to m.title.ifBlank { "Vortex Music" },
                (startMs + 2800L) to m.artist.ifBlank { "Now Playing" }
            )
        }

        var idx = -1
        for (i in lines.indices) {
            if (lines[i].first <= curSongMs) idx = i else break
        }
        val safeIdx = idx.coerceAtLeast(0)
        val lineMs = lines[safeIdx].first
        val nextMs = lines.getOrNull(safeIdx + 1)?.first ?: (lineMs + 3400L)
        val lineDur = (nextMs - lineMs).coerceAtLeast(400L).toFloat()
        val elapsed = if (idx >= 0) (curSongMs - lineMs).toFloat().coerceAtLeast(0f) else 0f
        val lineProg = (elapsed / lineDur).coerceIn(0f, 1f)

        return LyricState(
            lines = lines,
            activeIdx = safeIdx,
            text = lines[safeIdx].second.trim(),
            lineProg = lineProg,
            elapsedMs = elapsed,
            lineDurMs = lineDur,
            clipProg = clipProg,
        )
    }

    private fun beatPulse(tMs: Float, m: MotionParams): Float {
        val bz = m.bass
        if (bz != null && bz.isNotEmpty()) {
            return bz[(tMs * 30f / 1000f).toInt().coerceIn(0, bz.size - 1)]
        }
        val beatPhase = ((tMs / 60000f) * m.bpm) % 1f
        return 0.35f + 0.65f * (0.5f + 0.5f * cos(2f * PI.toFloat() * beatPhase))
    }

    private fun easeOutCubic(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        return 1f - (1f - t) * (1f - t) * (1f - t)
    }

    private fun easeOutExpo(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        return if (t >= 1f) 1f else 1f - Math.pow(2.0, -10.0 * t).toFloat()
    }

    private fun fitSingleLineSize(paint: TextPaint, text: String, maxW: Float, maxSize: Float, minSize: Float): Float {
        if (text.isBlank()) return maxSize
        paint.textSize = maxSize
        val measured = paint.measureText(text)
        if (measured <= maxW || measured <= 0f) return maxSize
        return (maxSize * (maxW / measured)).coerceIn(minSize, maxSize)
    }

    private fun wrapAutoScale(
        paint: TextPaint,
        text: String,
        maxW: Float,
        maxLines: Int,
        maxSize: Float,
        minSize: Float,
    ): Pair<Float, List<String>> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return maxSize to listOf("")
        var size = maxSize
        while (size >= minSize) {
            paint.textSize = size
            val out = ArrayList<String>()
            var cur = StringBuilder()
            var fits = true
            for (word in words) {
                val cand = if (cur.isEmpty()) word else "$cur $word"
                if (paint.measureText(cand) <= maxW) {
                    cur = StringBuilder(cand)
                } else {
                    if (cur.isNotEmpty()) {
                        out.add(cur.toString())
                        cur = StringBuilder(word)
                    } else {
                        // Satu kata sangat panjang melebihi maxW -> kecilkan font
                        fits = false
                        break
                    }
                }
            }
            if (cur.isNotEmpty()) out.add(cur.toString())
            if (fits && out.size <= maxLines && out.all { paint.measureText(it) <= maxW }) {
                return size to out
            }
            size -= max(1.5f, (maxSize - minSize) / 16f)
        }
        paint.textSize = minSize
        val fallback = ArrayList<String>()
        var cur = StringBuilder()
        for (word in words) {
            val cand = if (cur.isEmpty()) word else "$cur $word"
            if (paint.measureText(cand) <= maxW || cur.isEmpty()) {
                cur = StringBuilder(cand)
            } else {
                fallback.add(cur.toString())
                cur = StringBuilder(word)
            }
        }
        if (cur.isNotEmpty()) fallback.add(cur.toString())
        return minSize to fallback.take(maxLines)
    }

    private fun drawWatermark(
        c: Canvas,
        w: Int,
        h: Int,
        u: Float,
        wm: String,
        textColor: Int = Color.argb(190, 240, 244, 252),
        pillBg: Int = 0,
        bottomY: Float = h - 30f * u,
    ) {
        val label = wm.ifBlank { "Vortex Music" }
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textSize = 16.5f * u
        tp.textAlign = Paint.Align.LEFT
        val tw = tp.measureText(label)
        val iconS = 19f * u
        val gap = 7f * u
        val totalW = (if (logo != null) iconS + gap else 0f) + tw

        if (pillBg != 0) {
            val padX = 14f * u
            val padY = 6f * u
            val rect = RectF(
                (w - totalW) * 0.5f - padX,
                bottomY - iconS * 0.5f - padY,
                (w + totalW) * 0.5f + padX,
                bottomY + iconS * 0.5f + padY
            )
            p.reset()
            p.color = pillBg
            c.drawRoundRect(rect, rect.height() * 0.5f, rect.height() * 0.5f, p)
        }

        val startX = (w - totalW) * 0.5f
        logo?.let {
            c.drawBitmap(
                it,
                null,
                RectF(startX, bottomY - iconS * 0.5f, startX + iconS, bottomY + iconS * 0.5f),
                Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = Color.alpha(textColor).coerceIn(130, 235) }
            )
        }
        tp.color = textColor
        c.drawText(label, startX + (if (logo != null) iconS + gap else 0f), bottomY + tp.textSize * 0.34f, tp)
    }

    // -----------------------------------------------------------------------------------------
    // 1. "3D Moon Orbit"
    // -----------------------------------------------------------------------------------------

    private fun drawMoonOrbit3D(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val u = min(w, h) / 720f
        val isWide = w > h
        val sec = tMs / 1000f
        val st = resolveLyricState(tMs, durMs, startMs, m)
        val pulse = beatPulse(tMs, m)

        // Langit malam berbintang dalam
        p.reset()
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(Color.rgb(2, 4, 12), Color.rgb(7, 13, 30), Color.rgb(12, 20, 42)),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Bintang berkelap-kelip halus
        for (i in 0 until 72) {
            val sx = ((i * 97 + 13) % 1000) / 1000f * w
            val sy = ((i * 53 + 29) % 760) / 1000f * h
            val r = (1.0f + (i % 4) * 0.65f) * u
            val tw = 0.40f + 0.60f * sin(sec * (1.2f + (i % 5) * 0.55f) + i * 1.9f)
            p.reset()
            p.color = Color.argb((220 * tw).toInt().coerceIn(30, 235), 225, 236, 255)
            c.drawCircle(sx, sy, r, p)
        }

        val moonCx = w * 0.50f
        val moonCy = h * (if (isWide) 0.40f else 0.36f)
        val moonR = min(w, h) * (if (isWide) 0.19f else 0.175f)
        val orbitRx = w * (if (isWide) 0.36f else 0.43f)
        val orbitRy = moonR * (if (isWide) 0.56f else 0.62f)

        // Siapkan karakter orbit 3D dari baris lirik aktif
        val orbitText = st.text.uppercase().ifBlank { "VORTEX MUSIC" }
        val chars = orbitText.toCharArray()
        val n = chars.size.coerceAtLeast(1)

        // Auto-scale ukuran teks agar lirik panjang tetap proporsional & tidak keluar frame
        val baseFs = ((if (isWide) 46f else 52f) * u * (14f / max(14f, n.toFloat())).coerceIn(0.48f, 1.0f))
        val spanRad = min(PI.toFloat() * 1.55f, max(PI.toFloat() * 0.62f, n * 0.105f))
        val enterEase = easeOutCubic((st.elapsedMs / 420f).coerceIn(0f, 1f))
        // Rotasi orbit mulus melewati bagian depan bulan selama baris dinyanyikan
        val orbitPhase = -0.35f + st.lineProg * 0.75f + sin(sec * 0.6f) * 0.06f

        class OrbitGlyph(
            val ch: String,
            val x: Float,
            val y: Float,
            val z: Float,
            val scale: Float,
            val alpha: Float,
        )

        val glyphs = ArrayList<OrbitGlyph>(n)
        for (i in 0 until n) {
            val frac = if (n > 1) (i.toFloat() / (n - 1) - 0.5f) else 0f
            val theta = frac * spanRad - orbitPhase
            val z = cos(theta) // +1 = tepat di depan bulan, -1 = belakang bulan
            val xOff = sin(theta) * orbitRx
            val yOff = cos(theta) * orbitRy * 0.85f + sin(theta) * (-18f * u) // sedikit miring 3D
            val depthNorm = ((z + 1f) * 0.5f).coerceIn(0f, 1f)
            val sc = (0.58f + 0.56f * depthNorm) * (0.85f + 0.15f * enterEase)
            val al = (0.28f + 0.72f * depthNorm) * enterEase
            glyphs.add(
                OrbitGlyph(
                    ch = chars[i].toString(),
                    x = moonCx + xOff,
                    y = moonCy + yOff + (1f - enterEase) * 18f * u,
                    z = z,
                    scale = sc,
                    alpha = al,
                )
            )
        }

        fun drawGlyph3D(g: OrbitGlyph) {
            if (g.ch.isBlank() || g.alpha <= 0.02f) return
            val fs = baseFs * g.scale
            tp.reset()
            tp.isAntiAlias = true
            tp.typeface = sansBold
            tp.textSize = fs
            tp.textAlign = Paint.Align.CENTER

            // Ekstrusi / bayangan 3D berlapis
            val extrudeSteps = 5
            val aMain = (255 * g.alpha).toInt().coerceIn(0, 255)
            for (d in extrudeSteps downTo 1) {
                val df = d.toFloat()
                val shade = (45 + (extrudeSteps - d) * 24).coerceIn(30, 175)
                tp.color = Color.argb((aMain * 0.85f).toInt(), shade, shade + 14, (shade + 42).coerceAtMost(230))
                c.drawText(g.ch, g.x + df * 1.15f * u * g.scale, g.y + df * 1.35f * u * g.scale, tp)
            }
            // Wajah depan putih terang + glow tipis
            tp.setShadowLayer(12f * u * g.scale, 0f, 0f, Color.argb((aMain * 0.72f).toInt(), 185, 220, 255))
            tp.color = Color.argb(aMain, 255, 255, 255)
            c.drawText(g.ch, g.x, g.y, tp)
            tp.clearShadowLayer()
        }

        // 1) Gambar sisi belakang orbit (z < 0)
        glyphs.filter { it.z < 0f }.sortedBy { it.z }.forEach { drawGlyph3D(it) }

        // 2) Bulan purnama bercahaya terang di tengah atas
        val glowR = moonR * (2.65f + 0.14f * pulse)
        p.reset()
        p.shader = RadialGradient(
            moonCx, moonCy, glowR,
            intArrayOf(
                Color.argb((145 + 30 * pulse).toInt().coerceIn(0, 210), 220, 236, 255),
                Color.argb(62, 130, 175, 245),
                Color.argb(18, 60, 100, 190),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.36f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(moonCx, moonCy, glowR, p)
        p.shader = null

        // Cakram bulan
        p.reset()
        p.shader = RadialGradient(
            moonCx - moonR * 0.24f, moonCy - moonR * 0.24f, moonR * 1.25f,
            intArrayOf(Color.rgb(255, 254, 248), Color.rgb(235, 240, 250), Color.rgb(185, 198, 224)),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(moonCx, moonCy, moonR, p)
        p.shader = null

        // Kawah bulan halus
        val craters = arrayOf(
            floatArrayOf(-0.28f, -0.18f, 0.20f),
            floatArrayOf(0.24f, -0.26f, 0.14f),
            floatArrayOf(0.14f, 0.22f, 0.23f),
            floatArrayOf(-0.34f, 0.24f, 0.13f),
            floatArrayOf(-0.04f, 0.02f, 0.11f),
        )
        p.reset()
        for (cr in craters) {
            p.color = Color.argb(28, 90, 108, 145)
            c.drawCircle(moonCx + cr[0] * moonR, moonCy + cr[1] * moonR, cr[2] * moonR, p)
        }

        // 3) Gambar sisi depan orbit (z >= 0) tepat di depan bulan
        glyphs.filter { it.z >= 0f }.sortedBy { it.z }.forEach { drawGlyph3D(it) }

        // 4) Lapisan awan gelap berkabut bergerak pelan di bagian bawah
        val cloudBaseY = h * (if (isWide) 0.78f else 0.74f)
        for (layer in 0 until 3) {
            val drift = (sec * (10f + layer * 7f) * u) % (w * 1.35f)
            val ly = cloudBaseY + layer * (h * 0.075f)
            val cloudAlpha = when (layer) { 0 -> 150; 1 -> 195; else -> 235 }
            val cCol = when (layer) {
                0 -> Color.rgb(18, 28, 56)
                1 -> Color.rgb(11, 17, 36)
                else -> Color.rgb(6, 9, 20)
            }
            for (ci in -1..6) {
                val cx = ci * (w * 0.24f) + drift * (if (layer % 2 == 0) 1f else -0.8f) - w * 0.2f
                val rad = (115f + (ci * 31 % 55) + layer * 26f) * u
                val cy = ly + sin(ci * 1.4f + layer) * 18f * u
                p.reset()
                p.shader = RadialGradient(
                    cx, cy, rad,
                    intArrayOf(
                        Color.argb(cloudAlpha, Color.red(cCol), Color.green(cCol), Color.blue(cCol)),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                c.drawCircle(cx, cy, rad, p)
                p.shader = null
            }
        }
        p.reset()
        p.shader = LinearGradient(
            0f, h * 0.72f, 0f, h.toFloat(),
            intArrayOf(Color.TRANSPARENT, Color.argb(180, 5, 8, 18), Color.argb(245, 3, 5, 12)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, h * 0.72f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        drawWatermark(c, w, h, u, m.watermark, Color.argb(195, 225, 236, 255), bottomY = h - 32f * u)
    }

    // -----------------------------------------------------------------------------------------
    // 2. "Y2K Duotone"
    // -----------------------------------------------------------------------------------------

    private fun drawY2kDuotone(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val u = min(w, h) / 720f
        val sec = tMs / 1000f
        val st = resolveLyricState(tMs, durMs, startMs, m)
        val pulse = beatPulse(tMs, m)

        // Latar biru kobalt pekat (#0022FF / #0A38FF)
        val blueTop = Color.rgb((4 + 8 * pulse).toInt().coerceIn(0, 24), (36 + 22 * pulse).toInt().coerceIn(0, 72), 255)
        val blueBot = Color.rgb(0, 26, 235)
        p.reset()
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), blueTop, blueBot, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Tekstur halftone retro di latar
        p.reset()
        p.color = Color.argb(46, 0, 0, 0)
        val hStep = 22f * u
        var hy = hStep * 0.5f
        var row = 0
        while (hy < h) {
            var hx = (if (row % 2 == 0) 0f else hStep * 0.5f)
            while (hx < w) {
                val rDot = (2.1f + 0.8f * sin(hx * 0.01f + hy * 0.01f)) * u
                c.drawCircle(hx, hy, rDot, p)
                hx += hStep
            }
            hy += hStep
            row++
        }

        // Grafis Y2K: lingkaran konsentris, bentuk geometris abstrak, dan bintang 4-ujung
        fun drawY2kStar(cx: Float, cy: Float, outerR: Float, rotDeg: Float, col: Int) {
            val innerR = outerR * 0.24f
            val path = Path().apply {
                moveTo(0f, -outerR); lineTo(innerR, -innerR); lineTo(outerR, 0f); lineTo(innerR, innerR)
                lineTo(0f, outerR); lineTo(-innerR, innerR); lineTo(-outerR, 0f); lineTo(-innerR, -innerR)
                close()
            }
            c.save()
            c.translate(cx, cy)
            c.rotate(rotDeg)
            p.reset(); p.color = col
            c.drawPath(path, p)
            c.restore()
        }

        // Cincin geometris besar di sudut
        p.reset()
        p.style = Paint.Style.STROKE
        p.color = Color.argb(175, 5, 6, 12)
        p.strokeWidth = 6f * u
        val ringR = min(w, h) * (0.28f + 0.02f * pulse)
        c.drawCircle(w * 0.86f, h * 0.14f, ringR, p)
        p.strokeWidth = 2.5f * u
        c.drawCircle(w * 0.86f, h * 0.14f, ringR * 0.72f, p)
        c.drawCircle(w * 0.14f, h * 0.84f, ringR * 0.82f, p)
        p.style = Paint.Style.FILL

        // Bintang Y2K berputar halus
        drawY2kStar(w * 0.15f, h * 0.15f, (42f + 8f * pulse) * u, sec * 24f, Color.rgb(6, 7, 14))
        drawY2kStar(w * 0.84f, h * 0.80f, (52f + 10f * pulse) * u, -sec * 18f, Color.rgb(6, 7, 14))
        drawY2kStar(w * 0.82f, h * 0.24f, 22f * u, sec * 35f, Color.argb(165, 255, 255, 255))

        // Strip label atas Y2K
        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 14f * u
        tp.color = Color.rgb(6, 7, 14)
        c.drawText("SYS//Y2K.0${(st.activeIdx % 9) + 1}", 26f * u, 48f * u, tp)
        tp.textAlign = Paint.Align.RIGHT
        c.drawText(m.title.uppercase().take(20), w - 26f * u, 48f * u, tp)
        tp.textAlign = Paint.Align.LEFT

        // Tipografi ekstra tebal condensed hitam pekat berukuran raksasa, slam per kata!
        val words = st.text.uppercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        val safeWords = if (words.isEmpty()) listOf("VORTEX") else words
        val totalW = safeWords.size
        val revealFloat = (st.lineProg * (totalW + 0.35f)).coerceIn(0.15f, totalW.toFloat())
        val shownCount = kotlin.math.ceil(revealFloat).toInt().coerceIn(1, totalW)

        // Kelompokkan kata ke 1..4 baris agar penuh & tidak terpotong
        val maxRows = if (totalW <= 3) totalW else min(4, (totalW + 1) / 2)
        val rows = ArrayList<List<Int>>()
        val perRow = kotlin.math.ceil(totalW.toFloat() / maxRows).toInt().coerceAtLeast(1)
        var wi = 0
        while (wi < totalW) {
            val end = min(totalW, wi + perRow)
            rows.add((wi until end).toList())
            wi = end
        }

        val maxAreaW = w * 0.90f
        val maxAreaH = h * 0.66f
        val targetRowH = maxAreaH / rows.size.coerceAtLeast(1)
        val blockCenterY = h * 0.50f
        val totalBlockH = rows.size * targetRowH
        val startY = blockCenterY - totalBlockH * 0.5f

        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textScaleX = 0.72f // Condensed ekstra tebal
        tp.textAlign = Paint.Align.CENTER

        for (rIdx in rows.indices) {
            val wordIndices = rows[rIdx]
            val visibleIndices = wordIndices.filter { it < shownCount }
            if (visibleIndices.isEmpty()) continue
            val rowText = visibleIndices.joinToString(" ") { safeWords[it] }
            val fullRowText = wordIndices.joinToString(" ") { safeWords[it] }

            // Auto-scale berdasarkan fullRowText agar baris tidak loncat ukuran saat kata masuk
            val maxFs = min(targetRowH * 0.92f, 150f * u)
            val fs = fitSingleLineSize(tp, fullRowText, maxAreaW, maxFs, 28f * u)
            tp.textSize = fs

            // Efek slam menghentak pada baris yang baru saja menerima kata baru
            val newestWordInRow = visibleIndices.last()
            val wordLocalProg = (revealFloat - newestWordInRow).coerceIn(0f, 1f)
            val slamScale = 1f + (1f - easeOutExpo(wordLocalProg)) * 0.30f
            val rowCy = startY + (rIdx + 0.5f) * targetRowH

            c.save()
            c.translate(w * 0.5f, rowCy)
            c.scale(slamScale, slamScale)
            // Garis aksen tipis di belakang baris aktif
            if (newestWordInRow == shownCount - 1) {
                val tw = tp.measureText(rowText)
                p.reset(); p.color = Color.argb(42, 255, 255, 255)
                c.drawRect(-tw * 0.52f, -fs * 0.44f, tw * 0.52f, fs * 0.44f, p)
            }
            tp.color = Color.rgb(5, 6, 10)
            c.drawText(rowText, 0f, fs * 0.34f, tp)
            c.restore()
        }
        tp.textScaleX = 1f

        drawWatermark(
            c, w, h, u, m.watermark,
            textColor = Color.rgb(6, 46, 255),
            pillBg = Color.rgb(6, 7, 12),
            bottomY = h - 34f * u
        )
    }

    // -----------------------------------------------------------------------------------------
    // 3. "Kinetic Mograph"
    // -----------------------------------------------------------------------------------------

    private fun drawKineticMograph(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val u = min(w, h) / 720f
        val sec = tMs / 1000f
        val st = resolveLyricState(tMs, durMs, startMs, m)
        val pulse = beatPulse(tMs, m)

        // Latar hitam pekat minimalis
        c.drawColor(Color.rgb(5, 5, 7))

        val cx = w * 0.50f
        val cy = h * 0.46f
        val outerR = min(w, h) * 0.36f

        // Huruf hantu (ghost letters) raksasa sangat redup di belakang lingkaran
        val ghostWord = st.text.replace(Regex("[^A-Za-z0-9]"), "").uppercase().take(3).ifBlank { "VM" }
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textSize = min(w, h) * 0.62f
        tp.textAlign = Paint.Align.CENTER
        tp.color = Color.argb(15, 255, 255, 255)
        val ghostDriftX = sin(sec * 0.5f) * 18f * u
        c.drawText(ghostWord, cx + ghostDriftX, cy + tp.textSize * 0.34f, tp)

        // Lingkaran tipis konsentris + garis putus-putus + dial/tick berputar halus
        p.reset()
        p.style = Paint.Style.STROKE
        p.color = Color.argb(72, 255, 255, 255)
        p.strokeWidth = 1.5f * u
        c.drawCircle(cx, cy, outerR, p)

        // Arc progres aktif di lingkar luar
        p.color = Color.argb(220, 255, 255, 255)
        p.strokeWidth = 2.4f * u
        val arcRect = RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
        c.drawArc(arcRect, -90f, 360f * st.lineProg, false, p)

        // Lingkaran putus-putus berputar searah jarum jam
        val dashR = outerR * 0.87f
        c.save()
        c.rotate(sec * 11f, cx, cy)
        p.reset()
        p.style = Paint.Style.STROKE
        p.color = Color.argb(115, 255, 255, 255)
        p.strokeWidth = 1.5f * u
        p.pathEffect = DashPathEffect(floatArrayOf(10f * u, 12f * u), 0f)
        c.drawCircle(cx, cy, dashR, p)
        p.pathEffect = null
        c.restore()

        // Tanda tick / dial melingkar berputar berlawanan arah jarum jam
        val tickOuterR = outerR * 0.78f
        c.save()
        c.rotate(-sec * 7.5f, cx, cy)
        p.reset()
        p.style = Paint.Style.STROKE
        for (ti in 0 until 60) {
            val isMajor = ti % 5 == 0
            val ang = (ti * 6.0 * PI / 180.0)
            val inner = tickOuterR - (if (isMajor) 13f else 6f) * u
            p.strokeWidth = (if (isMajor) 1.9f else 1.0f) * u
            p.color = Color.argb(if (isMajor) 175 else 75, 255, 255, 255)
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()
            c.drawLine(cx + cosA * inner, cy + sinA * inner, cx + cosA * tickOuterR, cy + sinA * tickOuterR, p)
        }
        c.restore()

        // Teks lirik putih bersih (lowercase modern) di pusat lingkaran dengan auto-scale
        val enterEase = easeOutCubic((st.elapsedMs / 320f).coerceIn(0f, 1f))
        val lyricLower = st.text.lowercase()
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansMed
        tp.textAlign = Paint.Align.CENTER
        val maxInnerW = tickOuterR * 1.62f
        val (fs, wrapped) = wrapAutoScale(tp, lyricLower, maxInnerW, maxLines = 4, maxSize = 36f * u, minSize = 16f * u)
        tp.textSize = fs
        tp.color = Color.argb((255 * enterEase).toInt().coerceIn(0, 255), 255, 255, 255)
        val stepY = fs * 1.32f
        val textBlockH = wrapped.size * stepY
        val baseY = cy - textBlockH * 0.5f + fs * 0.90f + (1f - enterEase) * 14f * u
        for (i in wrapped.indices) {
            c.drawText(wrapped[i], cx, baseY + i * stepY, tp)
        }

        // Bagian bawah: garis telemetri tipis (kode waktu/progres) + bar equalizer minimalis putih
        val marginX = w * 0.10f
        val lineW = w - marginX * 2f
        val eqBaseY = h - 106f * u
        val eqMaxH = 26f * u
        val eqBars = 24
        val eqSlot = lineW / eqBars
        val eqBarW = (eqSlot * 0.36f).coerceAtLeast(2f * u)
        p.reset()
        p.style = Paint.Style.FILL
        for (bi in 0 until eqBars) {
            val norm = (bi + 0.5f) / eqBars
            val bell = 0.35f + 0.65f * sin(norm * PI.toFloat())
            val wave = 0.5f + 0.5f * sin(sec * (4.8f + (bi % 4) * 0.8f) + bi * 0.65f)
            val bh = ((0.14f + (0.55f * pulse + 0.45f * wave) * bell) * eqMaxH).coerceIn(3f * u, eqMaxH)
            val bx = marginX + bi * eqSlot + (eqSlot - eqBarW) * 0.5f
            p.color = Color.argb((140 + 115 * (bh / eqMaxH)).toInt().coerceIn(80, 255), 255, 255, 255)
            c.drawRect(bx, eqBaseY - bh, bx + eqBarW, eqBaseY, p)
        }

        // Garis telemetri + timecode
        val telY = eqBaseY + 18f * u
        p.reset()
        p.color = Color.argb(65, 255, 255, 255)
        p.strokeWidth = 1.2f * u
        c.drawLine(marginX, telY, marginX + lineW, telY, p)
        p.color = Color.WHITE
        p.strokeWidth = 2.0f * u
        c.drawLine(marginX, telY, marginX + lineW * st.clipProg, telY, p)

        val curSec = (tMs / 1000f)
        val totSec = (durMs / 1000f).coerceAtLeast(1f)
        val timeCode = "%02d:%05.2f / %02d:%02d".format(
            (curSec / 60f).toInt(), curSec % 60f,
            (totSec / 60f).toInt(), (totSec % 60f).toInt()
        )
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = boldMono
        tp.textSize = 12.5f * u
        tp.color = Color.argb(175, 255, 255, 255)
        tp.textAlign = Paint.Align.LEFT
        c.drawText(timeCode, marginX, telY + 18f * u, tp)
        tp.textAlign = Paint.Align.RIGHT
        c.drawText("SEQ %02d  •  %02d%%".format(st.activeIdx + 1, (st.clipProg * 100).toInt()), marginX + lineW, telY + 18f * u, tp)
        tp.textAlign = Paint.Align.LEFT

        drawWatermark(c, w, h, u, m.watermark, Color.argb(180, 255, 255, 255), bottomY = h - 30f * u)
    }

    // -----------------------------------------------------------------------------------------
    // 4. "CRT Repeat"
    // -----------------------------------------------------------------------------------------

    private fun drawCrtRepeat(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val u = min(w, h) / 720f
        val sec = tMs / 1000f
        val st = resolveLyricState(tMs, durMs, startMs, m)
        val pulse = beatPulse(tMs, m)

        // Latar monitor CRT retro gelap
        c.drawColor(Color.rgb(7, 6, 12))

        // Ambient phosphor glow tipis di tengah layar
        p.reset()
        p.shader = RadialGradient(
            w * 0.5f, h * 0.5f, max(w, h) * 0.62f,
            intArrayOf(Color.argb(46, 140, 40, 200), Color.argb(22, 0, 210, 240), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        val lyricUpper = st.text.uppercase().ifBlank { "VORTEX MUSIC" }
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textAlign = Paint.Align.CENTER

        // Auto-scale agar baris lirik panjang selalu muat penuh tanpa terpotong di tepi layar
        val maxTextW = w * 0.86f
        val baseFs = fitSingleLineSize(tp, lyricUpper, maxTextW, 64f * u, 20f * u)
        tp.textSize = baseFs

        val rowStepY = max(baseFs * 1.24f, 44f * u)
        val topPad = 48f * u
        val botPad = h - 78f * u
        val usableH = (botPad - topPad).coerceAtLeast(rowStepY)
        val rowCount = (usableH / rowStepY).toInt().coerceIn(5, 16)
        val actualStep = usableH / rowCount
        val centerRow = rowCount / 2

        val flicker = 0.94f + 0.06f * sin(sec * 42f)
        val glitchTick = (tMs / 140f).toInt()
        val enterEase = easeOutCubic((st.elapsedMs / 240f).coerceIn(0f, 1f))

        for (ri in 0 until rowCount) {
            val cy = topPad + (ri + 0.5f) * actualStep + baseFs * 0.34f
            val distFromCenter = abs(ri - centerRow).toFloat() / max(1f, centerRow.toFloat())
            val rowAlpha = ((1f - distFromCenter * 0.52f) * 255f * flicker * enterEase).toInt().coerceIn(55, 255)

            // Efek glitch geser horizontal ringan pada beberapa baris secara bergantian
            val isGlitchRow = ((ri + glitchTick) % 4 == 0)
            val glitchDir = if ((ri + glitchTick) % 2 == 0) 1f else -1f
            val glitchShift = if (isGlitchRow) {
                glitchDir * (5f + ((ri * 17 + glitchTick * 11) % 14)) * u * (0.6f + 0.4f * pulse)
            } else 0f

            // Chromatic Aberration (RGB split cyan & pink/ungu)
            val rgbOff = (if (isGlitchRow) 4.8f else 2.6f) * u
            val cx = w * 0.5f + glitchShift

            // Cyan channel (kiri)
            tp.color = Color.argb((rowAlpha * 0.78f).toInt(), 0, 235, 255)
            c.drawText(lyricUpper, cx - rgbOff, cy, tp)

            // Pink / Ungu channel (kanan)
            tp.color = Color.argb((rowAlpha * 0.78f).toInt(), 235, 52, 215)
            c.drawText(lyricUpper, cx + rgbOff, cy + 0.8f * u, tp)

            // Putih utama di tengah
            tp.color = Color.argb(rowAlpha, 248, 246, 255)
            c.drawText(lyricUpper, cx, cy, tp)
        }

        // Garis scanline CRT halus di seluruh layar
        p.reset()
        p.color = Color.argb(58, 0, 0, 0)
        p.strokeWidth = 1.6f * u
        val scanGap = (4.2f * u).coerceAtLeast(3f)
        var sy = 0f
        while (sy < h) {
            c.drawLine(0f, sy, w.toFloat(), sy, p)
            sy += scanGap
        }

        // Vignette tepi layar monitor CRT
        p.reset()
        p.shader = RadialGradient(
            w * 0.5f, h * 0.5f, max(w, h) * 0.68f,
            intArrayOf(Color.TRANSPARENT, Color.argb(75, 0, 0, 0), Color.argb(215, 0, 0, 0)),
            floatArrayOf(0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        drawWatermark(
            c, w, h, u, m.watermark,
            textColor = Color.argb(225, 245, 240, 255),
            pillBg = Color.argb(190, 12, 10, 20),
            bottomY = h - 34f * u
        )
    }

    // -----------------------------------------------------------------------------------------
    // 5. "Poster Type" (Editorial Swiss Modern)
    // -----------------------------------------------------------------------------------------

    private fun drawPosterType(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val u = min(w, h) / 720f
        val st = resolveLyricState(tMs, durMs, startMs, m)
        val pulse = beatPulse(tMs, m)

        val crimson = Color.rgb(217, 38, 28)   // #D9261C
        val cream = Color.rgb(242, 239, 233)   // #F2EFE9
        val ink = Color.rgb(16, 16, 18)        // #101012

        val flip = st.activeIdx % 2 == 1
        val bgCol = if (flip) crimson else cream
        val bandCol = if (flip) cream else crimson

        // Latar dasar poster
        c.drawColor(bgCol)

        // Blok-blok miring Swiss editorial
        val tiltDeg = if (flip) 8.5f else -9.5f
        val enterEase = easeOutExpo((st.elapsedMs / 280f).coerceIn(0f, 1f))
        val bandShift = (1f - enterEase) * w * 0.24f * (if (flip) -1f else 1f)

        c.save()
        c.rotate(tiltDeg, w * 0.5f, h * 0.46f)

        // Blok miring atas tipis
        p.reset()
        p.color = bandCol
        c.drawRect(-w * 0.3f, h * 0.06f, w * 1.3f, h * 0.16f, p)

        // Blok miring utama tempat lirik menghantam masuk
        val mainTop = h * 0.27f
        val mainBot = h * 0.67f
        p.color = bandCol
        c.drawRect(-w * 0.3f + bandShift, mainTop, w * 1.3f + bandShift, mainBot, p)

        // Garis tipis aksen editorial
        p.color = ink
        p.strokeWidth = 3f * u
        c.drawLine(-w * 0.3f, mainTop - 10f * u, w * 1.3f, mainTop - 10f * u, p)
        c.drawLine(-w * 0.3f, mainBot + 10f * u, w * 1.3f, mainBot + 10f * u, p)

        // Kata-kata lirik super tebal (hitam & putih) mengikuti sudut miring blok
        val maxDiagW = w * 0.84f
        val lyricUpper = st.text.uppercase().ifBlank { "VORTEX MUSIC" }
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textAlign = Paint.Align.CENTER
        val (fs, lines) = wrapAutoScale(tp, lyricUpper, maxDiagW, maxLines = 3, maxSize = 86f * u, minSize = 26f * u)
        tp.textSize = fs

        val lineH = fs * 1.12f
        val blockH = lines.size * lineH
        val blockCenterY = (mainTop + mainBot) * 0.5f
        val firstBaseY = blockCenterY - blockH * 0.5f + fs * 0.86f
        val slamScale = 1f + (1f - enterEase) * 0.22f + pulse * 0.025f

        for (i in lines.indices) {
            val dir = if (i % 2 == 0) -1f else 1f
            val slideX = (1f - enterEase) * w * 0.32f * dir
            val col = when {
                !flip && i % 2 == 0 -> cream
                !flip -> ink
                i % 2 == 0 -> ink
                else -> crimson
            }
            c.save()
            c.translate(w * 0.5f + slideX, firstBaseY + i * lineH)
            c.scale(slamScale, slamScale)
            tp.color = col
            c.drawText(lines[i], 0f, 0f, tp)
            c.restore()
        }
        c.restore()

        // Metadata kecil editorial di bagian bawah poster (nomor + judul lagu + artis)
        val footerTop = h - 122f * u
        val padX = 28f * u
        val metaFg = if (flip) cream else ink

        p.reset()
        p.color = metaFg
        p.strokeWidth = 2.2f * u
        c.drawLine(padX, footerTop, w - padX, footerTop, p)

        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = boldMono
        tp.textSize = 15f * u
        tp.color = metaFg
        tp.textAlign = Paint.Align.LEFT
        c.drawText("NO. %02d".format(st.activeIdx + 1), padX, footerTop + 26f * u, tp)

        tp.typeface = sansBold
        tp.textAlign = Paint.Align.RIGHT
        val metaTitle = TextUtils.ellipsize(
            "${m.title.uppercase()} — ${m.artist.uppercase()}",
            tp, w - padX * 2f - 90f * u, TextUtils.TruncateAt.END
        ).toString()
        c.drawText(metaTitle, w - padX, footerTop + 26f * u, tp)
        tp.textAlign = Paint.Align.LEFT

        drawWatermark(c, w, h, u, m.watermark, textColor = metaFg, bottomY = h - 34f * u)
    }

    // -----------------------------------------------------------------------------------------
    // 6. "Concert Caption"
    // -----------------------------------------------------------------------------------------

    private fun drawConcertCaption(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val u = min(w, h) / 720f
        val sec = tMs / 1000f
        val st = resolveLyricState(tMs, durMs, startMs, m)
        val pulse = beatPulse(tMs, m)

        // Latar monochrome hitam-putih panggung konser gelap
        p.reset()
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(Color.rgb(18, 18, 20), Color.rgb(10, 10, 12), Color.rgb(4, 4, 5)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Sorotan lampu panggung (volumetric spotlights) menyilang dari atas
        fun drawSpotlight(topX: Float, botCenterX: Float, spread: Float, alphaBase: Int) {
            val beam = Path().apply {
                moveTo(topX - 18f * u, -20f * u)
                lineTo(topX + 18f * u, -20f * u)
                lineTo(botCenterX + spread, h * 0.92f)
                lineTo(botCenterX - spread, h * 0.92f)
                close()
            }
            p.reset()
            p.shader = LinearGradient(
                topX, 0f, botCenterX, h * 0.90f,
                intArrayOf(
                    Color.argb((alphaBase * (0.85f + 0.15f * pulse)).toInt().coerceIn(0, 140), 255, 255, 255),
                    Color.argb((alphaBase * 0.38f).toInt(), 220, 220, 225),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawPath(beam, p)
            p.shader = null
        }

        val sway1 = sin(sec * 0.55f) * w * 0.14f
        val sway2 = cos(sec * 0.45f) * w * 0.14f
        drawSpotlight(w * 0.14f, w * 0.58f + sway1, w * 0.24f, 82)
        drawSpotlight(w * 0.86f, w * 0.42f + sway2, w * 0.24f, 82)
        drawSpotlight(w * 0.50f, w * 0.50f + sway1 * 0.4f, w * 0.28f, 64)

        // Kabut panggung lembut di belakang mikrofon
        val micCx = w * 0.50f
        val micHeadY = h * 0.44f
        p.reset()
        p.shader = RadialGradient(
            micCx, micHeadY, min(w, h) * 0.36f,
            intArrayOf(Color.argb((72 + 24 * pulse).toInt().coerceIn(0, 120), 255, 255, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(micCx, micHeadY, min(w, h) * 0.36f, p)
        p.shader = null

        // Siluet mikrofon klasik di tengah panggung
        val micR = 24f * u
        // Rim light tipis putih di pinggir kepala mic
        p.reset()
        p.color = Color.argb(145, 245, 245, 245)
        c.drawOval(RectF(micCx - micR - 2f * u, micHeadY - micR * 1.28f - 2f * u, micCx + micR + 2f * u, micHeadY + micR * 1.12f + 2f * u), p)
        // Kepala mic hitam
        p.color = Color.rgb(12, 12, 14)
        c.drawOval(RectF(micCx - micR, micHeadY - micR * 1.25f, micCx + micR, micHeadY + micR * 1.10f), p)
        // Garis kisi tipis pada mic
        p.color = Color.argb(65, 255, 255, 255)
        p.strokeWidth = 1.6f * u
        c.drawLine(micCx - micR, micHeadY - 2f * u, micCx + micR, micHeadY - 2f * u, p)
        // Leher & tiang penyangga mikrofon
        p.color = Color.rgb(10, 10, 12)
        c.drawRoundRect(RectF(micCx - 11f * u, micHeadY + micR * 0.95f, micCx + 11f * u, micHeadY + micR * 2.15f), 4f * u, 4f * u, p)
        c.drawRect(micCx - 4.5f * u, micHeadY + micR * 2.1f, micCx + 4.5f * u, h * 0.88f, p)

        // Siluet penonton konser di bagian bawah (bergoyang halus mengikuti irama)
        val crowdY = h * 0.82f
        val crowdPath = Path().apply {
            moveTo(0f, h.toFloat())
            lineTo(0f, crowdY + 20f * u)
            val heads = 16
            val step = w.toFloat() / heads
            for (i in 0..heads) {
                val hx = i * step
                val bob = sin(sec * 3.2f + i * 1.3f) * (3.5f + 2.5f * pulse) * u
                val hOff = ((i * 29) % 24 - 12) * u
                lineTo(hx, crowdY + hOff + bob)
            }
            lineTo(w.toFloat(), h.toFloat())
            close()
        }
        p.reset()
        p.color = Color.rgb(5, 5, 6)
        c.drawPath(crowdPath, p)
        for (i in 0 until 15) {
            val hx = (i + 0.5f) * (w.toFloat() / 15f)
            val bob = sin(sec * 3.2f + i * 1.3f) * (3.5f + 2.5f * pulse) * u
            val headR = (18f + (i % 4) * 4f) * u
            val hy = crowdY + ((i * 19) % 20 - 6) * u + bob
            c.drawCircle(hx, hy, headR, p)
            // Beberapa tangan penonton terangkat
            if (i % 4 == 1) {
                val armW = 7f * u
                val armH = (44f + (i % 3) * 14f) * u
                c.save()
                c.translate(hx + headR * 0.5f, hy - headR * 0.4f)
                c.rotate(sin(sec * 2.6f + i) * 12f)
                c.drawRoundRect(RectF(-armW * 0.5f, -armH, armW * 0.5f, 0f), armW * 0.5f, armW * 0.5f, p)
                c.restore()
            }
        }

        // Tekstur film grain monochrome halus
        val grainFrame = (tMs / 66f).toInt()
        p.reset()
        for (gi in 0 until 90) {
            val hash = (gi * 2654435761L + grainFrame * 2246822519L).toInt()
            val gx = ((hash and 0xFFFF) / 65535f) * w
            val gy = (((hash ushr 16) and 0xFFFF) / 65535f) * h
            val bright = (gi % 2 == 0)
            p.color = if (bright) Color.argb(24, 255, 255, 255) else Color.argb(30, 0, 0, 0)
            c.drawCircle(gx, gy, 1.3f * u, p)
        }

        // Lirik minimalis di bagian bawah tengah di dalam tanda kurung siku kuning hangat/putih lembut: [ teks lirik ]
        val enterEase = easeOutCubic((st.elapsedMs / 260f).coerceIn(0f, 1f))
        val captionRaw = "[ ${st.text} ]"
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansMed
        tp.textAlign = Paint.Align.CENTER
        val (capFs, capLines) = wrapAutoScale(tp, captionRaw, w * 0.84f, maxLines = 2, maxSize = 27f * u, minSize = 16f * u)
        tp.textSize = capFs
        tp.setShadowLayer(8f * u, 0f, 2f * u, Color.argb(215, 0, 0, 0))
        tp.color = Color.argb((248 * enterEase).toInt().coerceIn(0, 255), 253, 236, 152) // kuning hangat lembut

        val capStep = capFs * 1.34f
        val capBaseY = h - 98f * u - (capLines.size - 1) * capStep * 0.5f
        for (i in capLines.indices) {
            c.drawText(capLines[i], w * 0.5f, capBaseY + i * capStep, tp)
        }
        tp.clearShadowLayer()

        drawWatermark(c, w, h, u, m.watermark, Color.argb(170, 230, 230, 230), bottomY = h - 30f * u)
    }

    private fun drawCyberOrbitHud(
        c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams
    ) {
        val pulse = beatPulse(tMs, m)
        val prog = (tMs / durMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        val absMs = startMs + tMs.toLong()
        val sortedLyrics = m.lyrics.filter { it.second.isNotBlank() }
        val curIdx = sortedLyrics.indexOfLast { it.first <= absMs }.coerceAtLeast(0)
        val curText = sortedLyrics.getOrNull(curIdx)?.second ?: m.title
        val curStart = sortedLyrics.getOrNull(curIdx)?.first ?: startMs
        val nextStart = sortedLyrics.getOrNull(curIdx + 1)?.first ?: (startMs + durMs)
        val lineProg = ((absMs - curStart).toFloat() / (nextStart - curStart).coerceAtLeast(400L).toFloat()).coerceIn(0f, 1f)
        val line = curText.ifBlank { m.title }.uppercase()
        val words = line.split(" ").filter { it.isNotBlank() }
        val wordIdx = ((lineProg * words.size).toInt()).coerceIn(0, (words.size - 1).coerceAtLeast(0))
        val activeWord = words.getOrElse(wordIdx) { line }

        val phase = when {
            prog < 0.28f -> 0
            prog < 0.55f -> 1
            prog < 0.80f -> 2
            else -> 3
        }

        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
        }
        val txtPaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        }

        if (phase == 0 || phase == 3) {
            c.drawColor(android.graphics.Color.rgb(8, 5, 10))
            bgPaint.shader = android.graphics.RadialGradient(
                w * 0.5f, h * 0.45f, w * 0.85f,
                intArrayOf(android.graphics.Color.argb(145, 195, 22, 48), android.graphics.Color.rgb(8, 5, 10)),
                null, android.graphics.Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
            bgPaint.shader = null

            val cx = w * 0.5f
            val cy = h * 0.44f
            val ringR = w * 0.36f
            val ringText = (line + " • " + m.artist.uppercase() + " • ").repeat(3)
            val orbitPath = android.graphics.Path().apply {
                addCircle(cx, cy, ringR, android.graphics.Path.Direction.CW)
            }
            c.save()
            c.rotate((tMs * 0.022f) % 360f, cx, cy)
            strokePaint.color = android.graphics.Color.argb(65, 255, 80, 105)
            strokePaint.strokeWidth = w * 0.003f
            c.drawCircle(cx, cy, ringR * 0.90f, strokePaint)
            c.drawCircle(cx, cy, ringR * 1.10f, strokePaint)
            txtPaint.color = android.graphics.Color.argb(185, 255, 220, 226)
            txtPaint.textSize = w * 0.032f
            c.drawTextOnPath(ringText, orbitPath, 0f, 0f, txtPaint)
            c.restore()

            val cardW = w * 0.62f
            val cardH = h * 0.14f
            val cardRect = android.graphics.RectF(cx - cardW / 2f, cy - cardH / 2f, cx + cardW / 2f, cy + cardH / 2f)
            bgPaint.color = android.graphics.Color.argb(150, 22, 14, 22)
            c.drawRoundRect(cardRect, w * 0.04f, w * 0.04f, bgPaint)
            strokePaint.color = android.graphics.Color.argb(110, 255, 110, 130)
            strokePaint.strokeWidth = w * 0.004f
            c.drawRoundRect(cardRect, w * 0.04f, w * 0.04f, strokePaint)

            txtPaint.color = android.graphics.Color.WHITE
            txtPaint.textSize = fitSingleLineSize(txtPaint, m.title, cardW * 0.85f, w * 0.045f, w * 0.026f)
            c.drawText(m.title, cx, cy - cardH * 0.08f, txtPaint)
            txtPaint.color = android.graphics.Color.argb(180, 255, 160, 175)
            txtPaint.textSize = w * 0.028f
            c.drawText(m.artist, cx, cy + cardH * 0.24f, txtPaint)

            val scale = 1f + pulse * 0.08f
            c.save()
            c.scale(scale, scale, cx, h * 0.72f)
            txtPaint.color = android.graphics.Color.WHITE
            txtPaint.textSize = fitSingleLineSize(txtPaint, activeWord, w * 0.86f, w * 0.13f, w * 0.055f)
            c.drawText(activeWord, cx, h * 0.72f, txtPaint)
            c.restore()
        } else if (phase == 1) {
            c.drawColor(android.graphics.Color.rgb(5, 10, 22))
            bgPaint.shader = android.graphics.RadialGradient(
                w * 0.5f, h * 0.5f, w * 0.9f,
                intArrayOf(android.graphics.Color.argb(130, 24, 98, 210), android.graphics.Color.rgb(5, 10, 22)),
                null, android.graphics.Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
            bgPaint.shader = null

            txtPaint.color = android.graphics.Color.argb(42, 140, 200, 255)
            txtPaint.textSize = w * 0.055f
            val drift = (tMs * 0.04f) % (h * 0.14f)
            for (row in -1..8) {
                val y = row * (h * 0.14f) - drift
                c.drawText(line, w * 0.5f, y, txtPaint)
            }

            txtPaint.textSize = fitSingleLineSize(txtPaint, activeWord, w * 0.88f, w * 0.15f, w * 0.06f)
            txtPaint.color = if (wordIdx % 2 == 0) android.graphics.Color.WHITE else android.graphics.Color.rgb(56, 189, 248)
            c.drawText(activeWord, w * 0.5f, h * 0.50f, txtPaint)

            txtPaint.color = android.graphics.Color.argb(180, 200, 230, 255)
            txtPaint.textSize = fitSingleLineSize(txtPaint, line, w * 0.84f, w * 0.036f, w * 0.022f)
            c.drawText(line, w * 0.5f, h * 0.58f, txtPaint)
        } else {
            val isRedGrid = prog > 0.68f
            c.drawColor(if (isRedGrid) android.graphics.Color.rgb(16, 4, 8) else android.graphics.Color.rgb(4, 9, 20))
            val gridCol = if (isRedGrid) android.graphics.Color.argb(145, 255, 50, 80) else android.graphics.Color.argb(145, 56, 189, 248)
            strokePaint.color = gridCol
            strokePaint.strokeWidth = w * 0.003f

            val horizonY = h * 0.50f
            val scroll = (tMs * 0.0018f) % 1f
            for (i in 1..10) {
                val f = ((i + scroll) / 10f)
                val dy = (f * f) * (h * 0.50f)
                c.drawLine(0f, horizonY + dy, w.toFloat(), horizonY + dy, strokePaint)
                c.drawLine(0f, horizonY - dy, w.toFloat(), horizonY - dy, strokePaint)
            }
            for (k in -6..6) {
                val bx = w * 0.5f + k * (w * 0.18f)
                c.drawLine(w * 0.5f, horizonY, bx, h.toFloat(), strokePaint)
                c.drawLine(w * 0.5f, horizonY, bx, 0f, strokePaint)
            }

            txtPaint.color = android.graphics.Color.WHITE
            txtPaint.textSize = fitSingleLineSize(txtPaint, activeWord, w * 0.88f, w * 0.145f, w * 0.06f)
            c.drawText(activeWord, w * 0.5f, horizonY + txtPaint.textSize * 0.35f, txtPaint)
        }

        val u = minOf(w, h) / 1080f
        drawWatermark(c, w, h, u, m.watermark, Color.argb(195, 225, 236, 255), bottomY = h - 32f * u)
    }

}
