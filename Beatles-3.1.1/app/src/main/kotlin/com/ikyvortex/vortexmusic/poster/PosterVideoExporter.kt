package com.ikyvortex.vortexmusic.poster

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

object PosterVideoState {
    var timeSec by mutableStateOf<Float?>(null)
}

object PosterVideoExporter {

    private fun drawStar(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path()
        val inner = r * 0.28f
        path.moveTo(cx, cy - r)
        path.lineTo(cx + inner, cy - inner)
        path.lineTo(cx + r, cy)
        path.lineTo(cx + inner, cy + inner)
        path.lineTo(cx, cy + r)
        path.lineTo(cx - inner, cy + inner)
        path.lineTo(cx - r, cy)
        path.lineTo(cx - inner, cy - inner)
        path.close()
        c.drawPath(path, p)
    }

    suspend fun exportFrames(
        context: Context,
        durationSec: Float = 8f,
        fps: Int = 24,
        captureFrame: suspend (timeSec: Float) -> Bitmap?,
    ): Boolean {
        val first = captureFrame(0f) ?: return false
        val ratio = first.width.toFloat() / max(1, first.height).toFloat()
        val rawW = 1080
        val rawH = (rawW / ratio).toInt().coerceIn(720, 1920)
        val width = (rawW / 16) * 16
        val height = (rawH / 16) * 16
        val totalFrames = (durationSec * fps).toInt().coerceAtLeast(24)
        val frameDurUs = 1_000_000L / fps

        val tmpFile = File(context.cacheDir, "vortex_poster_${System.currentTimeMillis()}.mp4")
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        return try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 10_000_000)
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
            var outFrameIndex = 0L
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
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    bufferInfo.presentationTimeUs = outFrameIndex * frameDurUs
                                    outFrameIndex++
                                }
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

            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val fxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val dstRect = RectF(0f, 0f, width.toFloat(), height.toFloat())

            // Posisi bintang pojok + sekitar atas karakter
            val stars = listOf(
                floatArrayOf(0.11f, 0.10f, 26f, 0.0f),
                floatArrayOf(0.89f, 0.12f, 24f, 1.3f),
                floatArrayOf(0.14f, 0.86f, 22f, 2.5f),
                floatArrayOf(0.87f, 0.84f, 26f, 3.8f),
                floatArrayOf(0.50f, 0.18f, 20f, 0.7f),
                floatArrayOf(0.42f, 0.22f, 14f, 2.1f),
                floatArrayOf(0.58f, 0.22f, 14f, 4.4f),
            )

            for (frame in 0 until totalFrames) {
                val tSec = frame.toFloat() / fps.toFloat()
                val bmp = if (frame == 0) first else (captureFrame(tSec) ?: first)
                withContext(Dispatchers.IO) {
                    val canvas: Canvas = inputSurface.lockHardwareCanvas()
                    try {
                        canvas.drawColor(Color.BLACK)
                        canvas.drawBitmap(bmp, null, dstRect, bmpPaint)

                        // 1. Halo cahaya lembut di atas karakter
                        val haloPulse = (0.55f + 0.45f * sin(tSec * 2.0 * PI / 2.5).toFloat())
                        val hx = width * 0.50f
                        val hy = height * 0.21f
                        fxPaint.shader = RadialGradient(
                            hx, hy, width * 0.26f,
                            Color.argb((85 * haloPulse).toInt(), 255, 250, 225),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP,
                        )
                        canvas.drawCircle(hx, hy, width * 0.26f, fxPaint)

                        // 2. Kilatan cahaya (shimmer sweep) lewat diagonal tiap 4 detik
                        val sweep = ((tSec % 4f) / 4f) * 2.2f - 0.6f
                        val sx = width * sweep
                        fxPaint.shader = LinearGradient(
                            sx - width * 0.22f, 0f, sx + width * 0.22f, height * 0.45f,
                            intArrayOf(Color.TRANSPARENT, Color.argb(68, 255, 255, 255), Color.TRANSPARENT),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                        canvas.drawRect(dstRect, fxPaint)
                        fxPaint.shader = null

                        // 3. Stiker bintang kelap-kelip di pojok & atas kepala karakter
                        for (st in stars) {
                            val pulse = (0.35f + 0.65f * sin(tSec * 3.2 + st[3]).toFloat()).coerceIn(0f, 1f)
                            val cx = width * st[0]
                            val cy = height * st[1] + sin(tSec * 2.0 + st[3]).toFloat() * 8f
                            val rad = st[2] * (0.72f + 0.45f * pulse)
                            starPaint.color = Color.argb((pulse * 235).toInt(), 255, 252, 235)
                            drawStar(canvas, cx, cy, rad, starPaint)
                        }
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drain(false)
                }
            }

            withContext(Dispatchers.IO) {
                drain(true)
                enc.stop(); enc.release(); codec = null
                if (muxerStarted) mux.stop()
                mux.release(); muxer = null

                val name = "VortexPoster_HD_${System.currentTimeMillis()}.mp4"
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
            }
        } catch (_: Exception) {
            false
        } finally {
            runCatching { codec?.release() }
            runCatching { muxer?.release() }
            runCatching { tmpFile.delete() }
        }
    }
}
