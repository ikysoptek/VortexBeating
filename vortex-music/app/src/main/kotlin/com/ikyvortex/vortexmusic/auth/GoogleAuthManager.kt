package com.ikyvortex.vortexmusic.auth

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.constants.AccountNameKey
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.ui.screens.VortexLoggedInKey
import com.ikyvortex.vortexmusic.utils.dataStore
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

val VortexGoogleAvatarKey = stringPreferencesKey("vortexGoogleAvatarUrl")
val VortexAuthProviderKey = stringPreferencesKey("vortexAuthProvider")
const val AUTH_PROVIDER_GOOGLE_NATIVE = "google_native"

object VortexAuthSfx {
    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    var enabled: Boolean = true

    private enum class Wave { SINE, TRIANGLE, SAW }
    private data class Note(
        val freq: Float,
        val startSec: Float,
        val durSec: Float,
        val wave: Wave = Wave.SINE,
        val vol: Float = 0.24f,
        val decay: Float = 7f
    )

    private fun playNotes(notes: List<Note>) {
        if (!enabled) return
        executor.execute {
            runCatching {
                val total = notes.maxOf { it.startSec + it.durSec } + 0.04f
                val buf = FloatArray((total * SAMPLE_RATE).toInt() + 1)
                for (n in notes) {
                    val sIdx = (n.startSec * SAMPLE_RATE).toInt()
                    val len = (n.durSec * SAMPLE_RATE).toInt()
                    var phase = 0.0
                    for (i in 0 until len) {
                        val idx = sIdx + i
                        if (idx >= buf.size) break
                        val t = i.toFloat() / SAMPLE_RATE
                        phase += 2.0 * PI * n.freq / SAMPLE_RATE
                        val raw = when (n.wave) {
                            Wave.SINE -> sin(phase).toFloat()
                            Wave.TRIANGLE -> (2f / PI.toFloat()) * asin(sin(phase).toFloat())
                            Wave.SAW -> (((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0).toFloat()
                        }
                        val env = min(1f, t / 0.004f) * exp(-n.decay * t)
                        buf[idx] += raw * env * n.vol
                    }
                }
                val pcm = ShortArray(buf.size) { (buf[it].coerceIn(-1f, 1f) * 32000f).toInt().toShort() }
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((total * 1000L).toLong() + 40L)
                track.release()
            }
        }
    }

    fun playType() = playNotes(listOf(Note(540f + Random.nextFloat() * 140f, 0f, 0.038f, Wave.TRIANGLE, 0.16f, 14f)))
    fun playClick() = playNotes(listOf(Note(680f, 0f, 0.045f, Wave.SINE, 0.20f, 12f)))
    fun playLoading() = playNotes(listOf(Note(350f, 0f, 0.09f), Note(470f, 0.10f, 0.09f)))
    fun playSuccess() = playNotes(
        listOf(
            Note(523.25f, 0f, 0.12f, Wave.TRIANGLE, 0.26f),
            Note(659.25f, 0.09f, 0.12f, Wave.TRIANGLE, 0.26f),
            Note(783.99f, 0.18f, 0.16f, Wave.TRIANGLE, 0.28f),
            Note(1046.5f, 0.28f, 0.28f, Wave.SINE, 0.28f)
        )
    )
    fun playFail() = playNotes(
        listOf(
            Note(195f, 0f, 0.16f, Wave.SAW, 0.22f),
            Note(140f, 0.13f, 0.24f, Wave.SAW, 0.22f)
        )
    )
    fun playSplash() = playNotes(
        listOf(
            Note(440f, 0f, 0.24f, Wave.SINE, 0.22f, 4f),
            Note(659.25f, 0.14f, 0.28f, Wave.SINE, 0.24f, 4f),
            Note(880f, 0.30f, 0.42f, Wave.TRIANGLE, 0.26f, 3.5f)
        )
    )
}

object GoogleAuthManager {
    @Volatile var skipNextColdSplash: Boolean = false
    data class Profile(val name: String, val email: String, val avatarUrl: String)

    fun validateManualGoogleLogin(emailInput: String, passwordInput: String): Result<Profile> {
        val email = emailInput.trim().lowercase()
        val pass = passwordInput
        val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        if (email.isBlank() || !emailRegex.matches(email)) {
            return Result.failure(IllegalArgumentException("Masukkan alamat email Google aktif yang valid."))
        }
        if (pass.length < 6) {
            return Result.failure(IllegalArgumentException("Password minimal 6 karakter ya."))
        }
        val displayName = email.substringBefore("@").replace('.', ' ')
            .split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
            .ifBlank { "Vortex User" }
        return Result.success(Profile(name = displayName, email = email, avatarUrl = ""))
    }

    suspend fun saveSession(context: Context, profile: Profile) {
        context.dataStore.edit { p ->
            p[AccountNameKey] = profile.name
            p[AccountEmailKey] = profile.email
            p[VortexGoogleAvatarKey] = profile.avatarUrl
            p[VortexAuthProviderKey] = AUTH_PROVIDER_GOOGLE_NATIVE
        }
        StreakManager.loadAndEvaluate(context)
        MusicJourneyManager.loadState(context)
        context.dataStore.edit { p -> p[VortexLoggedInKey] = true }
    }
}
