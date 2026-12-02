/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 *
 * Poster lagu bergerak (mp4): gambar frame dengan android.graphics.Canvas sebagai fungsi waktu (tMs),
 * dienkode H.264 lewat MediaCodec (input Surface) + MediaMuxer, audio dipotong dari lagu (AAC passthrough
 * atau transcode ke AAC). Tanpa FFmpeg, tanpa server.
 */
package com.ikyvortex.vortexmusic.tools

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.ikyvortex.vortexmusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class MotionStyle(val label: String) { GLASS("Kaca"), PASTEL("Pastel Notebook"), CODE("Kode JS") }

class MotionParams(
    var title: String = "Judul Lagu",
    var artist: String = "Artis",
    var style: MotionStyle = MotionStyle.GLASS,
    var cardWidth: Float = 0.62f,   // lebar kartu / lebar poster
    var corner: Float = 0.09f,      // radius sudut / lebar kartu
    var glow: Float = 0.55f,        // cahaya kartu 0..1
    var blur: Float = 0.7f,         // blur latar 0..1
    var dim: Float = 0.35f,         // gelap latar 0..1
    var bpm: Float = 120f,
    var watermark: String = "Vortex Music",
    var codeTheme: Int = 0, // 0 = Cyber Neon, 1 = Warm Ember
    var lyrics: List<Pair<Long, String>> = emptyList(),
    /** Envelope bass per frame (30 fps, 0..1) hasil analisis audio; null = pakai denyut BPM. */
    var bass: FloatArray? = null,
)

class MotionAssets(val cover: Bitmap?, val background: Bitmap?)

/** Pengisi awal dari pemutar (opsional): panggil sebelum navigate("motion_poster"). */
object MotionPosterSession {
    class Prefill(val title: String, val artist: String, val cover: Bitmap?, val audioUri: Uri?)
    var prefill: Prefill? = null
}

class MotionPainter(private val ctx: Context) {
    private val res = ctx.resources
    private fun font(id: Int, fallback: Typeface): Typeface = runCatching { ResourcesCompat.getFont(ctx, id) }.getOrNull() ?: fallback
    private val sansBold = font(R.font.plus_jakarta_sans_bold, Typeface.DEFAULT_BOLD)
    private val sansMed = font(R.font.plus_jakarta_sans_medium, Typeface.DEFAULT)
    private val hand = font(R.font.gloria_hallelujah, Typeface.DEFAULT_BOLD)
    private val mono = font(R.font.jetbrains_mono_bold, Typeface.MONOSPACE)
    private val logo: Bitmap? = runCatching { BitmapFactory.decodeResource(res, R.drawable.vortex_icon) }.getOrNull()

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)

    // cache latar
    private var bgKey = ""
    private var bg: Bitmap? = null
    private var accent = Color.rgb(140, 170, 255)

    /** Siapkan latar blur & warna aksen. Panggil ulang bila ukuran/aset/blur berubah (aman dipanggil tiap frame). */
    fun prepare(w: Int, h: Int, a: MotionAssets, blur: Float) {
        val key = "$w x $h ${System.identityHashCode(a)} ${(blur * 20).toInt()}"
        if (key == bgKey) return
        bgKey = key
        val src = a.background ?: a.cover
        accent = a.cover?.let { runCatching { Bitmap.createScaledBitmap(it, 1, 1, true).getPixel(0, 0) }.getOrNull() } ?: accent
        bg = src?.let { blurCrop(it, w, h, blur) }
    }

    private fun blurCrop(src: Bitmap, w: Int, h: Int, blur: Float): Bitmap {
        val sr = w.toFloat() / h
        val ir = src.width.toFloat() / src.height
        val crop = if (ir > sr) { val cw = (src.height * sr).toInt(); Rect((src.width - cw) / 2, 0, (src.width + cw) / 2, src.height) }
        else { val ch = (src.width / sr).toInt(); Rect(0, (src.height - ch) / 2, src.width, (src.height + ch) / 2) }
        val f = 0.5f - 0.47f * blur.coerceIn(0f, 1f)       // 0.5 .. 0.03
        val sw = max(8, (w * f).toInt()); val sh = max(8, (h * f).toInt())
        val small = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
        Canvas(small).drawBitmap(src, crop, Rect(0, 0, sw, sh), Paint(Paint.FILTER_BITMAP_FLAG))
        return Bitmap.createScaledBitmap(small, w, h, true)
    }

    private fun fmt(ms: Long): String { val s = (ms / 1000).toInt(); return "%d:%02d".format(s / 60, s % 60) }

    fun draw(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, totalMs: Long, a: MotionAssets, m: MotionParams) {
        if (m.style == MotionStyle.CODE) {
            drawCodeCanvas(c, w, h, tMs, durMs, startMs, m)
            return
        }
        prepare(w, h, a, m.blur)
        val u = w / 720f
        val soft = m.style == MotionStyle.PASTEL
        val prog = (tMs / durMs).coerceIn(0f, 1f)
        val beatPhase = ((tMs / 60000f) * m.bpm) % 1f
        val bz = m.bass
        val hasBass = bz != null && bz.isNotEmpty()
        // Dentuman: ikut bass lagu (kick) bila ada hasil analisis; kalau tidak, denyut BPM halus.
        val pulse = if (hasBass) bz!![(tMs * 30f / 1000f).toInt().coerceIn(0, bz.size - 1)]
        else 0.5f + 0.5f * cos(2f * PI.toFloat() * beatPhase)

        // ---------- latar ----------
        if (soft) paper(c, w, h, u) else {
            c.drawColor(Color.rgb(14, 14, 18))
            bg?.let {
                c.save(); val z = 1f + 0.07f * prog + (if (hasBass) 0.025f * pulse else 0f); c.scale(z, z, w / 2f, h / 2f); c.drawBitmap(it, 0f, 0f, null); c.restore()
            }
            p.reset(); p.color = Color.argb((m.dim * 255).toInt(), 0, 0, 0); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.reset(); p.shader = RadialGradient(w / 2f, h / 2f, h * 0.75f, Color.TRANSPARENT, Color.argb(150, 0, 0, 0), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.shader = null
        }

        // ---------- kartu ----------
        val cardW = w * m.cardWidth
        val cardH = cardW * 1.52f
        val cx = w / 2f
        val cy = h * 0.47f + sin(2 * PI * tMs / 3200.0).toFloat() * h * 0.009f
        val rot = sin(2 * PI * tMs / 4200.0).toFloat() * 2.4f
        val sc = 1f + (if (hasBass) 0.055f else 0.012f) * pulse
        val cr = cardW * m.corner

        c.save()
        c.translate(cx, cy); c.rotate(rot); c.scale(sc, sc)
        val card = RectF(-cardW / 2, -cardH / 2, cardW / 2, cardH / 2)

        if (soft) {
            p.reset(); p.color = INK; c.drawRoundRect(RectF(card.left + 10 * u, card.top + 10 * u, card.right + 10 * u, card.bottom + 10 * u), cr, cr, p)
            p.reset(); p.color = Color.rgb(226, 213, 245); c.drawRoundRect(card, cr, cr, p)
            p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 5 * u; p.color = INK; c.drawRoundRect(card, cr, cr, p)
            // selotip washi
            c.save(); c.rotate(-4f); p.reset(); p.color = Color.argb(215, 169, 204, 227)
            c.drawRect(-cardW * 0.14f, card.top - 14 * u, cardW * 0.14f, card.top + 16 * u, p); c.restore()
        } else {
            // cahaya kartu (halo berlapis tanpa blur filter)
            val g = m.glow.coerceIn(0f, 1f)
            for (i in 6 downTo 1) {
                p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = i * 9 * u
                p.color = Color.argb(((8 + 14 * pulse) * g * (7 - i) / 3f).toInt().coerceIn(0, 90), Color.red(accent), Color.green(accent), Color.blue(accent))
                c.drawRoundRect(card, cr, cr, p)
            }
            p.reset(); p.shader = LinearGradient(0f, card.top, 0f, card.bottom, Color.argb(70, 255, 255, 255), Color.argb(26, 255, 255, 255), Shader.TileMode.CLAMP)
            c.drawRoundRect(card, cr, cr, p)
            p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f * u; p.color = Color.argb(120, 255, 255, 255); c.drawRoundRect(card, cr, cr, p)
            p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * u; p.color = Color.argb(60, 255, 255, 255)
            c.drawRoundRect(RectF(card.left + 6 * u, card.top + 6 * u, card.right - 6 * u, card.bottom - 6 * u), cr * 0.85f, cr * 0.85f, p)
        }

        val pad = cardW * 0.08f
        val coverS = cardW - pad * 2
        val cover = RectF(card.left + pad, card.top + pad, card.left + pad + coverS, card.top + pad + coverS)
        val cc = cr * 0.6f
        val cp = Path().apply { addRoundRect(cover, cc, cc, Path.Direction.CW) }
        c.save(); c.clipPath(cp)
        if (a.cover != null) {
            val b = a.cover; val s = min(b.width, b.height)
            val src = Rect((b.width - s) / 2, (b.height - s) / 2, (b.width + s) / 2, (b.height + s) / 2)
            c.drawBitmap(b, src, cover, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            p.reset(); p.shader = LinearGradient(cover.left, cover.top, cover.right, cover.bottom, Color.rgb(60, 70, 120), Color.rgb(150, 90, 170), Shader.TileMode.CLAMP)
            c.drawRect(cover, p); p.shader = null
            tp.reset(); tp.isAntiAlias = true; tp.color = Color.WHITE; tp.typeface = sansBold; tp.textSize = coverS * 0.4f; tp.textAlign = Paint.Align.CENTER
            c.drawText("♪", cover.centerX(), cover.centerY() + coverS * 0.14f, tp)
        }
        c.restore()
        if (soft) { p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 4 * u; p.color = INK; c.drawPath(cp, p) }

        val fg = if (soft) INK else Color.WHITE
        val sub = if (soft) Color.argb(190, 22, 32, 79) else Color.argb(185, 255, 255, 255)
        val maxTextW = cardW - pad * 2 - cardW * 0.12f
        var y = cover.bottom + cardW * 0.12f
        tp.reset(); tp.isAntiAlias = true; tp.color = fg; tp.typeface = if (soft) hand else sansBold; tp.textSize = cardW * 0.078f; tp.textAlign = Paint.Align.LEFT
        c.drawText(TextUtils.ellipsize(m.title, tp, maxTextW, TextUtils.TruncateAt.END).toString(), card.left + pad, y, tp)
        y += cardW * 0.075f
        tp.color = sub; tp.typeface = sansMed; tp.textSize = cardW * 0.052f
        c.drawText(TextUtils.ellipsize(m.artist, tp, maxTextW, TextUtils.TruncateAt.END).toString(), card.left + pad, y, tp)
        heart(c, card.right - pad - cardW * 0.035f, y - cardW * 0.045f, cardW * 0.04f, fg, pulse)

        // progres
        y += cardW * 0.07f
        val tr = RectF(card.left + pad, y, card.right - pad, y + 5 * u)
        p.reset(); p.color = Color.argb(if (soft) 70 else 85, Color.red(fg), Color.green(fg), Color.blue(fg)); c.drawRoundRect(tr, 3 * u, 3 * u, p)
        val songProg = ((startMs + tMs) / totalMs.coerceAtLeast(1)).coerceIn(0f, 1f)
        p.color = fg; c.drawRoundRect(RectF(tr.left, tr.top, tr.left + tr.width() * songProg, tr.bottom), 3 * u, 3 * u, p)
        c.drawCircle(tr.left + tr.width() * songProg, tr.centerY(), 7 * u, p)
        tp.reset(); tp.isAntiAlias = true; tp.color = sub; tp.typeface = mono; tp.textSize = cardW * 0.04f
        tp.textAlign = Paint.Align.LEFT; c.drawText(fmt(startMs + tMs.toLong()), tr.left, tr.bottom + cardW * 0.052f, tp)
        tp.textAlign = Paint.Align.RIGHT; c.drawText("-" + fmt((totalMs - startMs - tMs.toLong()).coerceAtLeast(0)), tr.right, tr.bottom + cardW * 0.052f, tp)

        // kontrol
        val cy2 = tr.bottom + cardW * 0.115f
        p.reset(); p.color = fg
        tri(c, cx0 = card.centerX() - cardW * 0.22f, cy = cy2, s = cardW * 0.05f, dir = -1, paint = p)
        c.drawRoundRect(RectF(card.centerX() - cardW * 0.035f, cy2 - cardW * 0.05f, card.centerX() - cardW * 0.008f, cy2 + cardW * 0.05f), 4 * u, 4 * u, p)
        c.drawRoundRect(RectF(card.centerX() + cardW * 0.008f, cy2 - cardW * 0.05f, card.centerX() + cardW * 0.035f, cy2 + cardW * 0.05f), 4 * u, 4 * u, p)
        tri(c, cx0 = card.centerX() + cardW * 0.22f, cy = cy2, s = cardW * 0.05f, dir = 1, paint = p)

        // visualizer
        val n = 22
        val vw = cardW - pad * 2
        val bw = vw / (n * 1.6f)
        val baseY = card.bottom - pad * 0.6f
        val maxH = cardW * 0.052f
        for (i in 0 until n) {
            val noise = 0.6f + 0.4f * sin(i * 1.7f)
            val hh = (0.18f + 0.5f * pulse * noise + 0.32f * abs(sin(tMs * 0.004f * (1f + i * 0.037f) + i))).coerceIn(0.1f, 1f) * maxH
            val x = card.left + pad + i * (vw / n) + bw * 0.3f
            p.reset(); p.color = if (soft) Color.argb(235, 47, 91, 214) else Color.argb(215, 255, 255, 255)
            c.drawRoundRect(RectF(x, baseY - hh, x + bw, baseY), bw / 2, bw / 2, p)
        }
        c.restore()

        // ---------- kilau ----------
        val rnd = java.util.Random(7)
        for (i in 0 until 0) { // kilau dimatikan: bikin kedip tidak beraturan
            val sx = rnd.nextFloat() * w; val sy = rnd.nextFloat() * h; val ph = rnd.nextFloat() * 6.28f; val sz = (6 + rnd.nextFloat() * 12) * u
            val al = (0.5f + 0.5f * sin(tMs * 0.003f + ph)).coerceIn(0f, 1f)
            p.reset(); p.color = if (soft) Color.argb((al * 230).toInt(), 232, 104, 74) else Color.argb((al * 230).toInt(), 255, 255, 255)
            sparkle(c, sx, sy, sz * (0.6f + 0.6f * al), p)
        }

        // ---------- lirik real-time ----------
        if (m.lyrics.isNotEmpty()) {
            val curMs = startMs + tMs.toLong()
            val line = m.lyrics.lastOrNull { it.first <= curMs }?.second?.trim().orEmpty()
            if (line.isNotEmpty()) {
                tp.reset(); tp.isAntiAlias = true; tp.typeface = sansBold
                tp.textSize = w * 0.044f; tp.textAlign = Paint.Align.CENTER
                tp.color = if (soft) INK else Color.WHITE
                tp.setShadowLayer(8f * u, 0f, 2f * u, Color.argb(160, 0, 0, 0))
                val lyricY = h * 0.865f
                val maxW = w * 0.86f
                c.drawText(TextUtils.ellipsize(line, tp, maxW, TextUtils.TruncateAt.END).toString(), w / 2f, lyricY, tp)
                tp.clearShadowLayer()
            }
        }

        // ---------- watermark ----------
        watermark(c, w, h, u, soft, m.watermark)
    }


    /**
     * Canvas gaya VS Code 3D Cinema (TypeScript Glow):
     * - Kamera 3D miring halus + auto-follow kursor ketik
     * - Tab file TS, active-line highlight box, squiggle underline, & neon bloom
     * - 2 Tema: 0 = Cyber Neon (biru/pink/cyan), 1 = Warm Ember (hitam/oranye/emas)
     */
    private fun drawCodeCanvas(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val isWide = w > h
        val u = min(w, h) / 720f
        val curSongMs = startMs + tMs.toLong()
        val warm = m.codeTheme == 1

        // Palet warna sesuai tema
        val bgTop = if (warm) Color.rgb(10, 9, 11) else Color.rgb(10, 13, 24)
        val bgBot = if (warm) Color.rgb(5, 5, 7) else Color.rgb(5, 7, 14)
        val cKey = if (warm) Color.rgb(255, 115, 55) else Color.rgb(192, 132, 252)     // export/const/async
        val cMain = if (warm) Color.rgb(255, 210, 95) else Color.rgb(255, 77, 141)     // method/kata utama
        val cAccent = if (warm) Color.rgb(248, 250, 252) else Color.rgb(56, 189, 248)  // argumen/cyan
        val cStr = if (warm) Color.rgb(255, 165, 80) else Color.rgb(250, 204, 21)      // string
        val cSym = Color.rgb(148, 163, 184)
        val cCursor = if (warm) Color.rgb(255, 215, 110) else Color.rgb(125, 211, 252)
        val cBoxStroke = if (warm) Color.argb(120, 255, 175, 85) else Color.argb(135, 56, 189, 248)
        val cBoxFill = if (warm) Color.argb(32, 255, 140, 50) else Color.argb(36, 56, 189, 248)

        // 1. Latar gradien gelap + ambient glow
        p.reset()
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), bgTop, bgBot, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        val camelTitle = m.title.split(Regex("[^a-zA-Z0-9]+"))
            .filter { it.isNotBlank() }
            .mapIndexed { i, w0 -> if (i == 0) w0.lowercase() else w0.replaceFirstChar { it.uppercase() } }
            .joinToString("")
            .ifBlank { "vortexTrack" }
            .take(24)

        // 2. Cari baris lirik aktif
        val rawLyrics = m.lyrics.filter { it.second.isNotBlank() }
        val activeIdx = if (rawLyrics.isNotEmpty()) {
            var idx = -1
            for (i in rawLyrics.indices) {
                if (rawLyrics[i].first <= curSongMs) idx = i else break
            }
            idx
        } else -1

        fun tokenizeTS(line: String, idx: Int): List<Pair<String, Int>> {
            val words = line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return emptyList()
            val out = ArrayList<Pair<String, Int>>()
            if (idx % 3 == 0) {
                out.add("const " to cKey)
            }
            words.forEachIndexed { wi, rawW ->
                val clean = rawW.replace("\"", "").replace("'", "")
                if (wi > 0) out.add("." to cSym)
                val col = when {
                    wi == 0 -> cMain
                    wi % 2 == 1 -> cAccent
                    else -> cMain
                }
                out.add(clean.lowercase() to col)
            }
            out.add("();" to cSym)
            return out
        }

        // Daftar baris yang ditampilkan (header fungsi TS + hingga 5 baris terakhir)
        class CodeRow(val tokens: List<Pair<String, Int>>, val prog: Float, val squiggle: Boolean)
        val rows = ArrayList<CodeRow>()
        rows.add(CodeRow(listOf(
            "export " to cKey, "async " to cKey, "function " to cKey,
            camelTitle to cAccent, "(" to cSym, "hati: " to cMain, "Vortex" to cStr, ") {" to cSym
        ), 1f, false))

        var scrollEase = 1f
        if (activeIdx >= 0) {
            val from = max(0, activeIdx - 3)
            for (i in from..activeIdx) {
                val (lineMs, text) = rawLyrics[i]
                val nextMs = rawLyrics.getOrNull(i + 1)?.first ?: (lineMs + 3200L)
                val lineDur = (nextMs - lineMs).coerceIn(650L, 4200L)
                val elapsed = (curSongMs - lineMs).coerceAtLeast(0L)
                val prog = if (i < activeIdx) 1f else (elapsed.toFloat() / (lineDur * 0.78f)).coerceIn(0.05f, 1f)
                if (i == activeIdx) {
                    val s = (elapsed.toFloat() / 260f).coerceIn(0f, 1f)
                    scrollEase = 1f - (1f - s) * (1f - s) * (1f - s)
                }
                rows.add(CodeRow(tokenizeTS(text, i), prog, i % 2 == 1))
            }
        }

        // 3. Hitung posisi kursor aktif untuk kamera auto-follow 3D
        val codeFontSize = (if (isWide) 36f else 30f) * u
        val rowHeight = codeFontSize * 1.95f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = mono; tp.textSize = codeFontSize

        val activeRow = rows.last()
        val activeFullLen = activeRow.tokens.sumOf { it.first.length }
        var activeChars = max(1, (activeFullLen * activeRow.prog).toInt())
        var activeCursorW = 0f
        for ((tok, _) in activeRow.tokens) {
            if (activeChars <= 0) break
            val sub = if (tok.length <= activeChars) tok else tok.substring(0, activeChars)
            activeChars -= sub.length
            activeCursorW += tp.measureText(sub)
        }

        // Kamera bergeser halus mengikuti ujung kursor agar selalu nyaman di tengah layar
        val targetCamX = max(0f, activeCursorW - w * 0.56f)
        val baseLeftX = w * 0.12f - targetCamX
        val activeCenterY = h * 0.54f
        val scrollOffset = (1f - scrollEase) * rowHeight * 0.85f
        val startY = activeCenterY - (rows.size - 1) * rowHeight + scrollOffset

        // 4. Efek 3D Cinema Tilt halus (sedikit miring seperti monitor direkam kamera)
        c.save()
        val camTiltDeg = (if (warm) -2.2f else -2.8f) + 0.6f * sin(tMs * 0.0012f)
        c.rotate(camTiltDeg, w * 0.5f, h * 0.5f)
        val zoom = 1.04f + 0.015f * sin(tMs * 0.0018f)
        c.scale(zoom, zoom, w * 0.5f, h * 0.5f)

        // Tab Bar VS Code di atas
        val tabY = h * 0.13f
        p.reset(); p.color = Color.argb(140, 22, 26, 40)
        c.drawRoundRect(RectF(w * 0.08f, tabY - 26f * u, w * 0.92f, tabY + 26f * u), 12f * u, 12f * u, p)
        tp.reset(); tp.isAntiAlias = true; tp.typeface = mono; tp.textSize = 18f * u
        tp.color = cAccent
        c.drawText("TS  $camelTitle.ts", w * 0.12f, tabY + 6f * u, tp)
        tp.color = Color.argb(120, 148, 163, 184)
        c.drawText("// ${m.artist.take(24)}", w * 0.56f, tabY + 6f * u, tp)

        // Radial bloom lembut mengikuti posisi kursor aktif
        val cursorScreenX = (baseLeftX + activeCursorW).coerceIn(w * 0.15f, w * 0.85f)
        p.reset()
        p.shader = RadialGradient(
            cursorScreenX, activeCenterY, max(w, h) * 0.42f,
            intArrayOf(
                if (warm) Color.argb(95, 255, 130, 40) else Color.argb(95, 56, 189, 248),
                if (warm) Color.argb(30, 239, 68, 68) else Color.argb(35, 236, 72, 153),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(-w * 0.2f, -h * 0.2f, w * 1.2f, h * 1.2f, p)
        p.shader = null

        // 5. Render semua baris kode
        tp.reset(); tp.isAntiAlias = true; tp.typeface = mono; tp.textSize = codeFontSize
        rows.forEachIndexed { rIdx, row ->
            val isActive = rIdx == rows.lastIndex
            val dist = rows.lastIndex - rIdx
            val y = startY + rIdx * rowHeight
            val alpha = when {
                isActive -> 255
                dist == 1 -> 165
                dist == 2 -> 95
                else -> 48
            }

            // Kotak Highlight Baris Aktif (VS Code Active Line Box)
            if (isActive) {
                val boxRect = RectF(-w * 0.1f, y - codeFontSize * 1.15f, w * 1.1f, y + codeFontSize * 0.48f)
                p.reset(); p.color = cBoxFill
                c.drawRect(boxRect, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f * u; p.color = cBoxStroke
                c.drawLine(boxRect.left, boxRect.top, boxRect.right, boxRect.top, p)
                c.drawLine(boxRect.left, boxRect.bottom, boxRect.right, boxRect.bottom, p)
                p.style = Paint.Style.FILL
            }

            val fullLen = row.tokens.sumOf { it.first.length }
            var charsLeft = max(1, (fullLen * row.prog).toInt())
            var x = baseLeftX

            for ((tok, col) in row.tokens) {
                if (charsLeft <= 0) break
                val drawStr = if (tok.length <= charsLeft) tok else tok.substring(0, charsLeft)
                charsLeft -= drawStr.length
                val tw = tp.measureText(drawStr)
                tp.color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
                if (isActive || dist == 1) {
                    val glowRad = if (isActive) 16f * u else 8f * u
                    val glowAlpha = if (isActive) 175 else 75
                    tp.setShadowLayer(glowRad, 0f, 0f, Color.argb(glowAlpha, Color.red(col), Color.green(col), Color.blue(col)))
                } else {
                    tp.clearShadowLayer()
                }
                c.drawText(drawStr, x, y, tp)

                // Garis bergelombang (squiggle) khas TypeScript di bawah token aktif/sebelumnya
                if (row.squiggle && drawStr.length >= 4 && col == cMain && (isActive || dist == 1)) {
                    val sqPath = Path()
                    val sqY = y + 7f * u
                    var sx = x
                    var up = true
                    sqPath.moveTo(sx, sqY)
                    while (sx < x + tw) {
                        sx += 6f * u
                        sqPath.lineTo(min(sx, x + tw), sqY + (if (up) -2.8f else 2.8f) * u)
                        up = !up
                    }
                    p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f * u
                    p.color = Color.argb(alpha, 250, 204, 21)
                    c.drawPath(sqPath, p)
                    p.style = Paint.Style.FILL
                }
                x += tw
            }
            tp.clearShadowLayer()

            // Kursor vertikal neon menyala di ujung baris aktif
            if (isActive) {
                val blink = 0.65f + 0.35f * sin(tMs * 0.014f)
                p.reset()
                p.color = Color.argb((255 * blink).toInt(), Color.red(cCursor), Color.green(cCursor), Color.blue(cCursor))
                p.setShadowLayer(14f * u, 0f, 0f, cCursor)
                c.drawRoundRect(
                    RectF(x + 4f * u, y - codeFontSize * 0.92f, x + 9.5f * u, y + 6f * u),
                    3f * u, 3f * u, p
                )
                p.clearShadowLayer()
            }
        }
        c.restore()

        // 6. Watermark pill gelap elegan di bawah tengah: [Logo] Vortex Music
        val wmY = if (isWide) h * 0.90f else h * 0.91f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = hand; tp.textSize = (if (isWide) 20f else 22f) * u
        tp.color = Color.argb(235, 248, 250, 252)
        val wmText = m.watermark.ifBlank { "Vortex Music" }
        val textW = tp.measureText(wmText)
        val iconSize = (if (isWide) 24f else 26f) * u
        val gap = 9f * u
        val padX = 16f * u
        val padY = 8f * u
        val pillW = (if (logo != null) iconSize + gap else 0f) + textW + padX * 2f
        val pillH = iconSize + padY * 2f
        val pillRect = RectF((w - pillW) / 2f, wmY - pillH / 2f, (w + pillW) / 2f, wmY + pillH / 2f)

        p.reset(); p.color = Color.argb(145, 14, 16, 26)
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * u; p.color = Color.argb(80, 255, 255, 255)
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, p)
        p.style = Paint.Style.FILL

        val wx = pillRect.left + padX
        logo?.let {
            c.drawBitmap(it, null, RectF(wx, wmY - iconSize / 2f, wx + iconSize, wmY + iconSize / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.drawText(wmText, wx + (if (logo != null) iconSize + gap else 0f), wmY + (tp.textSize * 0.34f), tp)
    }

    private fun paper(c: Canvas, w: Int, h: Int, u: Float) {
        c.drawColor(Color.rgb(251, 247, 234))
        p.reset(); p.color = Color.rgb(201, 219, 238); p.strokeWidth = 2 * u
        var y = 120 * u
        while (y < h) { c.drawLine(0f, y, w.toFloat(), y, p); y += 56 * u }
        p.color = Color.rgb(239, 140, 152); p.strokeWidth = 3 * u; c.drawLine(96 * u, 0f, 96 * u, h.toFloat(), p)
        p.reset(); p.color = Color.rgb(226, 220, 205)
        for (i in 0 until 6) c.drawCircle(34 * u, (h * (0.12f + i * 0.16f)), 13 * u, p)
    }

    private fun sparkle(c: Canvas, x: Float, y: Float, r: Float, paint: Paint) {
        val k = r * 0.22f
        val path = Path().apply {
            moveTo(x, y - r); lineTo(x + k, y - k); lineTo(x + r, y); lineTo(x + k, y + k)
            lineTo(x, y + r); lineTo(x - k, y + k); lineTo(x - r, y); lineTo(x - k, y - k); close()
        }
        c.drawPath(path, paint)
    }

    private fun tri(c: Canvas, cx0: Float, cy: Float, s: Float, dir: Int, paint: Paint) {
        for (off in listOf(-0.5f, 0.5f)) {
            val x = cx0 + off * s * dir
            val path = Path().apply {
                moveTo(x + dir * s * 0.6f, cy - s); lineTo(x - dir * s * 0.6f, cy); lineTo(x + dir * s * 0.6f, cy + s); close()
            }
            c.drawPath(path, paint)
        }
    }

    private fun heart(c: Canvas, x: Float, y: Float, s: Float, color: Int, pulse: Float) {
        val k = s * (1f + 0.15f * pulse)
        val path = Path().apply {
            moveTo(x, y + k * 0.9f)
            cubicTo(x - k * 1.6f, y - k * 0.2f, x - k * 0.7f, y - k * 1.3f, x, y - k * 0.35f)
            cubicTo(x + k * 0.7f, y - k * 1.3f, x + k * 1.6f, y - k * 0.2f, x, y + k * 0.9f)
        }
        p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = k * 0.28f; p.color = color; c.drawPath(path, p)
    }

    private fun watermark(c: Canvas, w: Int, h: Int, u: Float, soft: Boolean, text: String) {
        tp.reset(); tp.isAntiAlias = true; tp.typeface = hand; tp.textSize = 34 * u
        val tw = tp.measureText(text)
        val ph = 64 * u; val pw = tw + 44 * u + 40 * u
        val r = RectF((w - pw) / 2, h - 118 * u, (w + pw) / 2, h - 118 * u + ph)
        if (soft) {
            p.reset(); p.color = INK; c.drawRoundRect(RectF(r.left + 5 * u, r.top + 5 * u, r.right + 5 * u, r.bottom + 5 * u), ph / 2, ph / 2, p)
            p.color = Color.rgb(255, 246, 214); c.drawRoundRect(r, ph / 2, ph / 2, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 3 * u; p.color = INK; c.drawRoundRect(r, ph / 2, ph / 2, p)
            tp.color = INK
        } else {
            p.reset(); p.color = Color.argb(95, 0, 0, 0); c.drawRoundRect(r, ph / 2, ph / 2, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 2 * u; p.color = Color.argb(90, 255, 255, 255); c.drawRoundRect(r, ph / 2, ph / 2, p)
            tp.color = Color.WHITE; tp.setShadowLayer(4 * u, 0f, 2 * u, Color.argb(160, 0, 0, 0))
        }
        val lx = r.left + 12 * u + 20 * u
        logo?.let {
            val rr = 20 * u
            val path = Path().apply { addCircle(lx, r.centerY(), rr, Path.Direction.CW) }
            c.save(); c.clipPath(path)
            c.drawBitmap(it, Rect(0, 0, it.width, it.height), RectF(lx - rr, r.centerY() - rr, lx + rr, r.centerY() + rr), Paint(Paint.FILTER_BITMAP_FLAG)); c.restore()
        }
        tp.textAlign = Paint.Align.LEFT
        c.drawText(text, lx + 20 * u + 12 * u, r.centerY() + 11 * u, tp)
    }

    private companion object { val INK = Color.rgb(22, 32, 79) }
}

// ---------------------------------------------------------------------------------------------
// Potongan audio -> file m4a (AAC)
// ---------------------------------------------------------------------------------------------

object AudioSegment {
    private const val AAC = "audio/mp4a-latm"

    suspend fun durationMs(ctx: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        runCatching {
            val r = android.media.MediaMetadataRetriever()
            r.setDataSource(ctx, uri)
            val d = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            r.release(); d
        }.getOrDefault(0L)
    }

    suspend fun prepare(ctx: Context, uri: Uri, startMs: Long, durMs: Long): File = withContext(Dispatchers.Default) {
        val ex = MediaExtractor()
        ex.setDataSource(ctx, uri, null)
        var idx = -1; var fmt: MediaFormat? = null
        for (i in 0 until ex.trackCount) {
            val f = ex.getTrackFormat(i)
            if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { idx = i; fmt = f; break }
        }
        if (idx < 0 || fmt == null) { ex.release(); throw ToolException("File tidak berisi audio.") }
        val mime = fmt.getString(MediaFormat.KEY_MIME)!!
        ex.selectTrack(idx)
        val startUs = startMs * 1000; val endUs = (startMs + durMs) * 1000
        ex.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val out = File(ctx.cacheDir, "vmc_audio_${System.currentTimeMillis()}.m4a")
        val mux = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            if (mime == AAC) {
                val t = mux.addTrack(fmt); mux.start()
                val buf = ByteBuffer.allocate(512 * 1024); val info = MediaCodec.BufferInfo()
                while (true) {
                    val n = ex.readSampleData(buf, 0); if (n < 0) break
                    val st = ex.sampleTime; if (st > endUs) break
                    info.set(0, n, (st - startUs).coerceAtLeast(0), if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                    mux.writeSampleData(t, buf, info); ex.advance()
                }
            } else {
                if (!transcode(ex, fmt, mime, mux, startUs, endUs)) throw ToolException("Audio tidak bisa dikonversi (format $mime).")
            }
            mux.stop()
        } finally { runCatching { mux.release() }; ex.release() }
        out
    }

    /** Decode apa pun -> PCM -> AAC. Timestamp AAC dihitung dari jumlah sampel (bukan dari PTS sumber), jadi tidak melompat. */
    private fun transcode(ex: MediaExtractor, fmt: MediaFormat, mime: String, mux: MediaMuxer, startUs: Long, endUs: Long): Boolean {
        val dec = MediaCodec.createDecoderByType(mime)
        dec.configure(fmt, null, null, 0); dec.start()
        var enc: MediaCodec? = null
        var sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val dInfo = MediaCodec.BufferInfo(); val eInfo = MediaCodec.BufferInfo()
        var inDone = false; var decDone = false; var encEos = false
        var track = -1; var started = false; var wrote = 0
        var framesFed = 0L

        fun drainEnc(): Boolean {
            val e = enc ?: return false
            while (true) {
                val i = e.dequeueOutputBuffer(eInfo, 0)
                when {
                    i == MediaCodec.INFO_TRY_AGAIN_LATER -> return false
                    i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { if (!started) { track = mux.addTrack(e.outputFormat); mux.start(); started = true } }
                    i >= 0 -> {
                        val b = e.getOutputBuffer(i)!!
                        if (eInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) eInfo.size = 0
                        if (eInfo.size > 0 && started) {
                            b.position(eInfo.offset); b.limit(eInfo.offset + eInfo.size)
                            mux.writeSampleData(track, b, eInfo); wrote++
                        }
                        e.releaseOutputBuffer(i, false)
                        if (eInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                    }
                }
            }
        }
        fun startEnc() {
            val f = MediaFormat.createAudioFormat(AAC, sr, ch).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 160_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
            }
            enc = MediaCodec.createEncoderByType(AAC).also { it.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); it.start() }
        }

        try {
            var guard = 0
            var encDone = false
            while (!encDone) {
                if (!inDone) {
                    val ii = dec.dequeueInputBuffer(5_000)
                    if (ii >= 0) {
                        val ib = dec.getInputBuffer(ii)!!
                        val n = ex.readSampleData(ib, 0); val st = ex.sampleTime
                        if (n < 0 || st > endUs) { dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { dec.queueInputBuffer(ii, 0, n, st, 0); ex.advance() }
                    }
                }
                if (!decDone) {
                    val oi = dec.dequeueOutputBuffer(dInfo, 5_000)
                    if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val of = dec.outputFormat
                        sr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    } else if (oi >= 0) {
                        if (enc == null) startEnc()
                        val ob = dec.getOutputBuffer(oi)!!
                        val bpf = 2 * ch
                        var off = dInfo.offset; val end = dInfo.offset + dInfo.size
                        if (dInfo.presentationTimeUs < startUs && dInfo.size > 0) {
                            val skip = ((startUs - dInfo.presentationTimeUs) * sr / 1_000_000L).toInt() * bpf
                            off = (off + skip).coerceAtMost(end)
                        }
                        while (off < end) {
                            val ei = enc!!.dequeueInputBuffer(10_000)
                            if (ei < 0) { drainEnc(); continue }
                            val eb = enc!!.getInputBuffer(ei)!!; eb.clear()
                            val n = (minOf(eb.remaining(), end - off) / bpf) * bpf
                            if (n <= 0) { enc!!.queueInputBuffer(ei, 0, 0, framesFed * 1_000_000L / sr, 0); break }
                            val dup = ob.duplicate(); dup.position(off); dup.limit(off + n); eb.put(dup)
                            enc!!.queueInputBuffer(ei, 0, n, framesFed * 1_000_000L / sr, 0)
                            framesFed += n / bpf; off += n
                        }
                        if (dInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) decDone = true
                        dec.releaseOutputBuffer(oi, false)
                    }
                }
                if (decDone && !encEos && enc != null) {
                    val ei = enc!!.dequeueInputBuffer(10_000)
                    if (ei >= 0) { enc!!.queueInputBuffer(ei, 0, 0, framesFed * 1_000_000L / sr, MediaCodec.BUFFER_FLAG_END_OF_STREAM); encEos = true }
                }
                if (decDone && enc == null) break
                encDone = drainEnc()
                if (++guard > 5_000_000) throw ToolException("Transcode audio macet.")
            }
        } finally {
            runCatching { dec.stop() }; runCatching { dec.release() }
            runCatching { enc?.stop() }; runCatching { enc?.release() }
        }
        if (started) return true
        return false
    }
}

// ---------------------------------------------------------------------------------------------
// Exporter video
// ---------------------------------------------------------------------------------------------

object MotionExporter {
    /**
     * Render deterministik: tiap frame = 1 buffer YUV dengan timestamp pasti (frame*1/fps).
     * Tidak ada lagi frame yang dibuang encoder (penyebab video kedat-kedut), dan audio ikut di-mux berurutan.
     * [audioClip] = klip m4a siap pakai (sudah dipotong, dari resolver Video Lirik); jika null, dipakai [audioUri].
     */
    suspend fun export(
        ctx: Context, painter: MotionPainter, assets: MotionAssets, params: MotionParams,
        audioUri: Uri?, startMs: Long, durMs: Long, totalMs: Long,
        w: Int = 1080, h: Int = 1920, fps: Int = 30, audioClip: File? = null, onProgress: (Float) -> Unit,
    ): Uri = withContext(Dispatchers.Default) {
        var audioFile: File? = null
        var ownsAudio = false
        if (audioClip != null && audioClip.exists() && audioClip.length() > 0) audioFile = audioClip
        else if (audioUri != null) {
            audioFile = try { AudioSegment.prepare(ctx, audioUri, startMs, durMs).also { ownsAudio = true } }
            catch (e: Throwable) { throw ToolException("Audio lagu gagal diproses: ${e.message ?: e.javaClass.simpleName}") }
        }
        // Analisis bass dari audio -> dentuman di visual (gagal = lanjut tanpa, pakai denyut BPM)
        val af: File? = audioFile
        if (af != null) {
            onProgress(0.005f)
            params.bass = runCatching {
                val raw = com.ikyvortex.vortexmusic.lyricvideo.AudioAmplitudeAnalyzer.analyzeAmplitudes(af, 30, durMs)
                bassEnvelope(raw)
            }.getOrNull()
        }
        val tmp = File(ctx.cacheDir, "vmc_motion_${System.currentTimeMillis()}.mp4")
        var err: Throwable? = null
        try {
            for ((tw, th, br) in listOf(Triple(w, h, 14_000_000), Triple(720, 1280, 8_000_000))) {
                try {
                    encode(ctx, painter, assets, params, audioFile, startMs, durMs, totalMs, tw, th, fps, br, tmp, onProgress)
                    onProgress(1f)
                    return@withContext saveToGallery(ctx, tmp).also { tmp.delete() }
                } catch (e: ToolException) { throw e }
                catch (e: Throwable) { err = e; tmp.delete() }
            }
            throw ToolException("Gagal merender video: ${err?.message ?: err?.javaClass?.simpleName}")
        } finally {
            if (ownsAudio) audioFile?.delete()
        }
    }

    /** Normalisasi + attack cepat / decay lambat supaya tiap kick terasa "ndut" lalu mereda halus. */
    private fun bassEnvelope(raw: FloatArray): FloatArray {
        if (raw.isEmpty()) return raw
        val sorted = raw.copyOf().also { it.sort() }
        val ref = sorted[(sorted.size * 0.95f).toInt().coerceAtMost(sorted.size - 1)].coerceAtLeast(1e-4f)
        val out = FloatArray(raw.size)
        var prev = 0f
        for (i in raw.indices) {
            val v = (raw[i] / ref).coerceIn(0f, 1f)
            prev = maxOf(v * v, prev * 0.78f)
            out[i] = prev
        }
        return out
    }

    private fun encode(
        ctx: Context, painter: MotionPainter, assets: MotionAssets, params: MotionParams,
        audioFile: File?, startMs: Long, durMs: Long, totalMs: Long,
        w: Int, h: Int, fps: Int, bitrate: Int, out: File, onProgress: (Float) -> Unit,
    ) {
        if (out.exists()) out.delete()
        val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var aEx: MediaExtractor? = null; var aTrack = -1
        var vTrack = -1; var started = false; var vWritten = 0
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
            if (audioFile != null) {
                aEx = MediaExtractor().apply { setDataSource(audioFile.absolutePath) }
                for (i in 0 until aEx.trackCount) {
                    val f = aEx.getTrackFormat(i)
                    if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { aEx.selectTrack(i); aTrack = muxer.addTrack(f); break }
                }
                if (aTrack < 0) throw ToolException("Klip audio tidak berisi trek audio.")
            }
            val frameUs = 1_000_000L / fps
            val aBuf = ByteBuffer.allocateDirect(256 * 1024); val aInfo = MediaCodec.BufferInfo()
            var aFirst = -1L; var aDone = aEx == null
            fun flushAudio(upToUs: Long) {
                val ex = aEx ?: return
                while (!aDone) {
                    val t = ex.sampleTime
                    if (t < 0) { aDone = true; return }
                    if (aFirst < 0) aFirst = t
                    val rel = t - aFirst
                    if (rel > durMs * 1000L) { aDone = true; return }
                    if (rel > upToUs) return
                    aBuf.clear(); val n = ex.readSampleData(aBuf, 0); if (n < 0) { aDone = true; return }
                    aInfo.set(0, n, rel, MediaCodec.BUFFER_FLAG_KEY_FRAME)
                    muxer.writeSampleData(aTrack, aBuf, aInfo); ex.advance()
                }
            }
            val info = MediaCodec.BufferInfo()
            fun drain(wait: Boolean): Boolean {
                while (true) {
                    val i = enc.dequeueOutputBuffer(info, if (wait) 10_000 else 0)
                    if (i == MediaCodec.INFO_TRY_AGAIN_LATER) return false
                    if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!started) { vTrack = muxer.addTrack(enc.outputFormat); muxer.start(); started = true }
                        continue
                    }
                    if (i < 0) continue
                    val b = enc.getOutputBuffer(i)!!
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                    if (info.size > 0 && started) {
                        b.position(info.offset); b.limit(info.offset + info.size)
                        flushAudio(info.presentationTimeUs)
                        muxer.writeSampleData(vTrack, b, info); vWritten++
                    }
                    enc.releaseOutputBuffer(i, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                }
            }

            val frames = (durMs * fps / 1000).toInt().coerceAtLeast(1)
            val canvas = Canvas(bmp)
            val px = IntArray(w * h)
            val tmpPx = IntArray(w * h)
            painter.prepare(w, h, assets, params.blur)
            var f = 0
            while (f < frames) {
                val ii = enc.dequeueInputBuffer(10_000)
                if (ii < 0) { drain(false); continue }
                bmp.eraseColor(Color.BLACK)
                painter.draw(canvas, w, h, f * 1000f / fps, durMs, startMs, totalMs, assets, params)
                bmp.getPixels(px, 0, w, 0, 0, w, h)
                enhanceHdPublic(px, tmpPx, w, h)
                val img = enc.getInputImage(ii) ?: throw IllegalStateException("Encoder tidak mendukung Image")
                fillYuv(img, px, w, h)
                enc.queueInputBuffer(ii, 0, w * h * 3 / 2, f * frameUs, 0)
                drain(false)
                f++
                onProgress(f.toFloat() / frames * 0.97f)
            }
            while (true) {
                val ii = enc.dequeueInputBuffer(10_000)
                if (ii >= 0) { enc.queueInputBuffer(ii, 0, 0, frames * frameUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM); break }
                drain(false)
            }
            var done = false; var guard = 0
            while (!done) { done = drain(true); if (++guard > 3000) break }
            if (vWritten == 0) throw IllegalStateException("Encoder tidak menghasilkan frame")
            flushAudio(Long.MAX_VALUE)
            muxer.stop()
        } finally {
            runCatching { enc.stop() }; runCatching { enc.release() }
            runCatching { muxer.release() }; runCatching { aEx?.release() }; runCatching { bmp.recycle() }
        }
    }

    /**
     * Native HD Enhancer (adaptasi filter Remini: convolution unsharp [[0,-0.4,0],[-0.4,2.6,-0.4],[0,-0.4,0]]
     * + contrast 1.06 + saturation 1.10 + brightness +0.02) langsung di ARGB pixel array.
     */
    fun enhanceHdPublic(px: IntArray, tmp: IntArray, w: Int, h: Int) {
        System.arraycopy(px, 0, tmp, 0, px.size)
        val k = 0.40f
        val centerW = 1f + 4f * k // 2.6f
        val contrast = 1.06f
        val sat = 1.10f
        val bright = 5.1f // +0.02 * 255
        for (y in 1 until h - 1) {
            var i = y * w + 1
            for (x in 1 until w - 1) {
                val c = tmp[i]; val l = tmp[i - 1]; val r = tmp[i + 1]; val u = tmp[i - w]; val d = tmp[i + w]
                var rf = ((c shr 16) and 255) * centerW - k * (((l shr 16) and 255) + ((r shr 16) and 255) + ((u shr 16) and 255) + ((d shr 16) and 255))
                var gf = ((c shr 8) and 255) * centerW - k * (((l shr 8) and 255) + ((r shr 8) and 255) + ((u shr 8) and 255) + ((d shr 8) and 255))
                var bf = (c and 255) * centerW - k * ((l and 255) + (r and 255) + (u and 255) + (d and 255))
                rf = (rf - 128f) * contrast + 128f + bright
                gf = (gf - 128f) * contrast + 128f + bright
                bf = (bf - 128f) * contrast + 128f + bright
                val luma = 0.299f * rf + 0.587f * gf + 0.114f * bf
                val ri = (luma + (rf - luma) * sat).toInt().coerceIn(0, 255)
                val gi = (luma + (gf - luma) * sat).toInt().coerceIn(0, 255)
                val bi = (luma + (bf - luma) * sat).toInt().coerceIn(0, 255)
                px[i] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
                i++
            }
        }
    }

    /** ARGB -> YUV420 langsung ke Image encoder (menghormati stride/pixelStride perangkat). */
    fun fillYuvPublic(img: android.media.Image, px: IntArray, w: Int, h: Int) = fillYuv(img, px, w, h)

    private fun fillYuv(img: android.media.Image, px: IntArray, w: Int, h: Int) {
        val yP = img.planes[0]; val uP = img.planes[1]; val vP = img.planes[2]
        val yB = yP.buffer; val uB = uP.buffer; val vB = vP.buffer
        val yRow = yP.rowStride; val uRow = uP.rowStride; val vRow = vP.rowStride
        val uPix = uP.pixelStride; val vPix = vP.pixelStride
        val yRowBuf = ByteArray(w)
        for (y in 0 until h) {
            val base = y * w; val yo = y * yRow
            for (x in 0 until w) {
                val c = px[base + x]
                val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
                val yy = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yRowBuf[x] = (if (yy > 255) 255 else if (yy < 0) 0 else yy).toByte()
            }
            yB.position(yo); yB.put(yRowBuf, 0, w)
            if (y and 1 == 0) {
                val cy = y shr 1
                var x = 0
                while (x < w) {
                    val c = px[base + x]
                    val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
                    val cx = x shr 1
                    uB.put(cy * uRow + cx * uPix, (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255).toByte())
                    vB.put(cy * vRow + cx * vPix, (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255).toByte())
                    x += 2
                }
            }
        }
    }

    private fun saveToGallery(ctx: Context, src: File): Uri {
        val name = "VortexPoster_${System.currentTimeMillis()}.mp4"
        val cv = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Vortex")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv) ?: throw ToolException("Gagal menyimpan ke galeri.")
        ctx.contentResolver.openOutputStream(uri)?.use { o -> src.inputStream().use { it.copyTo(o) } } ?: throw ToolException("Gagal menulis file.")
        return uri
    }
}
