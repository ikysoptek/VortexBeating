package com.antidop.music.auth

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object AntidopAuthSfx {
    private const val SAMPLE_RATE = 22050

    private fun playSequence(notes: List<Triple<Double, Int, Float>>) {
        thread(isDaemon = true) {
            runCatching {
                val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for ((freq, durMs, vol) in notes) {
                    val count = (SAMPLE_RATE * durMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val env = exp(-5.5 * (i.toDouble() / count))
                        val sample = sin(2.0 * PI * freq * t) * env * vol
                        buffer[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    offset += count
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep((totalSamples * 1000L / SAMPLE_RATE) + 60L)
                track.release()
            }
        }
    }

    fun playSwitch() = playSequence(listOf(Triple(720.0, 45, 0.35f)))

    fun playError() = playSequence(
        listOf(
            Triple(210.0, 120, 0.45f),
            Triple(145.0, 190, 0.45f)
        )
    )

    fun playSuccess() = playSequence(
        listOf(
            Triple(523.25, 95, 0.40f),
            Triple(659.25, 95, 0.42f),
            Triple(783.99, 120, 0.45f),
            Triple(1046.50, 220, 0.42f)
        )
    )

    fun playSplash() = playSequence(
        listOf(
            Triple(440.0, 140, 0.32f),
            Triple(659.25, 160, 0.35f),
            Triple(880.0, 280, 0.38f)
        )
    )
}
