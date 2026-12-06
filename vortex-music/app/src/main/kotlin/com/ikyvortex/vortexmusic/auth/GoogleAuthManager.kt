/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.constants.AccountNameKey
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.ui.screens.VortexLoggedInKey
import com.ikyvortex.vortexmusic.utils.dataStore

val VortexGoogleAvatarKey = stringPreferencesKey("vortexGoogleAvatarUrl")
val VortexAuthProviderKey = stringPreferencesKey("vortexAuthProvider")

/** Penanda sesi dari Google Sign-In native. Sesi lama (email/password / browser) tidak memakai nilai ini. */
const val AUTH_PROVIDER_GOOGLE_NATIVE = "google_native"

/**
 * Native Android Google Sign-In (Credential Manager): pop-up pilih akun Google bawaan HP,
 * tanpa browser dan tanpa Supabase. Nama aplikasi di notifikasi Google = nama di OAuth consent screen.
 */
object GoogleAuthManager {
    /** OAuth Client ID bertipe "Web application" dari Google Cloud Console. */
    const val WEB_CLIENT_ID = "795039742422-96pklgnudmpo9ido754lgqpucla1vcfi.apps.googleusercontent.com"

    data class Profile(val name: String, val email: String, val avatarUrl: String)

    suspend fun signIn(activity: Activity): Result<Profile> {
        if (WEB_CLIENT_ID.startsWith("PASTE_")) {
            return Result.failure(IllegalStateException("Web Client ID Google belum dipasang di GoogleAuthManager.kt."))
        }
        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID).build())
                .build()
            val result = CredentialManager.create(activity).getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val g = GoogleIdTokenCredential.createFrom(cred.data)
                val email = g.id.lowercase()
                val name = (g.displayName ?: g.givenName).orEmpty().ifBlank { email.substringBefore("@") }
                Result.success(Profile(name = name, email = email, avatarUrl = g.profilePictureUri?.toString().orEmpty()))
            } else {
                Result.failure(IllegalStateException("Jenis kredensial tidak didukung."))
            }
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Login dibatalkan."))
        } catch (e: NoCredentialException) {
            Result.failure(IllegalStateException("Tidak ada akun Google di perangkat. Tambahkan akun Google di Pengaturan HP."))
        } catch (e: GetCredentialException) {
            Result.failure(IllegalStateException("Login Google gagal: ${e.errorMessage ?: e.type}"))
        } catch (e: GoogleIdTokenParsingException) {
            Result.failure(IllegalStateException("Data akun Google tidak valid."))
        }
    }

    /** Simpan profil lalu aktifkan sesi. VortexLoggedInKey diaktifkan paling akhir. */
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
