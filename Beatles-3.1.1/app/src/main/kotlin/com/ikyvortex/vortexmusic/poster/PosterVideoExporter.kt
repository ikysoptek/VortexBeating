package com.ikyvortex.vortexmusic.poster

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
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
import kotlin.math.max

object PosterVideoState {
    var timeSec by mutableStateOf<Float?>(null)
}

object PosterVideoExporter {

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
                setInteger(MediaFormat.KEY_BIT_RATE, 12_000_000)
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
            val dstRect = RectF(0f, 0f, width.toFloat(), height.toFloat())

            for (frame in 0 until totalFrames) {
                val tSec = frame.toFloat() / fps.toFloat()
                val bmp = if (frame == 0) first else (captureFrame(tSec) ?: first)
                withContext(Dispatchers.IO) {
                    val canvas: Canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawColor(Color.BLACK)
                        canvas.drawBitmap(bmp, null, dstRect, bmpPaint)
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
