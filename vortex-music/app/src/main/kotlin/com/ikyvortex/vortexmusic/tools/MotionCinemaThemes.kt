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

    fun draw(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams, cover: Bitmap? = null): Boolean {
        return when (m.codeTheme) {
            MotionParams.MOON_ORBIT_3D -> { drawMoonOrbit3D(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.Y2K_DUOTONE -> { drawY2kDuotone(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.KINETIC_MOGRAPH -> { drawKineticMograph(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.CRT_REPEAT -> { drawCrtRepeat(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.POSTER_TYPE -> { drawPosterType(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.CONCERT_CAPTION -> { drawConcertCaption(c, w, h, tMs, durMs, startMs, m); true }
            MotionParams.CYBER_ORBIT_HUD -> { drawCyberOrbitHud(c, w, h, tMs, durMs, startMs, m, cover); true }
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

        for (i in 0 until 76) {
            val sx = ((i * 97 + 13) % 1000) / 1000f * w
            val sy = ((i * 53 + 29) % 780) / 1000f * h
            val r = (1.0f + (i % 4) * 0.60f) * u
            val tw = 0.40f + 0.60f * sin(sec * (1.2f + (i % 5) * 0.55f) + i * 1.9f)
            p.reset()
            p.color = Color.argb((220 * tw).toInt().coerceIn(30, 235), 225, 236, 255)
            c.drawCircle(sx, sy, r, p)
        }

        val moonCx = w * 0.50f
        val moonCy = h * (if (isWide) 0.41f else 0.37f)
        val moonR = min(w, h) * (if (isWide) 0.19f else 0.175f)
        val orbitRx = w * (if (isWide) 0.38f else 0.42f)
        val orbitRy = moonR * (if (isWide) 0.46f else 0.52f)

        // Gambar Bulan 3D bercahaya + kawah halus terlebih dahulu (di belakang teks orbit depan)
        p.reset()
        p.shader = RadialGradient(
            moonCx, moonCy, moonR * 2.1f,
            intArrayOf(
                Color.argb((95 + 35 * pulse).toInt(), 186, 215, 255),
                Color.argb(36, 125, 165, 235),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.28f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(moonCx, moonCy, moonR * 2.1f, p)
        p.shader = null

        p.reset()
        p.shader = RadialGradient(
            moonCx - moonR * 0.28f, moonCy - moonR * 0.28f, moonR * 1.35f,
            intArrayOf(Color.rgb(248, 251, 255), Color.rgb(218, 229, 248), Color.rgb(165, 182, 214)),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(moonCx, moonCy, moonR, p)
        p.shader = null

        // Kawah bulan realistis
        p.reset()
        p.color = Color.argb(26, 110, 130, 168)
        c.drawCircle(moonCx - moonR * 0.22f, moonCy - moonR * 0.12f, moonR * 0.18f, p)
        c.drawCircle(moonCx + moonR * 0.26f, moonCy + moonR * 0.14f, moonR * 0.14f, p)
        c.drawCircle(moonCx - moonR * 0.05f, moonCy + moonR * 0.30f, moonR * 0.10f, p)

        // Siapkan baris lirik untuk orbit depan (maks 22 karakter agar lapang & tidak pernah berdempet)
        val rawLine = st.text.trim().ifBlank { m.title.ifBlank { "VORTEX MUSIC" } }
        val words = rawLine.split(Regex("\\s+")).filter { it.isNotBlank() }
        val frontLine: String
        val subLine: String
        if (rawLine.length <= 22 || words.size <= 2) {
            frontLine = rawLine.uppercase()
            subLine = st.lines.getOrNull(st.activeIdx + 1)?.second.orEmpty().trim()
        } else {
            val mid = (words.size + 1) / 2
            frontLine = words.take(mid).joinToString(" ").uppercase()
            subLine = words.drop(mid).joinToString(" ")
        }

        // Hitung lebar proporsional tiap karakter + spasi ekstra agar antar huruf dan antar kata rapi
        val enterEase = easeOutCubic((st.elapsedMs / 380f).coerceIn(0f, 1f))
        var baseFs = (if (isWide) 42f else 46f) * u
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textSize = baseFs

        fun measureAdvances(txt: String, fs: Float): FloatArray {
            tp.textSize = fs
            val adv = FloatArray(txt.length)
            for (i in txt.indices) {
                val ch = txt[i]
                adv[i] = if (ch == ' ') {
                    fs * 0.42f
                } else {
                    tp.measureText(ch.toString()) + fs * 0.14f
                }
            }
            return adv
        }

        var advances = measureAdvances(frontLine, baseFs)
        val totalRawW = advances.sum().coerceAtLeast(1f)
        val maxArcWidth = orbitRx * 1.88f
        if (totalRawW > maxArcWidth) {
            val ratio = (maxArcWidth / totalRawW).coerceIn(0.45f, 1f)
            baseFs *= ratio
            advances = measureAdvances(frontLine, baseFs)
        }
        val totalW = advances.sum().coerceAtLeast(1f)

        // Busur tetap strictly di belahan depan (-0.42*PI .. +0.42*PI) -> tidak pernah melipat balik!
        val halfAngle = (0.42f * PI.toFloat()) * min(1f, totalW / maxArcWidth).coerceAtLeast(0.45f)
        val swayRad = sin(sec * 0.85f) * 0.055f + (st.lineProg - 0.5f) * 0.14f

        var cursor = -totalW * 0.5f
        for (i in frontLine.indices) {
            val ch = frontLine[i]
            val adv = advances[i]
            val centerXNorm = (cursor + adv * 0.5f) / (totalW * 0.5f).coerceAtLeast(1f)
            cursor += adv
            if (ch == ' ') continue

            val theta = (centerXNorm * halfAngle + swayRad).coerceIn(-0.46f * PI.toFloat(), 0.46f * PI.toFloat())
            val z = cos(theta) // selalu positif di sisi depan
            val x = moonCx + sin(theta) * orbitRx
            val y = moonCy + moonR * 0.34f + cos(theta) * orbitRy * 0.62f + sin(theta) * (-12f * u) + (1f - enterEase) * 16f * u
            val scale = (0.76f + 0.28f * z) * (0.90f + 0.10f * enterEase)
            val alpha = ((0.55f + 0.45f * z) * enterEase * 255f).toInt().coerceIn(0, 255)

            tp.reset()
            tp.isAntiAlias = true
            tp.typeface = sansBold
            tp.textSize = baseFs * scale
            tp.textAlign = Paint.Align.CENTER

            // Ekstrusi 3D tipis ke belakang-bawah
            for (d in 4 downTo 1) {
                val shade = (52 + (4 - d) * 28).coerceIn(40, 180)
                tp.color = Color.argb((alpha * 0.78f).toInt(), shade, shade + 16, (shade + 48).coerceAtMost(235))
                c.drawText(ch.toString(), x + d * 1.0f * u * scale, y + d * 1.15f * u * scale, tp)
            }

            // Wajah huruf utama putih cerah dengan pendar biru lembut
            tp.color = Color.argb(alpha, 248, 251, 255)
            tp.setShadowLayer(12f * u, 0f, 0f, Color.argb((alpha * 0.65f).toInt(), 147, 197, 253))
            c.drawText(ch.toString(), x, y, tp)
            tp.clearShadowLayer()
        }

        // Lanjutan lirik / sub-baris rapi di bawah bulan
        if (subLine.isNotBlank()) {
            tp.reset()
            tp.isAntiAlias = true
            tp.typeface = sansMed
            tp.textAlign = Paint.Align.CENTER
            tp.color = Color.argb((205 * enterEase).toInt().coerceIn(0, 255), 210, 226, 252)
            tp.textSize = fitSingleLineSize(tp, subLine, w * 0.82f, 26f * u, 15f * u)
            c.drawText(subLine, moonCx, moonCy + moonR * 1.55f, tp)
        }

        // Info lagu halus di area bawah
        tp.reset()
        tp.isAntiAlias = true
        tp.typeface = sansBold
        tp.textAlign = Paint.Align.CENTER
        tp.color = Color.argb(190, 226, 232, 240)
        tp.textSize = 20f * u
        val titleDisp = TextUtils.ellipsize(m.title, tp, w * 0.78f, TextUtils.TruncateAt.END).toString()
        c.drawText(titleDisp, moonCx, h * 0.855f, tp)

        tp.typeface = sansMed
        tp.color = Color.argb(135, 148, 163, 184)
        tp.textSize = 15f * u
        val artistDisp = TextUtils.ellipsize(m.artist, tp, w * 0.72f, TextUtils.TruncateAt.END).toString()
        c.drawText(artistDisp, moonCx, h * 0.892f, tp)

        // Watermark
        tp.typeface = sansMed
        tp.textAlign = Paint.Align.LEFT
        tp.textSize = 14f * u
        tp.color = Color.argb(175, 226, 232, 240)
        val wmText = m.watermark.ifBlank { "Vortex Music" }
        val wmW = tp.measureText(wmText)
        val iconS = if (logo != null) 16f * u else 0f
        val gap = if (logo != null) 6f * u else 0f
        val sx = moonCx - (iconS + gap + wmW) * 0.5f
        val sy = h * 0.952f
        logo?.let {
            c.drawBitmap(it, null, RectF(sx, sy - iconS * 0.5f, sx + iconS, sy + iconS * 0.5f), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 200 })
        }
        c.drawText(wmText, sx + iconS + gap, sy + tp.textSize * 0.34f, tp)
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
        c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams, cover: Bitmap?
    ) {
        val pulse = beatPulse(tMs, m)
        val totalDur = durMs.coerceAtLeast(1000L).toFloat()
        val prog = (tMs / totalDur).coerceIn(0f, 1f)
        val u = min(w, h) / 720f
        val wf = w.toFloat()
        val hf = h.toFloat()
        val cx = wf * 0.5f
        val cy = hf * 0.5f

        val absMs = startMs + tMs.toLong()
        val sortedLyrics = m.lyrics.filter { it.second.isNotBlank() }
        val curIdx = sortedLyrics.indexOfLast { it.first <= absMs }.coerceAtLeast(0)
        val curText = sortedLyrics.getOrElse(curIdx) { 0L to m.title }.second.trim().ifBlank { m.title }
        val prevText = sortedLyrics.getOrNull((curIdx - 1).coerceAtLeast(0))?.second?.trim().orEmpty()
        val nextText = sortedLyrics.getOrNull((curIdx + 1).coerceAtMost((sortedLyrics.size - 1).coerceAtLeast(0)))?.second?.trim().orEmpty()
        val curStart = sortedLyrics.getOrNull(curIdx)?.first ?: startMs
        val nextStart = sortedLyrics.getOrNull(curIdx + 1)?.first ?: (startMs + durMs)
        val lineProg = ((absMs - curStart).toFloat() / (nextStart - curStart).coerceAtLeast(450L).toFloat()).coerceIn(0f, 1f)

        val words = curText.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordIdx = (lineProg * words.size).toInt().coerceIn(0, (words.size - 1).coerceAtLeast(0))
        val activeWord = words.getOrElse(wordIdx) { curText }.uppercase()
        val activePair = if (words.size >= 2) {
            val s = (wordIdx / 2) * 2
            words.subList(s, min(words.size, s + 2)).joinToString(" ").uppercase()
        } else activeWord

        val phase = when {
            prog < 0.22f -> 0
            prog < 0.44f -> 1
            prog < 0.58f -> 2
            prog < 0.72f -> 3
            prog < 0.78f -> 4
            prog < 0.85f -> 5
            else -> 6
        }

        val bgP = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val txtP = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = sansBold
        }

        fun drawStars(starCol: Int, count: Int) {
            bgP.shader = null
            for (i in 0 until count) {
                val sx = ((i * 197 + 53) % 1000) / 1000f * wf
                val sy = (((i * 353 + 119) % 1000) % 1000 / 1000f * hf + tMs * (0.004f + (i % 4) * 0.002f)) % hf
                val twinkle = 0.35f + 0.65f * abs(sin(tMs * 0.0022f + i * 1.7f))
                bgP.color = Color.argb((twinkle * 175f).toInt().coerceIn(20, 220), Color.red(starCol), Color.green(starCol), Color.blue(starCol))
                c.drawCircle(sx, sy, (1.1f + (i % 3) * 0.65f) * u, bgP)
            }
        }

        when (phase) {
            0, 6 -> {
                // === CRIMSON ORBIT HUD (Zona terpisah rapi: Teks Atas | Ring & Kartu Cover 3D | Teks Bawah) ===
                c.drawColor(Color.rgb(8, 2, 4))
                bgP.shader = RadialGradient(
                    cx, cy, max(wf, hf) * 0.62f,
                    intArrayOf(Color.argb(175, 190, 18, 38), Color.argb(70, 95, 8, 22), Color.rgb(8, 2, 4)),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, wf, hf, bgP)
                bgP.shader = null
                drawStars(Color.rgb(255, 185, 195), 42)

                val cardCenterY = cy * 0.98f
                val cardW = min(wf * 0.38f, hf * 0.24f).coerceAtLeast(148f * u)
                val cardH = cardW * 1.24f
                val cardHalfDiag = kotlin.math.hypot(cardW * 0.5f, cardH * 0.5f)
                val ringR = (cardHalfDiag + 36f * u).coerceAtMost(min(wf, hf) * 0.42f)

                // Ring radar konsentris di luar kartu 3D
                strokeP.pathEffect = null
                strokeP.strokeWidth = 1.3f * u
                strokeP.color = Color.argb(46, 255, 120, 135)
                c.drawCircle(cx, cardCenterY, ringR * 0.88f, strokeP)
                c.drawCircle(cx, cardCenterY, ringR * 1.09f, strokeP)
                c.save()
                c.rotate(-(tMs * 0.015f) % 360f, cx, cardCenterY)
                strokeP.color = Color.argb(85, 255, 85, 105)
                strokeP.pathEffect = DashPathEffect(floatArrayOf(18f * u, 14f * u), 0f)
                c.drawCircle(cx, cardCenterY, ringR * 1.02f, strokeP)
                c.restore()
                strokeP.pathEffect = null

                // Ring teks melingkar yang dijamin muat 1 putaran penuh (tidak pernah menumpuk diri sendiri)
                val textRingR = ringR * 0.95f
                val circumference = 2f * PI.toFloat() * textRingR
                txtP.clearShadowLayer()
                txtP.typeface = sansBold
                txtP.textAlign = Paint.Align.LEFT
                txtP.textSize = 15.5f * u
                txtP.letterSpacing = 0.16f
                txtP.color = Color.argb(215, 255, 232, 235)
                val unitPiece = ((curText.uppercase().take(24)) + "  •  " + (m.artist.uppercase().take(16)) + "  •  ")
                var orbitStr = unitPiece
                while (txtP.measureText(orbitStr + unitPiece) < circumference * 0.86f) {
                    orbitStr += unitPiece
                }
                if (txtP.measureText(orbitStr) > circumference * 0.90f) {
                    orbitStr = TextUtils.ellipsize(orbitStr, txtP, circumference * 0.88f, TextUtils.TruncateAt.END).toString()
                }
                val orbitPath = Path().apply {
                    addCircle(cx, cardCenterY, textRingR, Path.Direction.CW)
                }
                c.save()
                c.rotate((tMs * 0.022f) % 360f, cx, cardCenterY)
                c.drawTextOnPath(orbitStr, orbitPath, 0f, 0f, txtP)
                c.restore()
                txtP.letterSpacing = 0f

                // Teks Atas BESAR strictly di atas ring luar (tidak menyentuh ring atau kartu)
                val topWord = words.take(2).joinToString(" ").uppercase().ifBlank { m.title.uppercase() }
                val topY = (cardCenterY - ringR * 1.24f).coerceAtLeast(86f * u)
                val topScale = 1f + pulse * 0.045f
                c.save()
                c.scale(topScale, topScale, cx, topY)
                txtP.textAlign = Paint.Align.CENTER
                txtP.typeface = sansBold
                txtP.color = Color.WHITE
                txtP.setShadowLayer(20f * u, 0f, 0f, Color.rgb(239, 35, 60))
                txtP.textSize = fitSingleLineSize(txtP, topWord, wf * 0.86f, 72f * u, 32f * u)
                c.drawText(topWord, cx, topY, txtP)
                c.restore()

                // Kartu Pemutar Kaca 3D Melayang di Tengah (Cover Album + Judul + Bar Putar)
                val tiltDeg = sin(tMs * 0.0015f) * 3.4f
                val floatY = sin(tMs * 0.0021f) * 5f * u
                c.save()
                c.translate(0f, floatY)
                c.rotate(tiltDeg, cx, cardCenterY)

                val cardRect = RectF(cx - cardW * 0.5f, cardCenterY - cardH * 0.5f, cx + cardW * 0.5f, cardCenterY + cardH * 0.5f)
                val cardRad = 16f * u
                bgP.shader = LinearGradient(
                    cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                    Color.argb(235, 32, 22, 28), Color.argb(242, 14, 12, 18),
                    Shader.TileMode.CLAMP
                )
                bgP.setShadowLayer(22f * u, 0f, 10f * u, Color.argb(180, 0, 0, 0))
                c.drawRoundRect(cardRect, cardRad, cardRad, bgP)
                bgP.clearShadowLayer()
                bgP.shader = null

                strokeP.color = Color.argb(120, 255, 255, 255)
                strokeP.strokeWidth = 1.4f * u
                c.drawRoundRect(cardRect, cardRad, cardRad, strokeP)

                val pad = cardW * 0.075f
                val artSize = cardW - pad * 2f
                val artRect = RectF(cardRect.left + pad, cardRect.top + pad, cardRect.right - pad, cardRect.top + pad + artSize * 0.78f)
                val artClip = Path().apply { addRoundRect(artRect, 11f * u, 11f * u, Path.Direction.CW) }
                c.save()
                c.clipPath(artClip)
                if (cover != null && !cover.isRecycled) {
                    val bmpRatio = cover.width.toFloat() / cover.height.coerceAtLeast(1).toFloat()
                    val dstRatio = artRect.width() / artRect.height().coerceAtLeast(1f)
                    val srcRect = if (bmpRatio > dstRatio) {
                        val nw = (cover.height * dstRatio).toInt()
                        val ox = (cover.width - nw) / 2
                        android.graphics.Rect(ox, 0, ox + nw, cover.height)
                    } else {
                        val nh = (cover.width / dstRatio).toInt()
                        val oy = (cover.height - nh) / 2
                        android.graphics.Rect(0, oy, cover.width, oy + nh)
                    }
                    c.drawBitmap(cover, srcRect, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
                } else {
                    bgP.shader = LinearGradient(
                        artRect.left, artRect.top, artRect.right, artRect.bottom,
                        Color.rgb(225, 29, 72), Color.rgb(30, 41, 59),
                        Shader.TileMode.CLAMP
                    )
                    c.drawRect(artRect, bgP)
                    bgP.shader = null
                }
                c.restore()

                val metaY = artRect.bottom + cardH * 0.082f
                txtP.clearShadowLayer()
                txtP.textAlign = Paint.Align.LEFT
                txtP.color = Color.WHITE
                txtP.textSize = 12.5f * u
                val shortTitle = TextUtils.ellipsize(m.title, txtP, artRect.width() * 0.92f, TextUtils.TruncateAt.END).toString()
                c.drawText(shortTitle, artRect.left, metaY, txtP)

                txtP.typeface = sansMed
                txtP.color = Color.argb(175, 226, 232, 240)
                txtP.textSize = 9.8f * u
                val shortArtist = TextUtils.ellipsize(m.artist, txtP, artRect.width() * 0.92f, TextUtils.TruncateAt.END).toString()
                c.drawText(shortArtist, artRect.left, metaY + 13f * u, txtP)

                val barY = metaY + 23f * u
                bgP.color = Color.argb(65, 255, 255, 255)
                c.drawRoundRect(RectF(artRect.left, barY, artRect.right, barY + 2.8f * u), 2f * u, 2f * u, bgP)
                bgP.color = Color.WHITE
                c.drawRoundRect(RectF(artRect.left, barY, artRect.left + artRect.width() * (0.25f + 0.65f * prog), barY + 2.8f * u), 2f * u, 2f * u, bgP)

                val ctrlY = barY + 16f * u
                bgP.color = Color.WHITE
                c.drawRect(cx - 4f * u, ctrlY - 5f * u, cx - 1.2f * u, ctrlY + 5f * u, bgP)
                c.drawRect(cx + 1.2f * u, ctrlY - 5f * u, cx + 4f * u, ctrlY + 5f * u, bgP)
                c.restore()

                // Teks Bawah BESAR strictly di bawah ring luar (tidak menyentuh ring/kartu)
                val botTextY = (cardCenterY + ringR * 1.38f).coerceAtMost(hf * 0.88f)
                val frontScale = 1f + pulse * 0.08f
                c.save()
                c.scale(frontScale, frontScale, cx, botTextY)
                txtP.textAlign = Paint.Align.CENTER
                txtP.typeface = sansBold
                txtP.color = Color.WHITE
                txtP.setShadowLayer(22f * u, 0f, 0f, Color.rgb(225, 29, 72))
                txtP.textSize = fitSingleLineSize(txtP, activeWord, wf * 0.84f, 82f * u, 36f * u)
                c.drawText(activeWord, cx, botTextY, txtP)
                c.restore()
                txtP.clearShadowLayer()
            }

            1, 3 -> {
                c.drawColor(Color.rgb(3, 8, 20))
                bgP.shader = RadialGradient(
                    cx, cy, max(wf, hf) * 0.65f,
                    intArrayOf(Color.argb(120, 14, 78, 175), Color.rgb(3, 8, 20)),
                    null, Shader.TileMode.CLAMP
                )
                c.drawRect(0f, 0f, wf, hf, bgP)
                bgP.shader = null
                drawStars(Color.rgb(186, 230, 253), 48)

                strokeP.color = Color.argb(26, 56, 189, 248)
                strokeP.strokeWidth = 1.2f * u
                c.drawCircle(cx, cy, min(wf, hf) * 0.34f, strokeP)
                c.drawCircle(cx, cy, min(wf, hf) * 0.50f, strokeP)

                val tickerBase = listOf(prevText, curText, nextText).filter { it.isNotBlank() }.joinToString("  •  ").ifBlank { m.title }
                val tickerStr = ("$tickerBase  •  ").repeat(4)
                txtP.clearShadowLayer()
                txtP.typeface = sansMed
                txtP.textAlign = Paint.Align.LEFT
                txtP.textSize = 20f * u
                txtP.color = Color.argb(58, 125, 211, 252)
                val tickerW = txtP.measureText("$tickerBase  •  ").coerceAtLeast(220f * u)
                val shift1 = -((tMs * 0.055f) % tickerW)
                val shift2 = -tickerW + ((tMs * 0.048f) % tickerW)
                c.drawText(tickerStr, shift1, hf * 0.30f, txtP)
                c.drawText(tickerStr, shift2, hf * 0.72f, txtP)

                val chunks = if (words.size <= 2) {
                    listOf(curText)
                } else if (words.size <= 4) {
                    listOf(words.take(2).joinToString(" "), words.drop(2).joinToString(" "))
                } else {
                    val c1 = words.take(2).joinToString(" ")
                    val c2 = words.drop(2).take(2).joinToString(" ")
                    val c3 = words.drop(4).joinToString(" ")
                    listOf(c1, c2, c3).filter { it.isNotBlank() }
                }

                txtP.typeface = sansBold
                txtP.textAlign = Paint.Align.CENTER
                val lineSpacing = 74f * u
                val startY = cy - ((chunks.size - 1) * lineSpacing) * 0.5f + 16f * u
                chunks.forEachIndexed { idx, chunk ->
                    val xShift = when (idx % 3) {
                        0 -> -wf * 0.05f
                        1 -> wf * 0.05f
                        else -> 0f
                    }
                    val bobY = sin(tMs * 0.003f + idx * 1.3f) * 5f * u
                    val isCyan = (idx + wordIdx) % 2 == 1
                    txtP.textSize = fitSingleLineSize(txtP, chunk, wf * 0.78f, 62f * u, 30f * u)
                    txtP.color = if (isCyan) Color.rgb(56, 189, 248) else Color.WHITE
                    txtP.setShadowLayer(
                        20f * u, 0f, 0f,
                        if (isCyan) Color.argb(210, 56, 189, 248) else Color.argb(135, 186, 230, 253)
                    )
                    c.drawText(chunk, cx + xShift, startY + idx * lineSpacing + bobY, txtP)
                }
                txtP.clearShadowLayer()

                val pBarW = wf * 0.28f
                val pBarY = hf * 0.87f
                bgP.color = Color.argb(60, 255, 255, 255)
                c.drawRoundRect(RectF(cx - pBarW * 0.5f, pBarY, cx + pBarW * 0.5f, pBarY + 2.5f * u), 2f * u, 2f * u, bgP)
                bgP.color = Color.rgb(56, 189, 248)
                c.drawRoundRect(RectF(cx - pBarW * 0.5f, pBarY, cx - pBarW * 0.5f + pBarW * prog, pBarY + 2.5f * u), 2f * u, 2f * u, bgP)
            }

            2, 4 -> {
                val isRed = (phase == 4)
                c.drawColor(if (isRed) Color.rgb(16, 3, 7) else Color.rgb(4, 7, 15))
                if (isRed) {
                    bgP.shader = RadialGradient(
                        cx, hf * 0.45f, wf * 0.75f,
                        intArrayOf(Color.argb(145, 220, 38, 38), Color.rgb(16, 3, 7)),
                        null, Shader.TileMode.CLAMP
                    )
                    c.drawRect(0f, 0f, wf, hf, bgP)
                    bgP.shader = null
                }
                drawStars(if (isRed) Color.rgb(255, 190, 200) else Color.WHITE, 46)

                val horizonY = hf * 0.56f
                val gridScroll = (tMs * 0.0019f) % 1f
                strokeP.strokeWidth = 1.4f * u
                val baseR = if (isRed) 255 else 148
                val baseG = if (isRed) 65 else 197
                val baseB = if (isRed) 90 else 255

                for (i in 0..11) {
                    val f = ((i + gridScroll) / 11f).coerceIn(0f, 1f)
                    val dy = (f * f) * (hf - horizonY)
                    strokeP.color = Color.argb((30 + f * 155f).toInt().coerceIn(25, 190), baseR, baseG, baseB)
                    c.drawLine(0f, horizonY + dy, wf, horizonY + dy, strokeP)
                }
                strokeP.color = Color.argb(110, baseR, baseG, baseB)
                for (k in -8..8) {
                    val botX = cx + k * (wf * 0.15f)
                    c.drawLine(cx, horizonY, botX, hf, strokeP)
                }

                val gridLabel = activePair
                txtP.typeface = sansBold
                txtP.textAlign = Paint.Align.CENTER
                val baseSize = fitSingleLineSize(txtP, gridLabel, wf * 0.86f, 88f * u, 36f * u)
                val textY = horizonY - 16f * u
                val echoLift = (1f - lineProg) * 18f * u + pulse * 8f * u

                txtP.clearShadowLayer()
                txtP.textSize = baseSize
                txtP.color = Color.argb(44, 255, 255, 255)
                c.drawText(gridLabel, cx, textY - echoLift - 12f * u, txtP)
                txtP.color = Color.argb(26, 255, 255, 255)
                c.drawText(gridLabel, cx, textY + echoLift + 10f * u, txtP)

                txtP.color = Color.WHITE
                txtP.setShadowLayer(24f * u, 0f, 0f, if (isRed) Color.rgb(244, 63, 94) else Color.argb(215, 224, 242, 254))
                c.drawText(gridLabel, cx, textY, txtP)
                txtP.clearShadowLayer()
            }

            else -> {
                c.drawColor(Color.BLACK)
                val subProg = ((prog - 0.78f) / 0.07f).coerceIn(0f, 1f)
                if (subProg < 0.22f) {
                    val flashA = ((1f - subProg / 0.22f) * 190f).toInt().coerceIn(0, 190)
                    bgP.shader = RadialGradient(
                        cx, cy, min(wf, hf) * 0.35f,
                        intArrayOf(Color.argb(flashA, 255, 45, 70), Color.TRANSPARENT),
                        null, Shader.TileMode.CLAMP
                    )
                    c.drawCircle(cx, cy, min(wf, hf) * 0.35f, bgP)
                    bgP.shader = null
                }

                val minText = activePair.lowercase()
                val popScale = 0.92f + pulse * 0.08f
                c.save()
                c.scale(popScale, popScale, cx, cy)
                txtP.typeface = sansBold
                txtP.textAlign = Paint.Align.CENTER
                txtP.color = Color.WHITE
                txtP.setShadowLayer(22f * u, 0f, 0f, Color.argb(180, 255, 255, 255))
                txtP.textSize = fitSingleLineSize(txtP, minText, wf * 0.84f, 82f * u, 36f * u)
                c.drawText(minText, cx, cy + txtP.textSize * 0.32f, txtP)
                c.restore()
                txtP.clearShadowLayer()
            }
        }

        val wmText = m.watermark.ifBlank { "Vortex Music" }
        txtP.clearShadowLayer()
        txtP.typeface = sansMed
        txtP.textAlign = Paint.Align.LEFT
        txtP.textSize = 14f * u
        txtP.color = Color.argb(185, 241, 245, 249)
        val wmW = txtP.measureText(wmText)
        val iconS = if (logo != null) 16f * u else 0f
        val gap = if (logo != null) 6f * u else 0f
        val totalW = iconS + gap + wmW
        val sx = cx - totalW * 0.5f
        val sy = hf * 0.955f
        logo?.let {
            c.drawBitmap(it, null, RectF(sx, sy - iconS * 0.5f, sx + iconS, sy + iconS * 0.5f), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 210 })
        }
        c.drawText(wmText, sx + iconS + gap, sy + txtP.textSize * 0.34f, txtP)
    }

}
