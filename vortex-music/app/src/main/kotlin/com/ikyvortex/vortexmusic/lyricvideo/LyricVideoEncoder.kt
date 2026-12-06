/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.lyricvideo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.ikyvortex.vortexmusic.constants.VideoLyricsCardStyle
import com.ikyvortex.vortexmusic.constants.VideoLyricsEffectStyle
import com.ikyvortex.vortexmusic.lyrics.LyricsEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext

/**
 * High-performance on-device video encoder for VortexMusic Lyric Videos.
 * Encodes 1280x720 H.264 video using format-agnostic YUV via Image API and
 * muxes the original local audio into a finalized MP4 file using Mp4ContainerWriter.
 */
object LyricVideoEncoder {

    private const val TAG = "LyricVideoEncoder"
    private const val MIME_TYPE_VIDEO = MediaFormat.MIMETYPE_VIDEO_AVC // video/avc
    private const val VIDEO_WIDTH = 1280
    private const val VIDEO_HEIGHT = 720
    private const val VIDEO_FPS = 30
    private const val VIDEO_BITRATE = 14_000_000 // 14 Mbps HD: super tajam + HD Enhancer
    private const val I_FRAME_INTERVAL = 1 // Keyframe every second
    private const val TIMEOUT_US = 10_000L

    data class EncodeConfig(
        val audioFile: File,
        val outputFile: File,
        val coverBitmap: Bitmap?,
        val lyrics: List<LyricsEntry>?,
        val songTitle: String,
        val songArtist: String,
        val startTimeMs: Long,
        val durationMs: Long,
        val amplitudes: FloatArray,
        val caseBitmap: Bitmap? = null,
        val cardStyle: VideoLyricsCardStyle = VideoLyricsCardStyle.KASET,
        val effectStyle: VideoLyricsEffectStyle = VideoLyricsEffectStyle.KINETIC_SHAKE,
        val lyricsScale: Float = 1.0f,
        val lyricsOffsetX: Float = 0f,
        val lyricsOffsetY: Float = 0f,
        val cardScale: Float = 1.0f,
        val cardOffsetX: Float = 0f,
        val cardOffsetY: Float = 0f,
        val cardAlpha: Float = 1.0f,
        val lyricsSpacingScale: Float = 1.0f,
        val showUpcomingLyrics: Boolean = true,
        val hideInactiveLyrics: Boolean = false,
        val lyricsRotation: Float = 0f,
        val cardRotation: Float = 0f,
        val jedagJedugEnabled: Boolean = false,
        val snowEnabled: Boolean = false,
        val waveAmplitudeScale: Float = 1.0f,
        val waveSpeedScale: Float = 1.0f,
        val audioSpeed: Float = 1.0f
    )

    /**
     * Executes the end-to-end rendering and encoding process.
     */
    suspend fun encodeLyricVideo(
        config: EncodeConfig,
        onProgress: (stage: String, progress: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.Default) {
        var muxerRef: MediaMuxer? = null
        var audioRef: AudioFeeder? = null
        if (config.outputFile.exists()) config.outputFile.delete()
        val muxer = MediaMuxer(config.outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        muxerRef = muxer
        val audio = AudioFeeder.open(config.audioFile, config.startTimeMs, config.durationMs, muxer)
        audioRef = audio
        var videoTrack = -1
        var muxStarted = false

        try {
            val totalFrames = maxOf(1, ((config.durationMs / 1000.0) * VIDEO_FPS).toInt())
            val frameDurationUs = 1_000_000L / VIDEO_FPS

            // Setup Video Encoder
            val videoFormat = MediaFormat.createVideoFormat(MIME_TYPE_VIDEO, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
            }

            val encoder = runCatching {
                val enc = MediaCodec.createEncoderByType(MIME_TYPE_VIDEO)
                try {
                    enc.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                    enc.start()
                    enc
                } catch (e: Exception) {
                    try { enc.release() } catch (_: Exception) {}
                    throw e
                }
            }.getOrThrow()

            var frameBitmap: Bitmap? = null

            try {
                val artistHandle = if (config.songArtist.isNotBlank()) {
                    val clean = config.songArtist.trim()
                    if (clean.startsWith("@")) clean else "@$clean"
                } else {
                    "@Vortex"
                }

                val renderer = LyricVideoRenderer(
                    width = VIDEO_WIDTH,
                    height = VIDEO_HEIGHT,
                    caseBitmap = config.caseBitmap,
                    brandText = "@VortexMusic",
                    artistHandle = artistHandle,
                    cardStyle = config.cardStyle,
                    effectStyle = config.effectStyle,
                    clipStartTimeMs = config.startTimeMs,
                    lyricsScale = config.lyricsScale,
                    lyricsOffsetX = config.lyricsOffsetX,
                    lyricsOffsetY = config.lyricsOffsetY,
                    cardScale = config.cardScale,
                    cardOffsetX = config.cardOffsetX,
                    cardOffsetY = config.cardOffsetY,
                    cardAlpha = config.cardAlpha,
                    lyricsSpacingScale = config.lyricsSpacingScale,
                    showUpcomingLyrics = config.showUpcomingLyrics,
                    hideInactiveLyrics = config.hideInactiveLyrics,
                    lyricsRotation = config.lyricsRotation,
                    cardRotation = config.cardRotation,
                    jedagJedugEnabled = config.jedagJedugEnabled,
                    snowEnabled = config.snowEnabled,
                    waveAmplitudeScale = config.waveAmplitudeScale,
                    waveSpeedScale = config.waveSpeedScale
                ).apply {
                    setCoverBitmap(config.coverBitmap)
                }

                val localBitmap = Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888)
                frameBitmap = localBitmap
                val frameCanvas = Canvas(localBitmap)
                val argbPixels = IntArray(VIDEO_WIDTH * VIDEO_HEIGHT)
            val tmpPixels = IntArray(VIDEO_WIDTH * VIDEO_HEIGHT)

                var encoderOutputFormat: MediaFormat? = null
                var videoSamplesWritten = 0

                val bufferInfo = MediaCodec.BufferInfo()
                var currentFrame = 0
                var isInputEOS = false
                var isOutputEOS = false
                var lastActivityNs = System.nanoTime()
                var lastReportedPercent = -1

                Timber.tag(TAG).d("Starting video encode loop for $totalFrames frames")

                while (!isOutputEOS && coroutineContext.isActive) {
                    if (System.nanoTime() - lastActivityNs > 30_000_000_000L) {
                        error("Encoder video tidak merespons...")
                    }

                    // Feed input frames
                    if (!isInputEOS) {
                        val inputBufferIndex = encoder.dequeueInputBuffer(TIMEOUT_US)
                        if (inputBufferIndex >= 0) {
                            lastActivityNs = System.nanoTime()
                            if (currentFrame >= totalFrames) {
                                encoder.queueInputBuffer(
                                    inputBufferIndex,
                                    0,
                                    0,
                                    currentFrame * frameDurationUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                isInputEOS = true
                            } else {
                                val presentationTimeUs = currentFrame * frameDurationUs
                                val elapsedVideoMs = currentFrame * 1000L / VIDEO_FPS
                                val frameTimeMs = config.startTimeMs + (elapsedVideoMs.toDouble() * config.audioSpeed.toDouble()).toLong()

                                // Lookup amplitude for this frame within the clipped audio segment
                                val amplitude = config.amplitudes.getOrElse(currentFrame) { 0.25f }

                                // Render frame to Bitmap
                                renderer.renderFrame(
                                    frameCanvas,
                                    frameTimeMs,
                                    amplitude,
                                    config.lyrics,
                                    config.songTitle,
                                    config.songArtist
                                )

                                // Copy Bitmap to Image YUV or InputBuffer NV12
                                val inputImage = try { encoder.getInputImage(inputBufferIndex) } catch (e: Exception) { null }
                                localBitmap.getPixels(argbPixels, 0, VIDEO_WIDTH, 0, 0, VIDEO_WIDTH, VIDEO_HEIGHT)
                                com.ikyvortex.vortexmusic.tools.MotionExporter.enhanceHdPublic(argbPixels, tmpPixels, VIDEO_WIDTH, VIDEO_HEIGHT)
                                if (inputImage != null) {
                                    try {
                                        copyArgbToImageYuv(argbPixels, inputImage, VIDEO_WIDTH, VIDEO_HEIGHT)
                                    } finally {
                                        try { inputImage.close() } catch (_: Exception) {}
                                    }
                                } else {
                                    val inputBuffer = encoder.getInputBuffer(inputBufferIndex)
                                    if (inputBuffer != null) {
                                        copyArgbToNv12(argbPixels, inputBuffer, VIDEO_WIDTH, VIDEO_HEIGHT)
                                    }
                                }

                                val frameBytesSize = (VIDEO_WIDTH * VIDEO_HEIGHT * 3) / 2
                                encoder.queueInputBuffer(
                                    inputBufferIndex,
                                    0,
                                    frameBytesSize,
                                    presentationTimeUs,
                                    0
                                )

                                currentFrame++
                                val encodeProgress = (currentFrame.toFloat() / totalFrames).coerceIn(0f, 1f)
                                val currentPercent = (encodeProgress * 100).toInt()
                                if (currentPercent != lastReportedPercent) {
                                    lastReportedPercent = currentPercent
                                    onProgress("Merender video lirik ($currentFrame/$totalFrames frame)...", 0.40f + 0.45f * encodeProgress)
                                }
                            }
                        }
                    }

                    // Drain output packets
                    val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        lastActivityNs = System.nanoTime()
                        encoderOutputFormat = encoder.outputFormat
                        if (!muxStarted) {
                            videoTrack = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxStarted = true
                        }
                    } else if (outputBufferIndex >= 0) {
                        lastActivityNs = System.nanoTime()
                        val encodedData = encoder.getOutputBuffer(outputBufferIndex)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            isOutputEOS = true
                        }

                        if (encodedData != null && bufferInfo.size > 0 && muxStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            // Audio disisipkan sesuai waktu supaya MP4 ter-interleave (mulus di semua pemutar)
                            audio?.flushUpTo(bufferInfo.presentationTimeUs, muxer)
                            muxer.writeSampleData(videoTrack, encodedData, bufferInfo)
                            videoSamplesWritten++
                        }

                        encoder.releaseOutputBuffer(outputBufferIndex, false)
                    }
                }

                if (videoSamplesWritten == 0) {
                    error("Perangkat tidak dapat menghasilkan rekaman video. Silakan periksa izin atau coba lagi.")
                }
            } finally {
                try { encoder.stop() } catch (_: Exception) {}
                try { encoder.release() } catch (_: Exception) {}
                try { frameBitmap?.recycle() } catch (_: Exception) {}
            }

            onProgress("Menggabungkan audio & video...", 0.88f)

            audio?.flushUpTo(Long.MAX_VALUE, muxer)
            audio?.close()
            if (muxStarted) muxer.stop()
            muxer.release()
            if (!config.outputFile.exists() || config.outputFile.length() < 1024L) {
                error("Gagal menulis kontainer MP4 video lirik.")
            }
            if (audio == null) Timber.tag(TAG).w("Video dibuat TANPA audio (klip audio tidak tersedia)")

            onProgress("Selesai!", 1.0f)
            Result.success(config.outputFile)

        } catch (e: Exception) {
            Timber.tag(TAG).e(e, "Encoding failed")
            try { audioRef?.close() } catch (_: Exception) {}
            try { muxerRef?.release() } catch (_: Exception) {}
            Result.failure(e)
        }
    }

    /** Membaca paket audio klip (AAC .m4a) dan menulisnya ke MediaMuxer, berurutan sesuai waktu video. */
    private class AudioFeeder private constructor(
        private val ex: MediaExtractor,
        private val track: Int,
        private val clipDurationUs: Long,
    ) {
        private val buf = ByteBuffer.allocateDirect(256 * 1024)
        private val info = MediaCodec.BufferInfo()
        private var firstUs = -1L
        private var done = false

        fun flushUpTo(videoPtsUs: Long, muxer: MediaMuxer) {
            while (!done) {
                val t = ex.sampleTime
                if (t < 0) { done = true; return }
                if (firstUs < 0) firstUs = t
                val rel = (t - firstUs).coerceAtLeast(0L)
                if (rel > clipDurationUs) { done = true; return }
                if (rel > videoPtsUs) return
                buf.clear()
                val n = ex.readSampleData(buf, 0)
                if (n < 0) { done = true; return }
                info.set(0, n, rel, MediaCodec.BUFFER_FLAG_KEY_FRAME)
                muxer.writeSampleData(track, buf, info)
                if (!ex.advance()) done = true
            }
        }

        fun close() { try { ex.release() } catch (_: Exception) {} }

        companion object {
            /** Mengembalikan null bila audio tidak ada / tidak terbaca (video tetap dibuat). */
            fun open(file: File, startMs: Long, durationMs: Long, muxer: MediaMuxer): AudioFeeder? {
                if (!file.exists() || file.length() <= 0L) return null
                val ex = MediaExtractor()
                return try {
                    ex.setDataSource(file.absolutePath)
                    var idx = -1
                    for (i in 0 until ex.trackCount) {
                        if ((ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { idx = i; break }
                    }
                    if (idx < 0) { ex.release(); return null }
                    ex.selectTrack(idx)
                    val fmt = ex.getTrackFormat(idx)
                    val dur = if (fmt.containsKey(MediaFormat.KEY_DURATION)) fmt.getLong(MediaFormat.KEY_DURATION) else 0L
                    val preTrimmed = file.name.startsWith("clip_") || (dur > 0L && dur <= (durationMs + 5_000L) * 1000L)
                    if (!preTrimmed && startMs > 0L) ex.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                    val track = muxer.addTrack(fmt)
                    AudioFeeder(ex, track, durationMs * 1000L)
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "Audio tidak bisa dipakai")
                    try { ex.release() } catch (_: Exception) {}
                    null
                }
            }
        }
    }

    private fun selectFirstTrack(extractor: MediaExtractor, prefix: String): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith(prefix)) return i
        }
        return -1
    }

    /**
     * Converts ARGB pixels to format-agnostic YUV Image planes (NV12 / I420).
     */
    private fun copyArgbToImageYuv(argb: IntArray, image: Image, width: Int, height: Int) {
        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val uRowStride = uPlane.rowStride
        val vRowStride = vPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vPixelStride = vPlane.pixelStride

        // Fast Y plane fill
        for (y in 0 until height) {
            val yOffset = y * yRowStride
            val argbRowOffset = y * width
            for (x in 0 until width) {
                val c = argb[argbRowOffset + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuffer.put(yOffset + x, yVal.coerceIn(0, 255).toByte())
            }
        }

        // Subsampled Chroma (U and V)
        for (y in 0 until height / 2) {
            val uRowOffset = y * uRowStride
            val vRowOffset = y * vRowStride
            val argbRowOffset = (y * 2) * width
            for (x in 0 until width / 2) {
                val c = argb[argbRowOffset + (x * 2)]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128

                uBuffer.put(uRowOffset + (x * uPixelStride), uVal.coerceIn(0, 255).toByte())
                vBuffer.put(vRowOffset + (x * vPixelStride), vVal.coerceIn(0, 255).toByte())
            }
        }
    }

    /**
     * Converts ARGB pixels to standard NV12 ByteBuffer when Image API is not supported.
     */
    private fun copyArgbToNv12(argb: IntArray, buffer: ByteBuffer, width: Int, height: Int) {
        buffer.clear()
        val frameSize = width * height
        var yIndex = 0
        var uvIndex = frameSize

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val c = argb[rowOffset + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                buffer.put(yIndex++, yVal.coerceIn(0, 255).toByte())

                if (y % 2 == 0 && x % 2 == 0) {
                    val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    buffer.put(uvIndex++, uVal.coerceIn(0, 255).toByte())
                    buffer.put(uvIndex++, vVal.coerceIn(0, 255).toByte())
                }
            }
        }
    }
}

