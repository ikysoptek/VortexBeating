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
    var keySound: Boolean = false,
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
    private fun drawPastel3DCanvas(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        val isWide = w > h
        val u = min(w, h) / 720f
        val curSongMs = startMs + tMs.toLong() + 120L
        val sec = tMs / 1000f

        // 1. Latar 3D off-white lembut seperti ruang studio putih di video referensi
        c.drawColor(Color.rgb(244, 246, 251))
        p.reset()
        p.shader = RadialGradient(
            w * 0.50f, h * 0.45f, max(w, h) * 0.72f,
            intArrayOf(Color.argb(38, 244, 114, 182), Color.argb(24, 192, 132, 252), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        val rawLyrics = m.lyrics.filter { it.second.isNotBlank() }
        val activeIdx = if (rawLyrics.isNotEmpty()) {
            var idx = -1
            for (i in rawLyrics.indices) {
                if (rawLyrics[i].first <= curSongMs) idx = i else break
            }
            idx
        } else -1

        // Penutup Terminal di 2.6 detik terakhir
        val outroDur = min(2600f, durMs * 0.22f).coerceAtLeast(1600f)
        val outroStart = (durMs - outroDur).coerceAtLeast(0f)
        val outroElapsed = (tMs - outroStart).coerceAtLeast(0f)
        val slideProg = (outroElapsed / 320f).coerceIn(0f, 1f)
        val slideEase = 1f - (1f - slideProg) * (1f - slideProg) * (1f - slideProg)

        val snakeTitle = m.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "vortex_track" }.take(20)
        val camelTitle = m.title.trim().split(Regex("\\s+")).mapIndexed { idx, w0 ->
            val cl = w0.lowercase().replace(Regex("[^a-z0-9]"), "")
            if (idx == 0) cl else cl.replaceFirstChar { it.uppercase() }
        }.joinToString("").ifBlank { "vortexTrack" }.take(22)
        val artistSlug = m.artist.lowercase().replace(Regex("[^a-z0-9]+"), "").ifBlank { "vortex" }.take(16)
        val titleSeed = kotlin.math.abs(m.title.hashCode())
        val boldMono = Typeface.create(mono, Typeface.BOLD)
        val wmReserveH = (if (isWide) 88f else 98f) * u
        val termPanelH = (if (isWide) 250f else 290f) * u

        fun cleanIdent(raw: String, fallback: String): String {
            val cleaned = raw.lowercase().replace(Regex("[^a-z0-9]"), "")
            return if (cleaned.isNotEmpty()) cleaned else fallback
        }

        class P3Tok(val txt: String, val col: Int, val sq: Int = 0, val hl: Int = 0)
        class P3Line(
            val lineNum: Int,
            val tokens: List<P3Tok>,
            val typeProg: Float,
            val rawText: String,
            val isActive: Boolean,
            val indent: Int = 1
        )

        val cDark = Color.rgb(28, 36, 52)
        val cPink = Color.rgb(219, 39, 119)
        val cPurple = Color.rgb(124, 58, 237)
        val cCyan = Color.rgb(8, 145, 178)
        val cGreen = Color.rgb(5, 150, 105)
        val cAmber = Color.rgb(217, 119, 6)
        val cComment = Color.rgb(148, 163, 184)

        fun tokenize3D(line: String, lineIdx: Int): List<P3Tok> {
            val words = line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return emptyList()
            val fnPal = intArrayOf(cPurple, cCyan, cPink, cGreen)
            val strPal = intArrayOf(cGreen, cCyan, cPink, cPurple)
            val cFn = fnPal[lineIdx % fnPal.size]
            val cStr = strPal[(lineIdx + 1) % strPal.size]
            val sq = if (lineIdx % 4 == 0) 1 else if (lineIdx % 5 == 0) 2 else 0
            val hl = when (lineIdx % 4) {
                1 -> Color.rgb(244, 114, 182)
                2 -> Color.rgb(192, 132, 252)
                else -> 0
            }
            return when (words.size) {
                1 -> listOf(
                    P3Tok("const ", cPink), P3Tok(cleanIdent(words[0], "rasa"), cDark, sq, hl), P3Tok(";", cAmber)
                )
                2 -> listOf(
                    P3Tok(cleanIdent(words[0], "aku"), cDark, sq), P3Tok(".", cAmber),
                    P3Tok(cleanIdent(words[1], "rindu"), cFn, 0, hl), P3Tok("();", cAmber)
                )
                3 -> listOf(
                    P3Tok(cleanIdent(words[0], "aku"), cDark), P3Tok(".", cAmber),
                    P3Tok(cleanIdent(words[1], "cinta"), cFn, sq, hl), P3Tok("(", cAmber),
                    P3Tok("'" + words[2].replace("'", "") + "'", cStr), P3Tok(");", cAmber)
                )
                else -> {
                    val obj = cleanIdent(words[0], "aku")
                    val m1 = cleanIdent(words[1], "rasa")
                    val m2 = cleanIdent(words[2], "").replaceFirstChar { it.uppercase() }
                    val rest = words.drop(3).joinToString(" ").replace("'", "")
                    listOf(
                        P3Tok(obj, cDark, if (sq == 2) 2 else 0), P3Tok(".", cAmber),
                        P3Tok((m1 + m2).ifBlank { "rasa" }, cFn, if (sq == 1) 1 else 0, hl),
                        P3Tok("(", cAmber), P3Tok("'" + rest + "'", cStr), P3Tok(");", cAmber)
                    )
                }
            }
        }

        // Bangun dokumen kode utuh (header + hingga 11 baris lirik agar layar penuh seperti VS Code asli)
        val entries = ArrayList<P3Line>()
        entries.add(P3Line(1, listOf(P3Tok("// ${m.title.take(28)}", cComment)), 1f, m.title, false, 0))
        entries.add(P3Line(2, listOf(
            P3Tok("import ", cPink), P3Tok("{ ", cAmber), P3Tok("vibe", cPurple), P3Tok(" } ", cAmber),
            P3Tok("from ", cPink), P3Tok("'vortex'", cGreen), P3Tok(";", cAmber)
        ), 1f, "import", false, 0))
        entries.add(P3Line(3, listOf(
            P3Tok("function ", cPink), P3Tok(camelTitle, cPurple), P3Tok("() {", cAmber)
        ), 1f, m.title, activeIdx < 0 && slideEase < 0.25f, 0))

        var scrollEase = 1f
        var activeTypeProg = 1f
        if (activeIdx >= 0) {
            val from = max(0, activeIdx - 9)
            for (i in from..activeIdx) {
                val (lineMs, text) = rawLyrics[i]
                val nextMs = rawLyrics.getOrNull(i + 1)?.first ?: (lineMs + 3200L)
                val lineDur = (nextMs - lineMs).coerceIn(550L, 4200L)
                val typeDurMs = (lineDur * 0.62f).toLong().coerceIn(380L, 2600L)
                val elapsed = (curSongMs - lineMs).coerceAtLeast(0L)
                val typeProg = if (i < activeIdx) 1f else (elapsed.toFloat() / typeDurMs.toFloat()).coerceIn(0.02f, 1f)
                if (i == activeIdx) {
                    val s = (elapsed.toFloat() / 360f).coerceIn(0f, 1f)
                    scrollEase = 1f - (1f - s) * (1f - s) * (1f - s)
                    activeTypeProg = typeProg
                }
                val isAct = (i == activeIdx) && slideEase < 0.25f
                entries.add(P3Line(i + 4, tokenize3D(text, i), typeProg, text, isAct, 1))
            }
        }

        // Inline pill beragam sesuai vibe lirik (dengan emoji)
        val sadPills = arrayOf(
            Pair("▸ ✕ kamu: undefined 😳", Color.rgb(239, 68, 68)),
            Pair("▸ ⚠ hati: not found 🥺", Color.rgb(245, 158, 11)),
            Pair("▸ ↻ kenangan: bocor 💔", Color.rgb(244, 63, 94)),
            Pair("▸ ⚠ overthinking() aktif 🌧️", Color.rgb(168, 85, 247))
        )
        val lovePills = arrayOf(
            Pair("▸ ✓ cinta() siap 💖", Color.rgb(16, 185, 129)),
            Pair("▸ ♥ signal: locked 100% 😍", Color.rgb(236, 72, 153)),
            Pair("▸ { rasa: 'sayang' } 💘", Color.rgb(124, 58, 237)),
            Pair("▸ ✦ deg-degan: true ✨", Color.rgb(245, 158, 11))
        )
        val hypePills = arrayOf(
            Pair("▸ 🔥 bass: boosted ⚡", Color.rgb(249, 115, 22)),
            Pair("▸ ✓ goyang() aktif 🎶", Color.rgb(16, 185, 129)),
            Pair("▸ ⚡ tempo: on beat 🪩", Color.rgb(14, 165, 233)),
            Pair("▸ ✦ drop: terdeteksi 🚀", Color.rgb(168, 85, 247))
        )
        val generalPills = arrayOf(
            Pair("▸ ✓ function() siap ✨", Color.rgb(16, 185, 129)),
            Pair("▸ ⚡ beat: terkalibrasi 🎧", Color.rgb(14, 165, 233)),
            Pair("▸ ⚠ js(6133): tak dibaca 👀", Color.rgb(245, 158, 11)),
            Pair("▸ ✕ galat: tak terdefinisi 😅", Color.rgb(239, 68, 68)),
            Pair("▸ ↻ loop: infinite ♾️", Color.rgb(124, 58, 237)),
            Pair("▸ ✓ sinkron 100% 🚀", Color.rgb(5, 150, 105))
        )
        fun pickPill3D(rawLine: String, lineNum: Int): Pair<String, Int> {
            val low = rawLine.lowercase()
            val idx = lineNum + titleSeed
            return when {
                Regex("(rindu|miss|cry|tangis|luka|hurt|sad|pergi|gone|leave|alone|sepi|pain|broken|hilang|maaf|sorry)").containsMatchIn(low) ->
                    sadPills[idx % sadPills.size]
                Regex("(cinta|love|sayang|hati|heart|baby|babe|kiss|peluk|forever|selamanya|manis)").containsMatchIn(low) ->
                    lovePills[idx % lovePills.size]
                Regex("(joget|goyang|dance|party|malam|night|beat|bass|gas|asik|tarik|loud|fire|lit|jump|musik)").containsMatchIn(low) ->
                    hypePills[idx % hypePills.size]
                else -> generalPills[idx % generalPills.size]
            }
        }

        // 2. TRUE 3D CLOSE-UP MACRO CAMERA — zoom dekat mengisi layar & mengikuti kursor seperti video referensi!
        val phase = sec * 0.50f
        val pitchX = (7.5f + 3.5f * sin(phase)) * (1f - slideEase * 0.85f)
        val yawY = (-6.5f + 9.0f * sin(phase * 0.72f + 0.5f)) * (1f - slideEase * 0.85f)
        val rollZ = (-3.5f + 4.0f * cos(phase * 0.65f)) * (1f - slideEase * 0.85f)
        // Close-up zoom mengisi layar, sedikit mundur saat outro Terminal muncul
        val baseZoom = if (isWide) 1.42f else 1.56f
        val zoomScale = baseZoom + 0.08f * sin(phase * 0.9f) - 0.06f * (1f - scrollEase) - 0.45f * slideEase

        val cam = android.graphics.Camera()
        val mat = android.graphics.Matrix()
        cam.save()
        cam.setLocation(0f, 0f, -22f)
        cam.rotateX(pitchX)
        cam.rotateY(yawY)
        cam.rotateZ(rollZ)
        cam.getMatrix(mat)
        cam.restore()
        val focusY = h * 0.54f
        mat.preTranslate(-w * 0.46f, -focusY)
        mat.postScale(zoomScale, zoomScale, w * 0.46f, focusY)
        mat.postTranslate(w * 0.48f, h * 0.48f)

        // 3. Render Jendela VS Code 3D Melayang di dalam matriks kamera 3D
        c.save()
        c.concat(mat)

        val winL = w * 0.03f
        val winT = h * 0.08f
        val winR = w * 0.97f
        val winB = h * 0.86f
        val winRect = RectF(winL, winT, winR, winB)

        // Bayangan lembut di bawah jendela 3D
        p.reset(); p.color = Color.argb(26, 30, 41, 59)
        c.drawRoundRect(RectF(winL + 8f * u, winT + 14f * u, winR + 8f * u, winB + 14f * u), 18f * u, 18f * u, p)
        // Badan jendela putih bersih
        p.color = Color.rgb(255, 255, 255)
        c.drawRoundRect(winRect, 16f * u, 16f * u, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = Color.rgb(226, 232, 240)
        c.drawRoundRect(winRect, 16f * u, 16f * u, p)
        p.style = Paint.Style.FILL

        // Title bar + macOS dots + Tab bar + Breadcrumb
        val titleH = 30f * u
        val tabH = 36f * u
        val breadH = 26f * u
        val actBarW = 42f * u

        p.color = Color.rgb(248, 250, 252)
        c.drawRoundRect(RectF(winL, winT, winR, winT + titleH + tabH), 16f * u, 16f * u, p)
        val dotY = winT + titleH * 0.52f
        p.color = Color.rgb(255, 95, 86); c.drawCircle(winL + 18f * u, dotY, 4.8f * u, p)
        p.color = Color.rgb(255, 189, 46); c.drawCircle(winL + 34f * u, dotY, 4.8f * u, p)
        p.color = Color.rgb(39, 201, 63); c.drawCircle(winL + 50f * u, dotY, 4.8f * u, p)
        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 12f * u; tp.color = Color.rgb(100, 116, 139)
        c.drawText("$snakeTitle.js — ${m.artist.take(18)}", winL + 80f * u, dotY + 4f * u, tp)

        // Tab aktif & tab kedua (# style.css)
        val tabY = winT + titleH
        val tab1Label = "$snakeTitle.js"
        tp.textSize = 13.5f * u
        val tab1W = tp.measureText(tab1Label) + 46f * u
        val tab1X = winL + actBarW
        p.color = Color.rgb(255, 255, 255)
        c.drawRect(tab1X, tabY, tab1X + tab1W, tabY + tabH, p)
        p.color = Color.rgb(236, 72, 153)
        c.drawRect(tab1X, tabY, tab1X + tab1W, tabY + 3f * u, p)
        tp.color = Color.rgb(234, 179, 8); tp.textSize = 12f * u
        c.drawText("JS", tab1X + 10f * u, tabY + tabH * 0.64f, tp)
        tp.color = Color.rgb(30, 41, 59); tp.textSize = 13.5f * u
        c.drawText(tab1Label, tab1X + 32f * u, tabY + tabH * 0.64f, tp)
        tp.color = Color.rgb(148, 163, 184)
        c.drawText("# style.css", tab1X + tab1W + 16f * u, tabY + tabH * 0.64f, tp)

        // Breadcrumb bar
        val breadY = tabY + tabH
        p.color = Color.rgb(226, 232, 240); p.strokeWidth = 1f * u
        c.drawLine(winL, breadY, winR, breadY, p)
        tp.textSize = 11.5f * u; tp.color = Color.rgb(148, 163, 184)
        c.drawText("vortex  ›  src  ›  $tab1Label  ›  $camelTitle", winL + actBarW + 12f * u, breadY + 17f * u, tp)

        // Left Activity Bar (ikon vertikal khas VS Code di sisi kiri)
        val edTop = breadY + breadH
        p.color = Color.rgb(248, 250, 252)
        c.drawRect(winL, tabY, winL + actBarW, winB - 12f * u, p)
        p.color = Color.rgb(226, 232, 240)
        c.drawLine(winL + actBarW, tabY, winL + actBarW, winB, p)
        // Ikon minimal di activity bar
        p.color = Color.rgb(236, 72, 153)
        c.drawRect(winL, edTop + 6f * u, winL + 3f * u, edTop + 34f * u, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = Color.rgb(100, 116, 139)
        c.drawRoundRect(RectF(winL + 13f * u, edTop + 10f * u, winL + 29f * u, edTop + 28f * u), 3f * u, 3f * u, p)
        c.drawCircle(winL + 20f * u, edTop + 56f * u, 7f * u, p)
        c.drawCircle(winL + 21f * u, edTop + 94f * u, 6f * u, p)
        c.drawRoundRect(RectF(winL + 14f * u, edTop + 124f * u, winL + 28f * u, edTop + 138f * u), 2f * u, 2f * u, p)
        p.style = Paint.Style.FILL

        // Area Editor Kode (clip di dalam jendela VS Code)
        val edLeft = winL + actBarW + 8f * u
        val edRight = winR - 8f * u
        val edBot = winB - 10f * u
        val codeFs = (if (isWide) 32f else 30f) * u
        val lineGap = codeFs * 1.62f
        val codeStartX = edLeft + 36f * u

        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = codeFs
        fun measureEnd3D(le: P3Line): Float {
            val fullLen = le.tokens.sumOf { it.txt.length }
            var leftC = max(1, (fullLen * le.typeProg).toInt())
            var cx = codeStartX + le.indent * 22f * u
            for (tk in le.tokens) {
                if (leftC <= 0) break
                val ds = if (tk.txt.length <= leftC) tk.txt else tk.txt.substring(0, leftC)
                leftC -= ds.length
                cx += tp.measureText(ds)
            }
            return cx
        }

        // Smooth Horizontal Pan mengikuti kursor (anti-teleport)
        val rightLim = edRight - 90f * u
        val curEndX = entries.lastOrNull()?.let { measureEnd3D(it) } ?: codeStartX
        val targetPan = if (curEndX > rightLim) -(curEndX - rightLim) else 0f
        val prevPan = if (entries.size >= 2) {
            val pe = measureEnd3D(entries[entries.lastIndex - 1])
            if (pe > rightLim) -(pe - rightLim) else 0f
        } else 0f
        val panX = prevPan * (1f - scrollEase) + targetPan * scrollEase

        c.save()
        c.clipRect(edLeft, edTop, edRight, edBot)

        val totalH = entries.size * lineGap
        val scrollOff = (1f - scrollEase) * lineGap * 0.78f
        // Posisikan baris aktif selalu nyaman di 68% tinggi editor
        val targetActY = edTop + (edBot - edTop) * 0.68f
        var curY = min(edTop + codeFs + 12f * u, targetActY - (entries.size - 1) * lineGap + scrollOff)

        var activeCursorX = codeStartX
        var activeCursorY = targetActY
        var activeLineRef: P3Line? = null
        var activeAnchorX = codeStartX

        for (le in entries) {
            if (le.isActive) {
                val barTop = curY - codeFs * 1.00f
                val barBot = curY + codeFs * 0.42f
                p.reset(); p.color = Color.argb(145, 252, 231, 243) // highlight bar pink pastel
                c.drawRect(edLeft, barTop, edRight, barBot, p)
                p.color = Color.rgb(236, 72, 153) // garis kiri magenta
                c.drawRect(edLeft, barTop, edLeft + 4f * u, barBot, p)
            }

            // Nomor baris
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 14.5f * u
            tp.color = if (le.isActive) Color.rgb(219, 39, 119) else Color.rgb(176, 188, 204)
            c.drawText("%2d".format(le.lineNum), edLeft + 8f * u, curY, tp)

            val rowPan = if (le.isActive) panX else panX * 0.30f
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = codeFs
            val fullLen = le.tokens.sumOf { it.txt.length }
            var charsLeft = max(1, (fullLen * le.typeProg).toInt())
            var x = codeStartX + le.indent * 22f * u + rowPan
            var anchorX = x

            le.tokens.forEachIndexed { tIdx, tk ->
                if (charsLeft <= 0) return@forEachIndexed
                if (tIdx == 2) anchorX = x
                val drawStr = if (tk.txt.length <= charsLeft) tk.txt else tk.txt.substring(0, charsLeft)
                charsLeft -= drawStr.length
                val tw = tp.measureText(drawStr)

                if (tk.hl != 0 && tw > 8f * u) {
                    val hr = RectF(x - 3f * u, curY - codeFs * 0.86f, x + tw + 3f * u, curY + codeFs * 0.22f)
                    p.reset(); p.color = Color.argb(52, Color.red(tk.hl), Color.green(tk.hl), Color.blue(tk.hl))
                    c.drawRoundRect(hr, 6f * u, 6f * u, p)
                }

                // Kotak ketik berbingkai pink di kata yang sedang diketik (khas video_2.mp4)
                if (le.isActive && charsLeft == 0 && le.typeProg < 0.98f && tw > 5f * u) {
                    val boxR = RectF(x - 4f * u, curY - codeFs * 0.90f, x + tw + 5f * u, curY + codeFs * 0.24f)
                    p.reset(); p.color = Color.argb(60, 244, 114, 182)
                    c.drawRoundRect(boxR, 6f * u, 6f * u, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 2.0f * u; p.color = Color.rgb(236, 72, 153)
                    c.drawRoundRect(boxR, 6f * u, 6f * u, p)
                    p.style = Paint.Style.FILL
                }

                tp.color = tk.col
                c.drawText(drawStr, x, curY, tp)

                if (tk.sq > 0 && tw > 8f * u) {
                    val sqPath = Path()
                    val sqY = curY + 5f * u
                    sqPath.moveTo(x, sqY)
                    var sx = x; var up = true
                    while (sx < x + tw) {
                        val nx = min(x + tw, sx + 5.5f * u)
                        sqPath.lineTo(nx, sqY + if (up) -2.2f * u else 2.2f * u)
                        sx = nx; up = !up
                    }
                    p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 1.8f * u
                    p.color = if (tk.sq == 2) Color.rgb(239, 68, 68) else Color.rgb(245, 158, 11)
                    c.drawPath(sqPath, p); p.style = Paint.Style.FILL
                }
                x += tw
            }

            // Inline Pill pastel beragam + emoji di ujung kanan baris selesai
            if (le.lineNum >= 4 && le.typeProg >= 0.92f && le.lineNum % 2 == 0) {
                val (dTxt, dCol) = pickPill3D(le.rawText, le.lineNum)
                tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 12.5f * u
                val dw = tp.measureText(dTxt) + 18f * u
                val dx = x + 12f * u
                val dRect = RectF(dx, curY - 17f * u, dx + dw, curY + 5f * u)
                p.reset(); p.color = Color.argb(38, Color.red(dCol), Color.green(dCol), Color.blue(dCol))
                c.drawRoundRect(dRect, 8f * u, 8f * u, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.1f * u
                p.color = Color.argb(115, Color.red(dCol), Color.green(dCol), Color.blue(dCol))
                c.drawRoundRect(dRect, 8f * u, 8f * u, p); p.style = Paint.Style.FILL
                tp.color = dCol
                c.drawText(dTxt, dx + 9f * u, curY - 2f * u, tp)
            }

            if (le.isActive) {
                activeCursorX = x
                activeCursorY = curY
                activeLineRef = le
                activeAnchorX = anchorX
                val blink = 0.72f + 0.28f * sin(tMs * 0.014f)
                p.reset(); p.color = Color.argb((255 * blink).toInt(), 236, 72, 153)
                c.drawRoundRect(RectF(x + 3f * u, curY - codeFs * 0.86f, x + 7.5f * u, curY + 4f * u), 2.5f * u, 2.5f * u, p)
            }
            curY += lineGap
        }

        // Event Overlay (Hover Tooltip Emoji & White Autocomplete Popup — singkat lalu hilang bersih!)
        activeLineRef?.let { le ->
            // 1. Hover Tooltip Emoji di atas kata (muncul singkat 0.22..0.55)
            if (le.lineNum % 3 == 1 && le.typeProg in 0.22f..0.55f) {
                val fade = when {
                    le.typeProg < 0.27f -> (le.typeProg - 0.22f) / 0.05f
                    le.typeProg > 0.48f -> (0.55f - le.typeProg) / 0.07f
                    else -> 1f
                }.coerceIn(0f, 1f)
                val w0 = cleanIdent(le.rawText.trim().split(Regex("\\s+")).firstOrNull() ?: "vibe", "vibe").take(12)
                val tipEmojis = arrayOf("😍", "😳", "🤩", "🥺", "💖", "🔥")
                val em = tipEmojis[(le.lineNum + titleSeed) % tipEmojis.size]
                val tipW = 160f * u; val tipH = 52f * u
                val tipX = max(edLeft + 10f * u, min(activeAnchorX, edRight - tipW - 12f * u))
                val tipY = activeCursorY - codeFs - tipH - 8f * u
                val tipRect = RectF(tipX, tipY, tipX + tipW, tipY + tipH)
                p.reset(); p.color = Color.argb((248 * fade).toInt(), 255, 255, 255)
                c.drawRoundRect(tipRect, 10f * u, 10f * u, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = Color.argb((225 * fade).toInt(), 236, 72, 153)
                c.drawRoundRect(tipRect, 10f * u, 10f * u, p); p.style = Paint.Style.FILL
                tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 12f * u
                tp.color = Color.argb((245 * fade).toInt(), 124, 58, 237)
                c.drawText("(function) $w0", tipX + 12f * u, tipY + 20f * u, tp)
                tp.color = Color.argb((250 * fade).toInt(), 30, 41, 59)
                c.drawText("$em $w0", tipX + 12f * u, tipY + 40f * u, tp)
            }

            // 2. White Autocomplete Popup di bawah kata (muncul singkat 0.14..0.44)
            if (le.lineNum % 3 == 2 && le.typeProg in 0.14f..0.44f) {
                val fade = when {
                    le.typeProg < 0.19f -> (le.typeProg - 0.14f) / 0.05f
                    le.typeProg > 0.38f -> (0.44f - le.typeProg) / 0.06f
                    else -> 1f
                }.coerceIn(0f, 1f)
                val ws = le.rawText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                val s1T = cleanIdent(ws.getOrNull(0) ?: "malu", "malu").take(12)
                val s2T = cleanIdent(ws.getOrNull(1) ?: "mau", "mau").take(12)
                val s3T = cleanIdent(ws.getOrNull(2) ?: "sayang", "sayang").take(12)
                val popW = 148f * u; val popH = 84f * u
                val popX = max(edLeft + 10f * u, min(activeAnchorX, edRight - popW - 12f * u))
                val popY = activeCursorY + 12f * u
                val popRect = RectF(popX, popY, popX + popW, popY + popH)
                p.reset(); p.color = Color.argb((28 * fade).toInt(), 15, 23, 42)
                c.drawRoundRect(RectF(popX + 4f * u, popY + 6f * u, popX + popW + 4f * u, popY + popH + 6f * u), 10f * u, 10f * u, p)
                p.color = Color.argb((252 * fade).toInt(), 255, 255, 255)
                c.drawRoundRect(popRect, 10f * u, 10f * u, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * u; p.color = Color.argb((220 * fade).toInt(), 226, 232, 240)
                c.drawRoundRect(popRect, 10f * u, 10f * u, p); p.style = Paint.Style.FILL
                p.color = Color.argb((225 * fade).toInt(), 252, 231, 243)
                c.drawRoundRect(RectF(popX + 4f * u, popY + 4f * u, popX + popW - 4f * u, popY + 28f * u), 6f * u, 6f * u, p)
                tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13f * u
                tp.color = Color.argb((255 * fade).toInt(), 219, 39, 119); c.drawText("◆ $s1T", popX + 12f * u, popY + 21f * u, tp)
                tp.color = Color.argb((255 * fade).toInt(), 124, 58, 237); c.drawText("◆ $s2T", popX + 12f * u, popY + 47f * u, tp)
                tp.color = Color.argb((255 * fade).toInt(), 71, 85, 105); c.drawText("◆ $s3T", popX + 12f * u, popY + 72f * u, tp)
            }

            // 3. Ledakan bersih hati & sparkle keluar dari titik ketik saat baris selesai (0.85..1.0)
            if (le.typeProg >= 0.85f) {
                val bProg = ((le.typeProg - 0.85f) / 0.15f).coerceIn(0f, 1f)
                val bEmojis = arrayOf("💗", "✨", "💖", "😳")
                tp.reset(); tp.isAntiAlias = true; tp.textSize = (15f + 5f * (1f - bProg)) * u
                for (k in 0 until 4) {
                    val ang = -1.2f + k * 0.85f
                    val distB = (16f + bProg * 46f) * u
                    c.drawText(bEmojis[(le.lineNum + k) % bEmojis.size], activeCursorX + cos(ang) * distB, activeCursorY - 12f * u + sin(ang) * distB, tp)
                }
            }
        }

        c.restore() // tutup clip editor
        c.restore() // tutup kamera 3D

        // 4. Konfeti 3D warna-warni berjatuhan di ruang depan (rapi, tidak menumpuk di teks)
        val confettiCols = intArrayOf(
            Color.rgb(236, 72, 153), Color.rgb(168, 85, 247), Color.rgb(14, 165, 233),
            Color.rgb(245, 158, 11), Color.rgb(16, 185, 129), Color.rgb(244, 63, 94)
        )
        for (i in 0 until 20) {
            val seed = (i * 53 + 17) % 100
            val fallY = (((i * 29 % 100) * 0.01f + sec * (0.075f + (i % 4) * 0.02f)) % 1.12f - 0.06f) * h
            val swayX = (seed * 0.01f * w) + sin(sec * 2.3f + i) * 24f * u
            val col = confettiCols[i % confettiCols.size]
            val cw = (6f + (i % 3) * 4f) * u
            val ch = (12f + (i % 4) * 5f) * u
            c.save()
            c.translate(swayX, fallY)
            c.rotate(sec * (65f + (i % 5) * 28f) + i * 37f)
            p.reset(); p.color = Color.argb(225, Color.red(col), Color.green(col), Color.blue(col))
            c.drawRoundRect(RectF(-cw * 0.5f, -ch * 0.5f, cw * 0.5f, ch * 0.5f), 2f * u, 2f * u, p)
            c.restore()
        }

        // 5. Penutup Terminal VS Code — SAMA 100% (diketik satu per satu)
        if (slideEase > 0.01f) {
            val termTop = h - wmReserveH - (termPanelH * slideEase)
            val termBot = h - wmReserveH
            val statusH = 26f * u
            val tLeft = 24f * u

            c.save()
            c.clipRect(0f, termTop, w.toFloat(), termBot)
            p.reset(); p.color = Color.argb((246 * slideEase).toInt(), 10, 11, 17)
            c.drawRect(0f, termTop, w.toFloat(), termBot, p)
            p.color = Color.argb(75, 255, 255, 255); p.strokeWidth = 1.4f * u
            c.drawLine(0f, termTop, w.toFloat(), termTop, p)

            val tTabY = termTop + 25f * u
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13.5f * u
            tp.color = Color.rgb(248, 250, 252)
            c.drawText("TERMINAL", tLeft, tTabY, tp)
            p.reset(); p.color = Color.rgb(236, 72, 153)
            c.drawRect(tLeft, tTabY + 5f * u, tLeft + tp.measureText("TERMINAL"), tTabY + 8f * u, p)

            val logFs = (if (isWide) 17.5f else 16.5f) * u
            val logGap = logFs * 1.48f
            var ly = tTabY + 32f * u
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = logFs

            fun typedSlice(full: String, startMsLocal: Float, durMsLocal: Float): Pair<String, Boolean> {
                if (outroElapsed < startMsLocal) return "" to false
                val pr = ((outroElapsed - startMsLocal) / durMsLocal).coerceIn(0f, 1f)
                val cnt = (full.length * pr).toInt().coerceIn(0, full.length)
                return full.substring(0, cnt) to (pr < 1f)
            }
            fun drawTermCursor(cx: Float, cy: Float) {
                val blink = 0.55f + 0.45f * sin(tMs * 0.016f)
                p.reset(); p.color = Color.argb((245 * blink).toInt(), 74, 222, 128)
                c.drawRoundRect(RectF(cx + 4f * u, cy - logFs * 0.85f, cx + 11f * u, cy + 3f * u), 2f * u, 2f * u, p)
            }

            val prefix = "~/$artistSlug ➜ "
            val cmdFull = "bun run $camelTitle.js"
            val (cmdShown, cmdTyping) = typedSlice(cmdFull, 120f, 520f)
            if (outroElapsed >= 120f) {
                tp.color = Color.rgb(38, 255, 152); c.drawText(prefix, tLeft, ly, tp)
                val wp = tp.measureText(prefix)
                tp.color = Color.rgb(248, 250, 252); c.drawText(cmdShown, tLeft + wp, ly, tp)
                if (cmdTyping) drawTermCursor(tLeft + wp + tp.measureText(cmdShown), ly)
            }
            ly += logGap

            val (doneShown, doneTyping) = typedSlice("✓ selesai — 0 galat", 680f, 360f)
            if (doneShown.isNotEmpty()) {
                tp.color = Color.rgb(38, 255, 152); c.drawText(doneShown, tLeft, ly, tp)
                if (doneTyping) drawTermCursor(tLeft + tp.measureText(doneShown), ly)
            }
            ly += logGap * 1.1f

            val songMeta = "♪ ${m.title.take(26)} — ${m.artist.take(20)}"
            val (metaShown, metaTyping) = typedSlice(songMeta, 1080f, 440f)
            if (metaShown.isNotEmpty()) {
                tp.color = Color.rgb(255, 215, 64); c.drawText(metaShown, tLeft, ly, tp)
                if (metaTyping) drawTermCursor(tLeft + tp.measureText(metaShown), ly)
            }
            ly += logGap * 1.15f

            val (vmShown, vmTyping) = typedSlice("Vortex Music", 1560f, 280f)
            if (vmShown.isNotEmpty()) {
                tp.typeface = hand; tp.textSize = (if (isWide) 22f else 23f) * u
                tp.color = Color.rgb(248, 250, 252); c.drawText(vmShown, tLeft, ly, tp)
                if (vmTyping) drawTermCursor(tLeft + tp.measureText(vmShown), ly)
            }
            ly += logFs * 1.25f

            val (byShown, byTyping) = typedSlice("by ɪᴋʏ ᴠᴏʀᴛᴇx | 技術者", 1880f, 480f)
            if (byShown.isNotEmpty()) {
                tp.typeface = boldMono; tp.textSize = (if (isWide) 15f else 15.5f) * u
                tp.color = Color.rgb(244, 114, 182); c.drawText(byShown, tLeft, ly, tp)
                if (byTyping || outroElapsed >= 1880f) drawTermCursor(tLeft + tp.measureText(byShown), ly)
            }

            val sbTop = termBot - statusH
            p.reset(); p.color = Color.rgb(236, 72, 153); c.drawRect(0f, sbTop, w.toFloat(), termBot, p)
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13f * u
            tp.color = Color.rgb(255, 255, 255)
            c.drawText("⎇ utama      0 galat  0 peringatan", tLeft, sbTop + statusH * 0.68f, tp)
            c.restore()
        }

        // 6. Watermark pill bawah besar: [Logo] Vortex Music
        val wmY = h - wmReserveH * 0.50f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = hand; tp.textSize = (if (isWide) 28f else 30f) * u
        tp.color = Color.argb(248, 248, 250, 252)
        val wmText = m.watermark.ifBlank { "Vortex Music" }
        val textW = tp.measureText(wmText)
        val iconSize = (if (isWide) 34f else 36f) * u
        val gap = 12f * u; val padX = 22f * u; val padY = 11f * u
        val pillW = (if (logo != null) iconSize + gap else 0f) + textW + padX * 2f
        val pillH = iconSize + padY * 2f
        val pillRect = RectF((w - pillW) / 2f, wmY - pillH / 2f, (w + pillW) / 2f, wmY + pillH / 2f)
        p.reset(); p.color = Color.argb(190, 16, 18, 28)
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = Color.argb(110, 255, 255, 255)
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, p); p.style = Paint.Style.FILL
        val wx = pillRect.left + padX
        logo?.let {
            c.drawBitmap(it, null, RectF(wx, wmY - iconSize / 2f, wx + iconSize, wmY + iconSize / 2f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.drawText(wmText, wx + (if (logo != null) iconSize + gap else 0f), wmY + (tp.textSize * 0.34f), tp)
    }

    private fun drawCodeCanvas(c: Canvas, w: Int, h: Int, tMs: Float, durMs: Long, startMs: Long, m: MotionParams) {
        if (m.codeTheme == 2) { drawPastel3DCanvas(c, w, h, tMs, durMs, startMs, m); return }
        val isWide = w > h
        val u = min(w, h) / 720f
        val curSongMs = startMs + tMs.toLong() + 120L
        val isWarm = m.codeTheme == 1
        val isLight = m.codeTheme == 2
        val sec = tMs / 1000f

        // 1. Latar (Pastel Light putih bersih / Dark Cinematic)
        if (isLight) {
            c.drawColor(Color.rgb(252, 252, 255))
            p.reset()
            p.shader = RadialGradient(
                w * 0.50f, h * 0.45f, max(w, h) * 0.65f,
                intArrayOf(Color.argb(34, 244, 114, 182), Color.argb(22, 168, 85, 247), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null
        } else {
            c.drawColor(if (isWarm) Color.rgb(7, 5, 8) else Color.rgb(5, 7, 13))
            p.reset()
            p.shader = RadialGradient(
                w * 0.50f, h * 0.46f, max(w, h) * 0.60f,
                if (isWarm) intArrayOf(Color.argb(72, 235, 95, 35), Color.argb(30, 245, 158, 11), Color.TRANSPARENT)
                else intArrayOf(Color.argb(68, 56, 189, 248), Color.argb(30, 168, 85, 247), Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null
        }

        // 2. Palet warna-warni & bokeh latar (untuk Dark)
        val multiColors = if (isLight) intArrayOf(
            Color.rgb(236, 72, 153),   // hot pink
            Color.rgb(168, 85, 247),   // purple
            Color.rgb(14, 165, 233),   // sky blue
            Color.rgb(245, 158, 11),   // amber
            Color.rgb(16, 185, 129),   // emerald
            Color.rgb(244, 63, 94)     // rose
        ) else intArrayOf(
            Color.rgb(0, 229, 255),
            Color.rgb(255, 215, 0),
            Color.rgb(255, 94, 87),
            Color.rgb(0, 255, 157),
            Color.rgb(209, 136, 255),
            Color.rgb(255, 102, 196)
        )

        if (!isLight) {
            for (i in 0 until 22) {
                val seed = (i * 73 + 19) % 100
                val px = ((seed * 0.01f + sec * (0.015f + (i % 4) * 0.004f)) % 1.08f - 0.04f) * w
                val py = (((i * 37 % 100) * 0.01f - sec * (0.022f + (i % 3) * 0.006f)) % 1.0f + 1.0f) % 1.0f * h
                val r = (2.6f + (i % 4) * 1.5f) * u
                val pulseA = (55 + 55 * (0.5f + 0.5f * sin(sec * 2.8f + i))).toInt()
                val col = multiColors[i % multiColors.size]
                p.reset()
                p.color = Color.argb(pulseA, Color.red(col), Color.green(col), Color.blue(col))
                c.drawCircle(px, py, r, p)
            }
        }

        // 3. Cari baris lirik aktif
        val rawLyrics = m.lyrics.filter { it.second.isNotBlank() }
        val activeIdx = if (rawLyrics.isNotEmpty()) {
            var idx = -1
            for (i in rawLyrics.indices) {
                if (rawLyrics[i].first <= curSongMs) idx = i else break
            }
            idx
        } else -1

        // Penutup Terminal di 2.6 detik terakhir
        val outroDur = min(2600f, durMs * 0.22f).coerceAtLeast(1600f)
        val outroStart = (durMs - outroDur).coerceAtLeast(0f)
        val outroElapsed = (tMs - outroStart).coerceAtLeast(0f)
        val slideProg = (outroElapsed / 320f).coerceIn(0f, 1f)
        val slideEase = 1f - (1f - slideProg) * (1f - slideProg) * (1f - slideProg)

        val snakeTitle = m.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "vortex_track" }.take(22)
        val camelTitle = m.title.trim().split(Regex("\\s+")).mapIndexed { idx, w0 ->
            val cl = w0.lowercase().replace(Regex("[^a-z0-9]"), "")
            if (idx == 0) cl else cl.replaceFirstChar { it.uppercase() }
        }.joinToString("").ifBlank { "vortexTrack" }.take(24)
        val artistSlug = m.artist.lowercase().replace(Regex("[^a-z0-9]+"), "").ifBlank { "vortex" }.take(16)

        val boldMono = Typeface.create(mono, Typeface.BOLD)
        val wmReserveH = (if (isWide) 88f else 98f) * u
        val termPanelH = (if (isWide) 250f else 290f) * u
        val leftM = 34f * u
        val topPad = if (isWide) 30f * u else 54f * u
        val tabH = (if (isWide) 42f else 40f) * u
        val breadH = if (isLight) 26f * u else 0f
        val topSafeY = topPad + tabH + breadH + 20f * u
        val bottomSafeY = h - wmReserveH - (termPanelH * slideEase)

        fun cleanIdent(raw: String, fallback: String): String {
            val cleaned = raw.lowercase().replace(Regex("[^a-z0-9]"), "")
            return if (cleaned.isNotEmpty()) cleaned else fallback
        }

        class CodeTok(val txt: String, val col: Int, val sq: Int = 0, val hl: Int = 0)

        fun tokenizeLyric(line: String, lineIdx: Int): List<CodeTok> {
            val words = line.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return emptyList()
            val cWhite = if (isLight) Color.rgb(30, 41, 59) else Color.rgb(255, 255, 255)
            val cCoral = if (isLight) Color.rgb(219, 39, 119) else Color.rgb(255, 98, 72)
            val cGold = if (isLight) Color.rgb(124, 58, 237) else Color.rgb(255, 215, 64)
            val cCyan = if (isLight) Color.rgb(8, 145, 178) else Color.rgb(0, 229, 255)
            val cMint = if (isLight) Color.rgb(5, 150, 105) else Color.rgb(38, 255, 152)
            val cPink = if (isLight) Color.rgb(236, 72, 153) else Color.rgb(255, 102, 196)
            val cLav = if (isLight) Color.rgb(147, 51, 234) else Color.rgb(204, 136, 255)
            val cSym = if (isLight) Color.rgb(217, 119, 6) else Color.rgb(212, 226, 242)

            val fnPalette = intArrayOf(cGold, cCyan, cMint, cLav, cPink)
            val strPalette = intArrayOf(cMint, cPink, cCyan, cGold, cCoral)
            val cFn = fnPalette[lineIdx % fnPalette.size]
            val cStr = strPalette[(lineIdx + 2) % strPalette.size]
            val sq = if (lineIdx % 3 == 0) 1 else if (lineIdx % 4 == 0) 2 else 0
            val hlColor = if (isLight) {
                when (lineIdx % 4) {
                    1 -> Color.rgb(192, 132, 252)
                    2 -> Color.rgb(244, 114, 182)
                    else -> 0
                }
            } else {
                when (lineIdx % 5) {
                    1 -> Color.rgb(0, 229, 200)
                    3 -> Color.rgb(38, 255, 152)
                    4 -> Color.rgb(255, 204, 0)
                    else -> 0
                }
            }

            return when (words.size) {
                1 -> listOf(
                    CodeTok("const", cCoral), CodeTok(" ", cSym),
                    CodeTok("sing", cFn, sq), CodeTok("(", cSym),
                    CodeTok("'" + words[0].replace("'", "") + "'", cStr, 0, hlColor), CodeTok(");", cSym)
                )
                2 -> listOf(
                    CodeTok(cleanIdent(words[0], "feel"), cWhite, sq), CodeTok(".", cSym),
                    CodeTok(cleanIdent(words[1], "now"), cFn, 0, hlColor), CodeTok("();", cSym)
                )
                3 -> listOf(
                    CodeTok(cleanIdent(words[0], "feel"), cWhite), CodeTok(".", cSym),
                    CodeTok(cleanIdent(words[1], "say"), cFn, sq, hlColor), CodeTok("(", cSym),
                    CodeTok("'" + words[2].replace("'", "") + "'", cStr), CodeTok(");", cSym)
                )
                else -> {
                    val obj = cleanIdent(words[0], "feel")
                    val m1 = cleanIdent(words[1], "echo")
                    val m2 = cleanIdent(words[2], "").replaceFirstChar { it.uppercase() }
                    val rest = words.drop(3).joinToString(" ").replace("'", "")
                    listOf(
                        CodeTok(obj, cWhite, if (sq == 2) 2 else 0), CodeTok(".", cSym),
                        CodeTok((m1 + m2).ifBlank { "echo" }, cFn, if (sq == 1) 1 else 0, hlColor),
                        CodeTok("(", cSym), CodeTok("'" + rest + "'", cStr), CodeTok(");", cSym)
                    )
                }
            }
        }

        class LineEntry(
            val lineNum: Int,
            val tokens: List<CodeTok>,
            val typeProg: Float,
            val rawText: String,
            val isActive: Boolean,
            val alpha: Int
        )

        val entries = ArrayList<LineEntry>()
        entries.add(LineEntry(
            1,
            listOf(
                CodeTok(if (isLight) "function " else "async function ", if (isLight) Color.rgb(219, 39, 119) else Color.rgb(255, 98, 72)),
                CodeTok(camelTitle, if (isLight) Color.rgb(124, 58, 237) else Color.rgb(255, 215, 64)),
                CodeTok("() {", if (isLight) Color.rgb(217, 119, 6) else Color.rgb(212, 226, 242))
            ),
            1f, m.title, activeIdx < 0 && slideEase < 0.25f, if (activeIdx < 0) 255 else (if (isLight) 210 else 180)
        ))

        var scrollEase = 1f
        if (activeIdx >= 0) {
            val from = max(0, activeIdx - 3)
            for (i in from..activeIdx) {
                val (lineMs, text) = rawLyrics[i]
                val nextMs = rawLyrics.getOrNull(i + 1)?.first ?: (lineMs + 3200L)
                val lineDur = (nextMs - lineMs).coerceIn(550L, 4200L)
                val typeDurMs = (lineDur * 0.62f).toLong().coerceIn(380L, 2600L)
                val elapsed = (curSongMs - lineMs).coerceAtLeast(0L)
                val typeProg = if (i < activeIdx) 1f
                    else (elapsed.toFloat() / typeDurMs.toFloat()).coerceIn(0.02f, 1f)
                if (i == activeIdx) {
                    val s = (elapsed.toFloat() / 340f).coerceIn(0f, 1f)
                    scrollEase = 1f - (1f - s) * (1f - s) * (1f - s)
                }
                val isAct = (i == activeIdx) && slideEase < 0.25f
                val dist = activeIdx - i
                val alpha = when {
                    isAct -> 255
                    dist == 1 -> if (isLight) 230 else 215
                    dist == 2 -> if (isLight) 175 else 150
                    else -> if (isLight) 125 else 95
                }
                entries.add(LineEntry(i + 2, tokenizeLyric(text, i), typeProg, text, isAct, alpha))
            }
        }

        val codeFontSize = (if (isWide) 33f else 26.5f) * u
        val lineStepY = codeFontSize * 1.72f
        val codeStartX = leftM + (if (isWide) 48f else 42f) * u
        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = codeFontSize

        fun measureLineCursorX(le: LineEntry): Float {
            val fullLen = le.tokens.sumOf { it.txt.length }
            var charsLeft = max(1, (fullLen * le.typeProg).toInt())
            var cx = codeStartX
            for (tk in le.tokens) {
                if (charsLeft <= 0) break
                val drawStr = if (tk.txt.length <= charsLeft) tk.txt else tk.txt.substring(0, charsLeft)
                charsLeft -= drawStr.length
                cx += tp.measureText(drawStr)
            }
            return cx
        }

        // Smooth Horizontal Pan balik ke kiri (anti-teleport)
        val rightLimitX = w * 0.78f
        val curRawX = entries.lastOrNull()?.let { measureLineCursorX(it) } ?: codeStartX
        val targetPanX = if (curRawX > rightLimitX) -(curRawX - rightLimitX) else 0f
        val prevPanX = if (entries.size >= 2) {
            val prevRawX = measureLineCursorX(entries[entries.lastIndex - 1])
            if (prevRawX > rightLimitX) -(prevRawX - rightLimitX) else 0f
        } else 0f
        val panX = prevPanX * (1f - scrollEase) + targetPanX * scrollEase

        // 4. Kamera 3D Miring Tenang (TANPA getaran)
        val tiltDeg = if (isWide) -3.0f else -3.4f
        val camZoom = 1.03f + 0.008f * sin(sec * 0.8f)

        c.save()
        c.translate(w * 0.5f, h * 0.46f)
        c.rotate(tiltDeg)
        c.scale(camZoom, camZoom)
        c.translate(-w * 0.5f, -h * 0.46f)

        // 5. VS Code Tab Bar 3D di atas
        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 16f * u
        val tabLabel = "$snakeTitle.js"
        val tabW = tp.measureText(tabLabel) + 68f * u
        if (isLight) {
            val dotY = topPad + tabH * 0.5f
            p.reset(); p.color = Color.rgb(255, 95, 86); c.drawCircle(leftM, dotY, 5.5f * u, p)
            p.color = Color.rgb(255, 189, 46); c.drawCircle(leftM + 17f * u, dotY, 5.5f * u, p)
            p.color = Color.rgb(39, 201, 63); c.drawCircle(leftM + 34f * u, dotY, 5.5f * u, p)
            val tx0 = leftM + 54f * u
            p.color = Color.rgb(255, 255, 255)
            c.drawRoundRect(RectF(tx0, topPad, tx0 + tabW, topPad + tabH), 10f * u, 10f * u, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * u; p.color = Color.rgb(226, 232, 240)
            c.drawRoundRect(RectF(tx0, topPad, tx0 + tabW, topPad + tabH), 10f * u, 10f * u, p)
            p.style = Paint.Style.FILL
            p.color = Color.rgb(236, 72, 153)
            c.drawRect(tx0 + 8f * u, topPad, tx0 + tabW - 8f * u, topPad + 3.5f * u, p)
            tp.color = Color.rgb(234, 179, 8); tp.textSize = 13.5f * u
            c.drawText("JS", tx0 + 14f * u, topPad + tabH * 0.64f, tp)
            tp.color = Color.rgb(30, 41, 59); tp.textSize = 15.5f * u
            c.drawText(tabLabel, tx0 + 40f * u, topPad + tabH * 0.64f, tp)
            tp.textSize = 12.5f * u; tp.color = Color.rgb(148, 163, 184)
            c.drawText("vortex  ›  src  ›  $tabLabel  ›  $camelTitle", leftM, topPad + tabH + 18f * u, tp)
        } else {
            p.reset(); p.color = Color.argb(235, 22, 25, 38)
            c.drawRoundRect(RectF(leftM, topPad, leftM + tabW, topPad + tabH), 10f * u, 10f * u, p)
            p.color = if (isWarm) Color.rgb(251, 146, 60) else Color.rgb(0, 229, 255)
            c.drawRect(leftM + 6f * u, topPad, leftM + tabW - 6f * u, topPad + 3.5f * u, p)
            tp.color = Color.rgb(255, 215, 0); tp.textSize = 14f * u
            c.drawText("JS", leftM + 14f * u, topPad + tabH * 0.64f, tp)
            tp.color = Color.rgb(248, 250, 252); tp.textSize = 16f * u
            c.drawText(tabLabel, leftM + 42f * u, topPad + tabH * 0.64f, tp)
        }

        // Inline pill dinamis & beragam sesuai vibe lirik tiap lagu (lengkap dengan emoji)
        val titleSeed = kotlin.math.abs(m.title.hashCode())
        val sadPills = arrayOf(
            Pair("▸ ✕ kamu: undefined 😳", Color.rgb(239, 68, 68)),
            Pair("▸ ⚠ hati: not found 🥺", Color.rgb(245, 158, 11)),
            Pair("▸ ↻ kenangan: bocor 💔", Color.rgb(244, 63, 94)),
            Pair("▸ ⚠ overthinking() aktif 🌧️", Color.rgb(168, 85, 247))
        )
        val lovePills = arrayOf(
            Pair("▸ ✓ cinta() siap 💖", Color.rgb(16, 185, 129)),
            Pair("▸ ♥ signal: locked 100% 😍", Color.rgb(236, 72, 153)),
            Pair("▸ { rasa: 'sayang' } 💘", Color.rgb(124, 58, 237)),
            Pair("▸ ✦ deg-degan: true ✨", Color.rgb(245, 158, 11))
        )
        val hypePills = arrayOf(
            Pair("▸ 🔥 bass: boosted ⚡", Color.rgb(249, 115, 22)),
            Pair("▸ ✓ goyang() aktif 🎶", Color.rgb(16, 185, 129)),
            Pair("▸ ⚡ tempo: on beat 🪩", Color.rgb(14, 165, 233)),
            Pair("▸ ✦ drop: terdeteksi 🚀", Color.rgb(168, 85, 247))
        )
        val generalPills = arrayOf(
            Pair("▸ ✓ function() siap ✨", Color.rgb(16, 185, 129)),
            Pair("▸ ⚡ beat: terkalibrasi 🎧", Color.rgb(14, 165, 233)),
            Pair("▸ ⚠ js(6133): tak dibaca 👀", Color.rgb(245, 158, 11)),
            Pair("▸ ✕ galat: tak terdefinisi 😅", Color.rgb(239, 68, 68)),
            Pair("▸ ↻ loop: infinite ♾️", Color.rgb(124, 58, 237)),
            Pair("▸ ✓ sinkron 100% 🚀", Color.rgb(5, 150, 105))
        )
        fun pickDiagPill(rawLine: String, lineNum: Int): Pair<String, Int> {
            val low = rawLine.lowercase()
            val idx = lineNum + titleSeed
            return when {
                Regex("(rindu|miss|cry|tangis|luka|hurt|sad|pergi|gone|leave|alone|sepi|pain|broken|hilang|maaf|sorry)").containsMatchIn(low) ->
                    sadPills[idx % sadPills.size]
                Regex("(cinta|love|sayang|hati|heart|baby|babe|kiss|peluk|forever|selamanya|manis)").containsMatchIn(low) ->
                    lovePills[idx % lovePills.size]
                Regex("(joget|goyang|dance|party|malam|night|beat|bass|gas|asik|tarik|loud|fire|lit|jump|musik)").containsMatchIn(low) ->
                    hypePills[idx % hypePills.size]
                else -> generalPills[idx % generalPills.size]
            }
        }

        // 6. Render kode + smooth panX + komponen interaktif
        c.save()
        c.clipRect(0f, topSafeY, w.toFloat(), bottomSafeY)

        val blockH = entries.size * lineStepY
        val scrollOffset = (1f - scrollEase) * lineStepY * 0.72f
        val areaCenterY = (topSafeY + bottomSafeY) * 0.5f
        var curY = max(topSafeY + codeFontSize + 14f * u, areaCenterY - blockH * 0.5f + codeFontSize + scrollOffset)

        for (le in entries) {
            if (le.isActive) {
                val barTop = curY - codeFontSize * 1.02f
                val barBot = curY + codeFontSize * 0.44f
                if (isLight) {
                    p.reset(); p.color = Color.argb(115, 252, 231, 243)
                    c.drawRect(0f, barTop, w.toFloat(), barBot, p)
                    p.color = Color.rgb(236, 72, 153)
                    c.drawRect(leftM - 14f * u, barTop, leftM - 9f * u, barBot, p)
                } else {
                    p.reset(); p.color = Color.argb(95, 44, 50, 78)
                    c.drawRect(0f, barTop, w.toFloat(), barBot, p)
                    p.color = if (isWarm) Color.argb(120, 251, 146, 60) else Color.argb(120, 0, 229, 255)
                    p.strokeWidth = 1.5f * u
                    c.drawLine(0f, barTop, w.toFloat(), barTop, p)
                    c.drawLine(0f, barBot, w.toFloat(), barBot, p)
                }
            }

            val rowPanX = if (le.isActive) panX else panX * 0.35f
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = (if (isWide) 18f else 16f) * u
            tp.color = if (isLight) {
                if (le.isActive) Color.rgb(219, 39, 119) else Color.argb((le.alpha * 0.55f).toInt(), 148, 163, 184)
            } else {
                Color.argb(if (le.isActive) 225 else (le.alpha * 0.60f).toInt(), 148, 163, 184)
            }
            c.drawText("%02d".format(le.lineNum), leftM + rowPanX, curY, tp)

            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = codeFontSize
            val fullLen = le.tokens.sumOf { it.txt.length }
            var charsLeft = max(1, (fullLen * le.typeProg).toInt())
            var x = codeStartX + rowPanX
            var anchorWordX = codeStartX + rowPanX

            le.tokens.forEachIndexed { tIdx, tk ->
                if (charsLeft <= 0) return@forEachIndexed
                if (tIdx == 2) anchorWordX = x
                val drawStr = if (tk.txt.length <= charsLeft) tk.txt else tk.txt.substring(0, charsLeft)
                charsLeft -= drawStr.length
                val tw = tp.measureText(drawStr)

                if (tk.hl != 0 && tw > 10f * u) {
                    val hlRect = RectF(x - 4f * u, curY - codeFontSize * 0.88f, x + tw + 4f * u, curY + codeFontSize * 0.24f)
                    p.reset()
                    p.color = Color.argb((le.alpha * (if (isLight) 0.26f else 0.34f)).toInt(), Color.red(tk.hl), Color.green(tk.hl), Color.blue(tk.hl))
                    c.drawRoundRect(hlRect, 7f * u, 7f * u, p)
                }

                // Kotak ketik berbingkai pink di kata aktif (Pastel Light)
                if (isLight && le.isActive && charsLeft == 0 && le.typeProg < 0.97f && tw > 6f * u) {
                    val boxR = RectF(x - 4f * u, curY - codeFontSize * 0.90f, x + tw + 5f * u, curY + codeFontSize * 0.24f)
                    p.reset(); p.color = Color.argb(55, 244, 114, 182)
                    c.drawRoundRect(boxR, 6f * u, 6f * u, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 2.0f * u; p.color = Color.rgb(236, 72, 153)
                    c.drawRoundRect(boxR, 6f * u, 6f * u, p)
                    p.style = Paint.Style.FILL
                }

                if ((drawStr == "(" || drawStr.startsWith(")")) && le.isActive && !isLight) {
                    val brRect = RectF(x - 2f * u, curY - codeFontSize * 0.86f, x + tp.measureText("(") + 2f * u, curY + codeFontSize * 0.22f)
                    p.reset(); p.color = Color.argb(65, 255, 255, 255)
                    c.drawRoundRect(brRect, 4f * u, 4f * u, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * u; p.color = Color.argb(175, 255, 255, 255)
                    c.drawRoundRect(brRect, 4f * u, 4f * u, p)
                    p.style = Paint.Style.FILL
                }

                tp.color = Color.argb(le.alpha, Color.red(tk.col), Color.green(tk.col), Color.blue(tk.col))
                c.drawText(drawStr, x, curY, tp)

                if (tk.sq > 0 && tw > 10f * u) {
                    val sqPath = Path()
                    val sqY = curY + 6f * u
                    val amp = 2.6f * u
                    val step = 6f * u
                    sqPath.moveTo(x, sqY)
                    var sx = x
                    var up = true
                    while (sx < x + tw) {
                        val nx = min(x + tw, sx + step)
                        sqPath.lineTo(nx, sqY + if (up) -amp else amp)
                        sx = nx
                        up = !up
                    }
                    p.reset(); p.style = Paint.Style.STROKE; p.strokeWidth = 2.0f * u
                    p.color = if (tk.sq == 2) Color.argb(le.alpha, 239, 68, 68) else Color.argb(le.alpha, 245, 158, 11)
                    c.drawPath(sqPath, p)
                    p.style = Paint.Style.FILL
                }
                x += tw
            }

            // Inline Pill beragam + emoji di ujung kanan baris
            if (le.lineNum > 1 && le.typeProg >= 0.92f && le.lineNum % 2 == 0) {
                val (dTxt, dCol) = pickDiagPill(le.rawText, le.lineNum)
                tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13.5f * u
                val dw = tp.measureText(dTxt) + 20f * u
                val dx = x + 16f * u
                val dRect = RectF(dx, curY - 19f * u, dx + dw, curY + 6f * u)
                if (isLight) {
                    p.reset(); p.color = Color.argb((le.alpha * 0.16f).toInt(), Color.red(dCol), Color.green(dCol), Color.blue(dCol))
                    c.drawRoundRect(dRect, 8f * u, 8f * u, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * u
                    p.color = Color.argb((le.alpha * 0.45f).toInt(), Color.red(dCol), Color.green(dCol), Color.blue(dCol))
                    c.drawRoundRect(dRect, 8f * u, 8f * u, p)
                    p.style = Paint.Style.FILL
                    tp.color = Color.argb(le.alpha, Color.red(dCol), Color.green(dCol), Color.blue(dCol))
                } else {
                    p.reset(); p.color = Color.argb((le.alpha * 0.88f).toInt(), Color.red(dCol), Color.green(dCol), Color.blue(dCol))
                    c.drawRoundRect(dRect, 6f * u, 6f * u, p)
                    tp.color = Color.argb(le.alpha, 15, 17, 24)
                }
                c.drawText(dTxt, dx + 10f * u, curY - 2f * u, tp)
            }

            // Kursor, Partikel Ledakan Love/Emoji, Hover Tooltip Emoji, Tab & Autocomplete (singkat lalu hilang!)
            if (le.isActive) {
                val blink = 0.72f + 0.28f * sin(tMs * 0.013f)
                if (!isLight) {
                    val glowR = 76f * u
                    p.reset()
                    p.shader = RadialGradient(
                        x + 5f * u, curY - codeFontSize * 0.35f, glowR,
                        if (isWarm) intArrayOf(Color.argb((125 * blink).toInt(), 255, 210, 120), Color.argb((50 * blink).toInt(), 255, 120, 45), Color.TRANSPARENT)
                        else intArrayOf(Color.argb((125 * blink).toInt(), 150, 238, 255), Color.argb((50 * blink).toInt(), 0, 229, 255), Color.TRANSPARENT),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    c.drawCircle(x + 5f * u, curY - codeFontSize * 0.35f, glowR, p)
                    p.shader = null
                }

                // Partikel meledak keluar (love/hati & emoji malu-malu di Pastel Light, spark neon di Dark)
                if (le.typeProg < 0.98f) {
                    val burstEmojis = arrayOf("💗", "❤️", "✨", "😳", "🫣", "💖")
                    for (sp in 0 until 10) {
                        val ang = sec * 5.2f + sp * 0.63f
                        val distP = (14f + (sp % 4) * 16f + (sec * 56f + sp * 13f) % 34f) * u
                        val sx = x + cos(ang) * distP
                        val sy = curY - codeFontSize * 0.35f + sin(ang) * distP * 0.82f
                        if (isLight && sp % 2 == 0) {
                            tp.reset(); tp.isAntiAlias = true; tp.textSize = (14f + (sp % 3) * 3f) * u
                            c.drawText(burstEmojis[(le.lineNum + sp) % burstEmojis.size], sx, sy, tp)
                        } else {
                            val sc = multiColors[(le.lineNum + sp) % multiColors.size]
                            val pr = (3.0f + (sp % 3) * 1.4f) * u
                            p.reset(); p.color = Color.argb(235, Color.red(sc), Color.green(sc), Color.blue(sc))
                            c.drawCircle(sx, sy, pr, p)
                            if (!isLight) {
                                p.color = Color.argb(200, 255, 255, 255)
                                c.drawCircle(sx, sy, pr * 0.42f, p)
                            }
                        }
                    }
                }

                // Kursor ramping
                p.reset()
                p.color = if (isLight) Color.argb((250 * blink).toInt(), 236, 72, 153) else Color.argb((250 * blink).toInt(), 255, 252, 238)
                c.drawRoundRect(
                    RectF(x + 4f * u, curY - codeFontSize * 0.86f, x + 9.5f * u, curY + 4f * u),
                    3f * u, 3f * u, p
                )

                // Event 1: Hover Tooltip Emoji di atas kata (Pastel Light: "(function) kata / 😍 kata")
                if (isLight && le.lineNum % 3 == 1 && le.typeProg in 0.25f..0.55f) {
                    val fade = when {
                        le.typeProg < 0.30f -> (le.typeProg - 0.25f) / 0.05f
                        le.typeProg > 0.48f -> (0.55f - le.typeProg) / 0.07f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val w0 = cleanIdent(le.rawText.trim().split(Regex("\\s+")).firstOrNull() ?: "vibe", "vibe").take(12)
                    val tipEmojis = arrayOf("😍", "😳", "🫣", "🤩", "🥺", "🔥", "💖", "✨")
                    val em = tipEmojis[(le.lineNum + titleSeed) % tipEmojis.size]
                    val tipW = 165f * u
                    val tipH = 54f * u
                    val tipX = max(leftM, min(anchorWordX, w - tipW - 20f * u))
                    val tipY = curY - codeFontSize - tipH - 8f * u
                    val tipRect = RectF(tipX, tipY, tipX + tipW, tipY + tipH)
                    p.reset(); p.color = Color.argb((248 * fade).toInt(), 255, 255, 255)
                    c.drawRoundRect(tipRect, 10f * u, 10f * u, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = Color.argb((220 * fade).toInt(), 236, 72, 153)
                    c.drawRoundRect(tipRect, 10f * u, 10f * u, p)
                    p.style = Paint.Style.FILL
                    tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 12.5f * u
                    tp.color = Color.argb((240 * fade).toInt(), 124, 58, 237)
                    c.drawText("(function) $w0", tipX + 12f * u, tipY + 21f * u, tp)
                    tp.color = Color.argb((250 * fade).toInt(), 30, 41, 59)
                    c.drawText("$em $w0", tipX + 12f * u, tipY + 42f * u, tp)
                }

                // Event 2: Hint tombol [ Tab ] singkat (0.18..0.42) di Dark Mode
                if (!isLight && le.lineNum % 3 == 0 && le.typeProg in 0.18f..0.42f) {
                    val fade = when {
                        le.typeProg < 0.22f -> (le.typeProg - 0.18f) / 0.04f
                        le.typeProg > 0.37f -> (0.42f - le.typeProg) / 0.05f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val tabBox = RectF(anchorWordX, curY + 14f * u, anchorWordX + 60f * u, curY + 40f * u)
                    p.reset(); p.color = Color.argb((225 * fade).toInt(), 22, 25, 38)
                    c.drawRoundRect(tabBox, 7f * u, 7f * u, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f * u; p.color = Color.argb((200 * fade).toInt(), 248, 250, 252)
                    c.drawRoundRect(tabBox, 7f * u, 7f * u, p)
                    p.style = Paint.Style.FILL
                    tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13.5f * u
                    tp.color = Color.argb((250 * fade).toInt(), 248, 250, 252)
                    c.drawText("Tab", tabBox.left + 16f * u, tabBox.top + 18f * u, tp)
                }

                // Event 3: Popup Autocomplete singkat (0.15..0.40) — Putih untuk Pastel Light, Gelap untuk Dark
                if (le.lineNum % 3 == 2 && le.typeProg in 0.15f..0.40f) {
                    val fade = when {
                        le.typeProg < 0.19f -> (le.typeProg - 0.15f) / 0.04f
                        le.typeProg > 0.35f -> (0.40f - le.typeProg) / 0.05f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val ws = le.rawText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                    val s1Txt = cleanIdent(ws.getOrNull(0) ?: "feel", "feel").take(12)
                    val s2Txt = cleanIdent(ws.getOrNull(1) ?: "echo", "echo").take(12)
                    val s3Txt = cleanIdent(ws.getOrNull(2) ?: "sync", "sync").take(12)
                    val popW = 152f * u
                    val popH = 84f * u
                    val popX = max(leftM, min(anchorWordX, w - popW - 20f * u))
                    val popY = curY + 14f * u
                    val popRect = RectF(popX, popY, popX + popW, popY + popH)
                    if (isLight) {
                        p.reset(); p.color = Color.argb((250 * fade).toInt(), 255, 255, 255)
                        c.drawRoundRect(popRect, 10f * u, 10f * u, p)
                        p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * u; p.color = Color.argb((220 * fade).toInt(), 226, 232, 240)
                        c.drawRoundRect(popRect, 10f * u, 10f * u, p)
                        p.style = Paint.Style.FILL
                        p.color = Color.argb((210 * fade).toInt(), 252, 231, 243)
                        c.drawRoundRect(RectF(popX + 4f * u, popY + 4f * u, popX + popW - 4f * u, popY + 29f * u), 6f * u, 6f * u, p)
                        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13.5f * u
                        tp.color = Color.argb((255 * fade).toInt(), 219, 39, 119); c.drawText("◆ $s1Txt", popX + 12f * u, popY + 21f * u, tp)
                        tp.color = Color.argb((255 * fade).toInt(), 124, 58, 237); c.drawText("◆ $s2Txt", popX + 12f * u, popY + 47f * u, tp)
                        tp.color = Color.argb((255 * fade).toInt(), 71, 85, 105); c.drawText("◆ $s3Txt", popX + 12f * u, popY + 72f * u, tp)
                    } else {
                        p.reset(); p.color = Color.argb((235 * fade).toInt(), 16, 18, 28)
                        c.drawRoundRect(popRect, 8f * u, 8f * u, p)
                        p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * u; p.color = Color.argb((165 * fade).toInt(), 255, 215, 0)
                        c.drawRoundRect(popRect, 8f * u, 8f * u, p)
                        p.style = Paint.Style.FILL
                        p.color = Color.argb((85 * fade).toInt(), 255, 215, 0)
                        c.drawRoundRect(RectF(popX + 4f * u, popY + 4f * u, popX + popW - 4f * u, popY + 28f * u), 4f * u, 4f * u, p)
                        tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13.5f * u
                        tp.color = Color.argb((255 * fade).toInt(), 255, 215, 0); c.drawText("ƒ $s1Txt", popX + 12f * u, popY + 21f * u, tp)
                        tp.color = Color.argb((255 * fade).toInt(), 0, 229, 255); c.drawText("□ $s2Txt", popX + 12f * u, popY + 46f * u, tp)
                        tp.color = Color.argb((255 * fade).toInt(), 204, 136, 255); c.drawText("◆ $s3Txt", popX + 12f * u, popY + 71f * u, tp)
                    }
                }
            }
            curY += lineStepY
        }
        c.restore()
        c.restore() // tutup rotasi 3D kamera

        // 6b. Partikel Konfeti Warna-Warni & Emoji Berjatuhan/Berterbangan (khusus tema Pastel Light)
        if (isLight) {
            for (i in 0 until 24) {
                val seed = (i * 53 + 17) % 100
                val fallY = (((i * 29 % 100) * 0.01f + sec * (0.065f + (i % 4) * 0.018f)) % 1.12f - 0.06f) * h
                val swayX = (seed * 0.01f * w) + sin(sec * 2.2f + i) * 26f * u
                val col = multiColors[i % multiColors.size]
                val cw = (6f + (i % 3) * 4f) * u
                val ch = (11f + (i % 4) * 5f) * u
                c.save()
                c.translate(swayX, fallY)
                c.rotate(sec * (55f + (i % 5) * 25f) + i * 37f)
                p.reset(); p.color = Color.argb(215, Color.red(col), Color.green(col), Color.blue(col))
                c.drawRoundRect(RectF(-cw * 0.5f, -ch * 0.5f, cw * 0.5f, ch * 0.5f), 2f * u, 2f * u, p)
                c.restore()
            }
            val floatEmojis = arrayOf("💗", "✨", "💖", "😳", "🎵", "⭐", "💘", "🫣")
            tp.reset(); tp.isAntiAlias = true; tp.textSize = 22f * u
            for (i in 0 until 8) {
                val ex = ((i * 13 + 7) % 92) * 0.01f * w + sin(sec * 1.6f + i * 1.3f) * 18f * u
                val ey = (((i * 41 % 100) * 0.01f - sec * (0.032f + (i % 3) * 0.01f)) % 1.08f + 1.08f) % 1.08f * h - 20f * u
                c.drawText(floatEmojis[i % floatEmojis.size], ex, ey, tp)
            }
        }

        // 7. Penutup Terminal VS Code — SEMUA BARIS DIKETIK SATU PER SATU!
        if (slideEase > 0.01f) {
            val termTop = h - wmReserveH - (termPanelH * slideEase)
            val termBot = h - wmReserveH
            val statusH = 26f * u
            val tLeft = 24f * u

            c.save()
            c.clipRect(0f, termTop, w.toFloat(), termBot)
            p.reset(); p.color = Color.argb((246 * slideEase).toInt(), 10, 11, 17)
            c.drawRect(0f, termTop, w.toFloat(), termBot, p)
            p.color = Color.argb(75, 255, 255, 255); p.strokeWidth = 1.4f * u
            c.drawLine(0f, termTop, w.toFloat(), termTop, p)

            val tTabY = termTop + 25f * u
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13.5f * u
            tp.color = Color.rgb(248, 250, 252)
            c.drawText("TERMINAL", tLeft, tTabY, tp)
            p.reset(); p.color = if (isWarm) Color.rgb(255, 215, 0) else if (isLight) Color.rgb(236, 72, 153) else Color.rgb(0, 229, 255)
            c.drawRect(tLeft, tTabY + 5f * u, tLeft + tp.measureText("TERMINAL"), tTabY + 8f * u, p)

            val logFs = (if (isWide) 17.5f else 16.5f) * u
            val logGap = logFs * 1.48f
            var ly = tTabY + 32f * u
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = logFs

            fun typedSlice(full: String, startMsLocal: Float, durMsLocal: Float): Pair<String, Boolean> {
                if (outroElapsed < startMsLocal) return "" to false
                val pr = ((outroElapsed - startMsLocal) / durMsLocal).coerceIn(0f, 1f)
                val cnt = (full.length * pr).toInt().coerceIn(0, full.length)
                return full.substring(0, cnt) to (pr < 1f)
            }

            fun drawTermCursor(cx: Float, cy: Float) {
                val blink = 0.55f + 0.45f * sin(tMs * 0.016f)
                p.reset(); p.color = Color.argb((245 * blink).toInt(), 74, 222, 128)
                c.drawRoundRect(RectF(cx + 4f * u, cy - logFs * 0.85f, cx + 11f * u, cy + 3f * u), 2f * u, 2f * u, p)
            }

            val prefix = "~/$artistSlug ➜ "
            val cmdFull = "bun run $camelTitle.js"
            val (cmdShown, cmdTyping) = typedSlice(cmdFull, 120f, 520f)
            if (outroElapsed >= 120f) {
                tp.color = Color.rgb(38, 255, 152)
                c.drawText(prefix, tLeft, ly, tp)
                val wp = tp.measureText(prefix)
                tp.color = Color.rgb(248, 250, 252)
                c.drawText(cmdShown, tLeft + wp, ly, tp)
                if (cmdTyping) drawTermCursor(tLeft + wp + tp.measureText(cmdShown), ly)
            }
            ly += logGap

            val (doneShown, doneTyping) = typedSlice("✓ selesai — 0 galat", 680f, 360f)
            if (doneShown.isNotEmpty()) {
                tp.color = Color.rgb(38, 255, 152)
                c.drawText(doneShown, tLeft, ly, tp)
                if (doneTyping) drawTermCursor(tLeft + tp.measureText(doneShown), ly)
            }
            ly += logGap * 1.1f

            val songMeta = "♪ ${m.title.take(26)} — ${m.artist.take(20)}"
            val (metaShown, metaTyping) = typedSlice(songMeta, 1080f, 440f)
            if (metaShown.isNotEmpty()) {
                tp.color = Color.rgb(255, 215, 64)
                c.drawText(metaShown, tLeft, ly, tp)
                if (metaTyping) drawTermCursor(tLeft + tp.measureText(metaShown), ly)
            }
            ly += logGap * 1.15f

            val (vmShown, vmTyping) = typedSlice("Vortex Music", 1560f, 280f)
            if (vmShown.isNotEmpty()) {
                tp.typeface = hand; tp.textSize = (if (isWide) 22f else 23f) * u
                tp.color = Color.rgb(248, 250, 252)
                c.drawText(vmShown, tLeft, ly, tp)
                if (vmTyping) drawTermCursor(tLeft + tp.measureText(vmShown), ly)
            }
            ly += logFs * 1.25f

            val (byShown, byTyping) = typedSlice("by ɪᴋʏ ᴠᴏʀᴛᴇx | 技術者", 1880f, 480f)
            if (byShown.isNotEmpty()) {
                tp.typeface = boldMono; tp.textSize = (if (isWide) 15f else 15.5f) * u
                tp.color = if (isWarm) Color.rgb(255, 215, 0) else if (isLight) Color.rgb(244, 114, 182) else Color.rgb(0, 229, 255)
                c.drawText(byShown, tLeft, ly, tp)
                if (byTyping || outroElapsed >= 1880f) drawTermCursor(tLeft + tp.measureText(byShown), ly)
            }

            val sbTop = termBot - statusH
            p.reset(); p.color = if (isWarm) Color.rgb(217, 165, 32) else if (isLight) Color.rgb(236, 72, 153) else Color.rgb(24, 144, 210)
            c.drawRect(0f, sbTop, w.toFloat(), termBot, p)
            tp.reset(); tp.isAntiAlias = true; tp.typeface = boldMono; tp.textSize = 13f * u
            tp.color = if (isLight) Color.rgb(255, 255, 255) else Color.rgb(12, 14, 20)
            c.drawText("⎇ utama      0 galat  0 peringatan", tLeft, sbTop + statusH * 0.68f, tp)
            c.restore()
        }

        // 8. Watermark pill bawah besar: [Logo] Vortex Music
        val wmY = h - wmReserveH * 0.50f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = hand; tp.textSize = (if (isWide) 28f else 30f) * u
        tp.color = Color.argb(248, 248, 250, 252)
        val wmText = m.watermark.ifBlank { "Vortex Music" }
        val textW = tp.measureText(wmText)
        val iconSize = (if (isWide) 34f else 36f) * u
        val gap = 12f * u
        val padX = 22f * u
        val padY = 11f * u
        val pillW = (if (logo != null) iconSize + gap else 0f) + textW + padX * 2f
        val pillH = iconSize + padY * 2f
        val pillRect = RectF((w - pillW) / 2f, wmY - pillH / 2f, (w + pillW) / 2f, wmY + pillH / 2f)

        p.reset(); p.color = Color.argb(185, 16, 18, 28)
        c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * u; p.color = Color.argb(110, 255, 255, 255)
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


private object TypingAudioMixer {
    fun mix(ctx: Context, srcAudio: File, startMs: Long, durMs: Long, lyrics: List<Pair<Long, String>>): File? {
        val outFile = File(ctx.cacheDir, "vortex_code_mix_${System.currentTimeMillis()}.m4a")
        val ex = MediaExtractor()
        var dec: MediaCodec? = null
        var enc: MediaCodec? = null
        var mux: MediaMuxer? = null
        return try {
            val clickMs = ArrayList<Long>()
            val realLyrics = lyrics.filter { (_, txt) ->
                val clean = txt.trim()
                clean.isNotEmpty() && clean.any { it.isLetterOrDigit() } && !clean.equals("instrumental", ignoreCase = true)
            }
            for (i in realLyrics.indices) {
                val (lineMs, text) = realLyrics[i]
                if (lineMs > startMs + durMs) break
                val nextMs = realLyrics.getOrNull(i + 1)?.first ?: (lineMs + 3200L)
                val lineDur = (nextMs - lineMs).coerceIn(550L, 4200L)
                val typeDur = (lineDur * 0.62f).toLong().coerceIn(380L, 2600L)
                val visualLineStart = lineMs - 120L
                val typeEndMs = visualLineStart + typeDur
                if (typeEndMs <= startMs) continue

                val steps = (text.length + 6).coerceIn(5, 36)
                val stepF = max(52f, typeDur.toFloat() / steps.toFloat())
                var kStep = 0
                while (true) {
                    val absT = visualLineStart + (kStep * stepF).toLong()
                    if (absT >= typeEndMs) break
                    val relT = absT - startMs
                    if (relT in 0L until durMs) clickMs.add(relT)
                    kStep++
                }
            }
            // Tambah suara ketikan jelas untuk animasi ketik Penutup Terminal di 2.6 detik terakhir
            val outroDurMs = min(2600L, (durMs * 0.22f).toLong()).coerceAtLeast(1600L)
            val outroStartRel = (durMs - outroDurMs).coerceAtLeast(0L)
            var ot = outroStartRel + 120L
            while (ot < durMs - 140L) {
                clickMs.add(ot)
                ot += 68L
            }
            clickMs.sort()
            if (clickMs.isEmpty()) return null

            ex.setDataSource(srcAudio.absolutePath)
            var aIdx = -1; var fmt: MediaFormat? = null
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true) { aIdx = i; fmt = f; break }
            }
            if (aIdx < 0 || fmt == null) return null
            ex.selectTrack(aIdx)
            val mime = fmt.getString(MediaFormat.KEY_MIME)!!
            var sr = if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            var ch = if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 2

            val clickLen = (sr * 0.018f).toInt().coerceAtLeast(128)
            val clickWave = FloatArray(clickLen)
            var rng = 987654321
            for (k in 0 until clickLen) {
                rng = rng * 1103515245 + 12345
                val noise = ((rng ushr 16) and 0x7FFF) / 16384f - 1f
                val env = exp(-k / (sr * 0.0032f)).toFloat()
                val thock = sin(2.0 * PI * 320.0 * k / sr).toFloat() * exp(-k / (sr * 0.0045f)).toFloat()
                clickWave[k] = (noise * 0.42f + thock * 0.58f) * env * 0.32f
            }

            dec = MediaCodec.createDecoderByType(mime).also { it.configure(fmt, null, null, 0); it.start() }
            mux = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var track = -1; var muxStarted = false
            val dInfo = MediaCodec.BufferInfo(); val eInfo = MediaCodec.BufferInfo()
            var inDone = false; var decDone = false; var encEos = false
            var framesFed = 0L; var clickPtr = 0

            fun ensureEnc() {
                if (enc != null) return
                val ef = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sr, ch).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 256 * 1024)
                }
                enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also {
                    it.configure(ef, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); it.start()
                }
            }

            fun drainEnc(): Boolean {
                val e = enc ?: return false
                while (true) {
                    val i = e.dequeueOutputBuffer(eInfo, 0)
                    when {
                        i == MediaCodec.INFO_TRY_AGAIN_LATER -> return false
                        i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxStarted) { track = mux.addTrack(e.outputFormat); mux.start(); muxStarted = true }
                        }
                        i >= 0 -> {
                            val ob = e.getOutputBuffer(i)!!
                            if (eInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) eInfo.size = 0
                            if (eInfo.size > 0 && muxStarted) {
                                ob.position(eInfo.offset); ob.limit(eInfo.offset + eInfo.size)
                                mux.writeSampleData(track, ob, eInfo)
                            }
                            e.releaseOutputBuffer(i, false)
                            if (eInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                        }
                    }
                }
            }

            var guard = 0
            while (guard++ < 3_000_000) {
                if (!inDone) {
                    val ii = dec.dequeueInputBuffer(5000)
                    if (ii >= 0) {
                        val ib = dec.getInputBuffer(ii)!!
                        val n = ex.readSampleData(ib, 0)
                        if (n < 0) {
                            dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true
                        } else {
                            dec.queueInputBuffer(ii, 0, n, ex.sampleTime, 0); ex.advance()
                        }
                    }
                }
                if (!decDone) {
                    val oi = dec.dequeueOutputBuffer(dInfo, 5000)
                    if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val of = dec.outputFormat
                        if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        ensureEnc()
                    } else if (oi >= 0) {
                        ensureEnc()
                        val ob = dec.getOutputBuffer(oi)!!
                        val bytes = ByteArray(dInfo.size)
                        ob.position(dInfo.offset); ob.get(bytes)
                        dec.releaseOutputBuffer(oi, false)

                        val totalFrames = bytes.size / (2 * ch)
                        while (clickPtr < clickMs.size && (clickMs[clickPtr] * sr / 1000L) + clickLen < framesFed) clickPtr++
                        var cp = clickPtr
                        while (cp < clickMs.size) {
                            val cStartFrame = clickMs[cp] * sr / 1000L
                            if (cStartFrame >= framesFed + totalFrames) break
                            val fFrom = max(0L, cStartFrame - framesFed).toInt()
                            val fTo = min(totalFrames.toLong(), cStartFrame + clickLen - framesFed).toInt()
                            for (f in fFrom until fTo) {
                                val k = (framesFed + f - cStartFrame).toInt()
                                val add = (clickWave[k] * 32767f).toInt()
                                for (cIdx in 0 until ch) {
                                    val bOff = (f * ch + cIdx) * 2
                                    val sLo = bytes[bOff].toInt() and 0xFF
                                    val sHi = bytes[bOff + 1].toInt() shl 8
                                    val orig = (sLo or sHi).toShort().toInt()
                                    val mixed = ((orig * 0.72f).toInt() + add).coerceIn(-32768, 32767)
                                    bytes[bOff] = (mixed and 0xFF).toByte()
                                    bytes[bOff + 1] = ((mixed ushr 8) and 0xFF).toByte()
                                }
                            }
                            cp++
                        }

                        var off = 0
                        while (off < bytes.size) {
                            val ei = enc!!.dequeueInputBuffer(10_000)
                            if (ei >= 0) {
                                val eb = enc!!.getInputBuffer(ei)!!; eb.clear()
                                val take = min(eb.remaining(), bytes.size - off)
                                eb.put(bytes, off, take)
                                val pts = framesFed * 1_000_000L / sr
                                enc!!.queueInputBuffer(ei, 0, take, pts, 0)
                                framesFed += take / (2 * ch)
                                off += take
                            }
                            drainEnc()
                        }
                        if (dInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) decDone = true
                    }
                }
                if (decDone && !encEos) {
                    ensureEnc()
                    val ei = enc!!.dequeueInputBuffer(10_000)
                    if (ei >= 0) {
                        enc!!.queueInputBuffer(ei, 0, 0, framesFed * 1_000_000L / sr, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        encEos = true
                    }
                }
                if (drainEnc()) break
            }
            if (muxStarted && outFile.exists() && outFile.length() > 0) outFile else null
        } catch (_: Throwable) {
            runCatching { outFile.delete() }
            null
        } finally {
            runCatching { ex.release() }
            runCatching { dec?.stop() }; runCatching { dec?.release() }
            runCatching { enc?.stop() }; runCatching { enc?.release() }
            runCatching { mux?.stop() }; runCatching { mux?.release() }
        }
    }
}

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

        var mixedAudio: File? = audioFile
        if (audioFile != null && params.style == MotionStyle.CODE && params.keySound) {
            val mixed = TypingAudioMixer.mix(ctx, audioFile, startMs, durMs, params.lyrics)
            if (mixed != null) mixedAudio = mixed
        }

        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var aEx: MediaExtractor? = null; var aTrack = -1
        var vTrack = -1; var started = false; var vWritten = 0
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
            if (mixedAudio != null) {
                aEx = MediaExtractor().apply { setDataSource(mixedAudio.absolutePath) }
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
