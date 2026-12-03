/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.constants.AccountNameKey
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.ui.screens.VortexLoggedInKey
import com.ikyvortex.vortexmusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom

val VortexGoogleAvatarKey = stringPreferencesKey("vortexGoogleAvatarUrl")
val VortexGoogleRefreshTokenKey = stringPreferencesKey("vortexGoogleRefreshToken")

/**
 * Login Google asli via Supabase Auth (OAuth 2.0 + PKCE).
 * Alur: Custom Tab -> Google -> Supabase -> vortexmusic://google-auth?code=... -> tukar code jadi sesi.
 */
object GoogleAuthManager {
    private const val SUPABASE_URL = "https://aglwqdrunfsepsrvfjma.supabase.co"
    private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImFnbHdxZHJ1bmZzZXBzcnZmam1hIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTUzMTAzNjQsImV4cCI6MjExMDg4NjM2NH0.auoxFHN4mm7gS44Lgk1sr1LeaHSefb_z7s987DaJ2Yg"
    const val REDIRECT_URI = "vortexmusic://google-auth"
    private const val PREFS = "vortex_google_auth"
    private const val KEY_VERIFIER = "pkce_verifier"

    data class Profile(
        val name: String,
        val email: String,
        val avatarUrl: String,
        val refreshToken: String,
    )

    private fun randomVerifier(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun challengeOf(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    /** Membuka halaman login Google. Mengembalikan false jika tidak ada browser. */
    fun startLogin(context: Context): Boolean {
        val verifier = randomVerifier()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_VERIFIER, verifier).apply()

        val uri = Uri.parse("$SUPABASE_URL/auth/v1/authorize").buildUpon()
            .appendQueryParameter("provider", "google")
            .appendQueryParameter("redirect_to", REDIRECT_URI)
            .appendQueryParameter("code_challenge", challengeOf(verifier))
            .appendQueryParameter("code_challenge_method", "s256")
            .build()

        val viaTab = runCatching {
            val tab = CustomTabsIntent.Builder().setShowTitle(true).build()
            tab.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            tab.launchUrl(context, uri)
        }.isSuccess
        if (viaTab) return true

        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    /** Tukar `code` dari redirect menjadi sesi Supabase + profil Google (nama, email, foto). */
    suspend fun exchangeCode(context: Context, code: String): Result<Profile> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val verifier = prefs.getString(KEY_VERIFIER, null)
                ?: error("Sesi login kedaluwarsa. Silakan coba lagi.")

            val conn = (URL("$SUPABASE_URL/auth/v1/token?grant_type=pkce").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("apikey", SUPABASE_ANON_KEY)
                setRequestProperty("Content-Type", "application/json")
            }
            val body = JSONObject().put("auth_code", code).put("code_verifier", verifier)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val status = conn.responseCode
            if (status !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                val msg = runCatching {
                    val j = JSONObject(err)
                    j.optString("error_description").ifBlank { j.optString("msg") }.ifBlank { j.optString("message") }
                }.getOrDefault("")
                error(msg.ifBlank { "Login Google gagal (kode $status)." })
            }

            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val user = json.optJSONObject("user") ?: error("Data akun Google tidak ditemukan.")
            val meta = user.optJSONObject("user_metadata") ?: JSONObject()
            val email = user.optString("email").ifBlank { meta.optString("email") }
            if (email.isBlank()) error("Akun Google tidak memiliki email.")
            val name = meta.optString("full_name")
                .ifBlank { meta.optString("name") }
                .ifBlank { email.substringBefore("@") }
            val avatar = meta.optString("avatar_url").ifBlank { meta.optString("picture") }

            prefs.edit().remove(KEY_VERIFIER).apply()
            Profile(
                name = name,
                email = email.lowercase(),
                avatarUrl = avatar,
                refreshToken = json.optString("refresh_token"),
            )
        }
    }

    /** Aktifkan sesi/profil langsung (tanpa persetujuan manual). */
    suspend fun saveSession(context: Context, profile: Profile) {
        context.dataStore.edit { p ->
            p[VortexLoggedInKey] = true
            p[AccountNameKey] = profile.name
            p[AccountEmailKey] = profile.email
            p[VortexGoogleAvatarKey] = profile.avatarUrl
            p[VortexGoogleRefreshTokenKey] = profile.refreshToken
        }
        StreakManager.loadAndEvaluate(context)
        MusicJourneyManager.loadState(context)
    }
}
