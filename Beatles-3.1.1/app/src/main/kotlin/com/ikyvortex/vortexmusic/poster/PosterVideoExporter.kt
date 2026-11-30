package com.ikyvortex.vortexmusic.poster

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Random
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

object PosterVideoExporter {

    suspend fun export(
        context: Context,
        poster: Bitmap,
        durationMs: Long = 6000L,
        fps: Int = 30,
    ): Boolean = withContext(Dispatchers.IO) {
        val ratio = poster.width.toFloat() / max(1, poster.height).toFloat()
        val rawW = 720
        val rawH = (rawW / ratio).toInt().coerceIn(480, 1280)
        val width = (rawW / 16) * 16
        val height = (rawH / 16) * 16

        val tmpFile = File(context.cacheDir, "vortex_poster_${System.currentTimeMillis()}.mp4")
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 4_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec = enc
            enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = enc.createInputSurface()
            enc.start()

            val mux = MediaMuxer(tmpFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = mux
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()

            fun drain(endOfStream: Boolean) {
                if (endOfStream) enc.signalEndOfInputStream()
                while (true) {
                    val outIdx = enc.dequeueOutputBuffer(bufferInfo, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            trackIndex = mux.addTrack(enc.outputFormat)
                            mux.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encoded = enc.getOutputBuffer(outIdx)
                            if (encoded != null && bufferInfo.size > 0 && muxerStarted) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                mux.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                            enc.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val totalFrames = ((durationMs / 1000.0) * fps).toInt().coerceAtLeast(30)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rnd = Random(42)
            val sparks = List(18) {
                floatArrayOf(rnd.nextFloat() * width, rnd.nextFloat() * height, rnd.nextFloat() * 6.28f, 3f + rnd.nextFloat() * 5f)
            }

            for (frame in 0 until totalFrames) {
                val tSec = frame.toFloat() / fps.toFloat()
                val wave = sin(tSec * 2.0 * PI / 3.0).toFloat()
                val pulse = (0.5f + 0.5f * sin(tSec * 2.0 * PI / 2.0).toFloat())

                val canvas: Canvas = inputSurface.lockHardwareCanvas()
                try {
                    // 1. Latar gelap sedikit zoom
                    canvas.drawColor(Color.BLACK)
                    val bgRect = RectF(-width * 0.06f, -height * 0.06f, width * 1.06f, height * 1.06f)
                    bmpPaint.alpha = 110
                    canvas.drawBitmap(poster, null, bgRect, bmpPaint)
                    bmpPaint.alpha = 255

                    // 2. Cahaya bersinar (glow) di belakang poster
                    val gx = width * (0.5f + 0.12f * wave)
                    val gy = height * 0.5f
                    glowPaint.shader = RadialGradient(
                        gx, gy, width * 0.65f,
                        Color.argb((75 + 65 * pulse).toInt(), 160, 210, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
                    glowPaint.shader = null

                    // 3. Poster melayang naik-turun
                    val dy = wave * (height * 0.016f)
                    val scale = 0.94f + 0.014f * pulse
                    val cw = width * scale
                    val ch = height * scale
                    val left = (width - cw) / 2f
                    val top = (height - ch) / 2f + dy
                    canvas.drawBitmap(poster, null, RectF(left, top, left + cw, top + ch), bmpPaint)

                    // 4. Kilau bintang halus
                    for (sp in sparks) {
                        val alpha = (0.35f + 0.65f * sin(tSec * 3.0 + sp[2]).toFloat()).coerceIn(0f, 1f)
                        sparkPaint.color = Color.argb((alpha * 220).toInt(), 255, 255, 255)
                        canvas.drawCircle(sp[0], sp[1] + wave * 6f, sp[3] * (0.6f + 0.5f * alpha), sparkPaint)
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drain(false)
            }

            drain(true)
            enc.stop(); enc.release(); codec = null
            if (muxerStarted) mux.stop()
            mux.release(); muxer = null

            // Simpan ke Galeri (Movies/VortexMusic)
            val name = "VortexPoster_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/VortexMusic")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                tmpFile.inputStream().use { inp -> inp.copyTo(out) }
            } ?: return@withContext false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { codec?.release() }
            runCatching { muxer?.release() }
            runCatching { tmpFile.delete() }
        }
    }
}
