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
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class MotionStyle(val label: String) { GLASS("Kaca"), PASTEL("Pastel Notebook") }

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
    var lyrics: List<Pair<Long, String>> = emptyList(),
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
        prepare(w, h, a, m.blur)
        val u = w / 720f
        val soft = m.style == MotionStyle.PASTEL
        val prog = (tMs / durMs).coerceIn(0f, 1f)
        val beatPhase = ((tMs / 60000f) * m.bpm) % 1f
        val pulse = exp(-beatPhase * 5f)

        // ---------- latar ----------
        if (soft) paper(c, w, h, u) else {
            c.drawColor(Color.rgb(14, 14, 18))
            bg?.let {
                c.save(); val z = 1f + 0.07f * prog; c.scale(z, z, w / 2f, h / 2f); c.drawBitmap(it, 0f, 0f, null); c.restore()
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
        val sc = 1f + 0.012f * pulse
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
        for (i in 0 until 14) {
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
        ex.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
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
            } else transcode(ex, fmt, mime, mux, startUs, endUs)
            mux.stop()
        } finally { runCatching { mux.release() }; ex.release() }
        out
    }

    private fun transcode(ex: MediaExtractor, fmt: MediaFormat, mime: String, mux: MediaMuxer, startUs: Long, endUs: Long) {
        val sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); val ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val dec = MediaCodec.createDecoderByType(mime); dec.configure(fmt, null, null, 0); dec.start()
        val ef = MediaFormat.createAudioFormat(AAC, sr, ch).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
        }
        val enc = MediaCodec.createEncoderByType(AAC); enc.configure(ef, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
        val dInfo = MediaCodec.BufferInfo(); val eInfo = MediaCodec.BufferInfo()
        var inputDone = false; var decDone = false; var encDone = false; var eosSent = false
        var pcm: ByteArray? = null; var pcmOff = 0; var pcmPts = 0L
        var track = -1; var started = false
        try {
            while (!encDone) {
                if (!inputDone) {
                    val ii = dec.dequeueInputBuffer(0)
                    if (ii >= 0) {
                        val b = dec.getInputBuffer(ii)!!
                        val n = ex.readSampleData(b, 0); val st = ex.sampleTime
                        if (n < 0 || st > endUs) { dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true }
                        else { dec.queueInputBuffer(ii, 0, n, st, 0); ex.advance() }
                    }
                }
                if (!decDone && pcm == null) {
                    val oi = dec.dequeueOutputBuffer(dInfo, 0)
                    if (oi >= 0) {
                        val ob = dec.getOutputBuffer(oi)!!
                        if (dInfo.size > 0) { pcm = ByteArray(dInfo.size).also { ob.position(dInfo.offset); ob.get(it) }; pcmOff = 0; pcmPts = dInfo.presentationTimeUs - startUs }
                        if (dInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) decDone = true
                        dec.releaseOutputBuffer(oi, false)
                    }
                }
                if (pcm != null || (decDone && !eosSent)) {
                    val ei = enc.dequeueInputBuffer(0)
                    if (ei >= 0) {
                        val eb = enc.getInputBuffer(ei)!!; eb.clear()
                        val cur = pcm
                        if (cur != null) {
                            val n = min(eb.remaining(), cur.size - pcmOff)
                            eb.put(cur, pcmOff, n)
                            val pts = (pcmPts + pcmOff * 1_000_000L / (sr.toLong() * ch * 2)).coerceAtLeast(0)
                            enc.queueInputBuffer(ei, 0, n, pts, 0)
                            pcmOff += n; if (pcmOff >= cur.size) { pcm = null; pcmOff = 0 }
                        } else { enc.queueInputBuffer(ei, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); eosSent = true }
                    }
                }
                val eo = enc.dequeueOutputBuffer(eInfo, 0)
                if (eo == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { track = mux.addTrack(enc.outputFormat); mux.start(); started = true }
                else if (eo >= 0) {
                    val b = enc.getOutputBuffer(eo)!!
                    if (eInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) eInfo.size = 0
                    if (eInfo.size > 0 && started) { b.position(eInfo.offset); b.limit(eInfo.offset + eInfo.size); mux.writeSampleData(track, b, eInfo) }
                    enc.releaseOutputBuffer(eo, false)
                    if (eInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) encDone = true
                }
            }
        } finally { runCatching { dec.stop() }; runCatching { dec.release() }; runCatching { enc.stop() }; runCatching { enc.release() } }
    }
}

// ---------------------------------------------------------------------------------------------
// Exporter video
// ---------------------------------------------------------------------------------------------

object MotionExporter {
    suspend fun export(
        ctx: Context, painter: MotionPainter, assets: MotionAssets, params: MotionParams,
        audioUri: Uri?, startMs: Long, durMs: Long, totalMs: Long,
        w: Int = 720, h: Int = 1280, fps: Int = 30, onProgress: (Float) -> Unit,
    ): Uri = withContext(Dispatchers.Default) {
        var audioFile: File? = null
        if (audioUri != null) audioFile = runCatching { AudioSegment.prepare(ctx, audioUri, startMs, durMs) }.getOrNull()

        val tmp = File(ctx.cacheDir, "vmc_motion_${System.currentTimeMillis()}.mp4")
        val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 6_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = enc.createInputSurface()
        enc.start()
        val muxer = MediaMuxer(tmp.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        var aEx: MediaExtractor? = null; var aTrack = -1
        if (audioFile != null) {
            aEx = MediaExtractor().apply { setDataSource(audioFile.absolutePath) }
            for (i in 0 until aEx.trackCount) {
                val f = aEx.getTrackFormat(i)
                if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { aEx.selectTrack(i); aTrack = muxer.addTrack(f); break }
            }
        }

        var vTrack = -1; var started = false; var outCount = 0L
        val info = MediaCodec.BufferInfo()
        fun drain(eos: Boolean) {
            if (eos) enc.signalEndOfInputStream()
            while (true) {
                val i = enc.dequeueOutputBuffer(info, 10_000)
                if (i == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!eos) return else continue }
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { vTrack = muxer.addTrack(enc.outputFormat); muxer.start(); started = true; continue }
                if (i < 0) continue
                val buf = enc.getOutputBuffer(i)!!
                if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                if (info.size > 0 && started) {
                    buf.position(info.offset); buf.limit(info.offset + info.size)
                    info.presentationTimeUs = outCount * 1_000_000L / fps   // timestamp tetap (Surface+Canvas memakai jam dinding)
                    outCount++
                    muxer.writeSampleData(vTrack, buf, info)
                }
                enc.releaseOutputBuffer(i, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
            }
        }

        try {
            val frames = (durMs * fps / 1000).toInt()
            val frameBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val softCanvas = Canvas(frameBmp)
            val blitPaint = Paint(Paint.FILTER_BITMAP_FLAG)
            try {
                for (f in 0 until frames) {
                    softCanvas.drawColor(Color.BLACK, android.graphics.PorterDuff.Mode.CLEAR)
                    painter.draw(softCanvas, w, h, f * 1000f / fps, durMs, startMs, totalMs, assets, params)
                    val canvas = surface.lockCanvas(null)
                    try {
                        canvas.drawBitmap(frameBmp, 0f, 0f, blitPaint)
                    } finally {
                        surface.unlockCanvasAndPost(canvas)
                    }
                    drain(false)
                    onProgress(f.toFloat() / frames)
                }
            } finally {
                frameBmp.recycle()
            }
            drain(true)
            if (aEx != null && aTrack >= 0 && started) {
                val buf = ByteBuffer.allocate(512 * 1024); val ai = MediaCodec.BufferInfo()
                while (true) {
                    val n = aEx.readSampleData(buf, 0); if (n < 0) break
                    ai.set(0, n, aEx.sampleTime.coerceAtLeast(0), if (aEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                    muxer.writeSampleData(aTrack, buf, ai); aEx.advance()
                }
            }
            if (started) muxer.stop()
        } finally {
            runCatching { enc.stop() }; runCatching { enc.release() }; runCatching { surface.release() }
            runCatching { muxer.release() }; runCatching { aEx?.release() }
            audioFile?.delete()
        }
        onProgress(1f)
        saveToGallery(ctx, tmp).also { tmp.delete() }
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
