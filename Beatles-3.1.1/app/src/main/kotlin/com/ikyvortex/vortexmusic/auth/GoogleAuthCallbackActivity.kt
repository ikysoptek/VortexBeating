/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.coroutineScope
import com.ikyvortex.vortexmusic.MainActivity
import kotlinx.coroutines.launch

/** Menerima redirect vortexmusic://google-auth dari Supabase/Google lalu mengaktifkan sesi. */
class GoogleAuthCallbackActivity : ComponentActivity() {

    private var handling = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        val uri = intent?.data
        if (uri == null || handling) {
            openMainAndFinish()
            return
        }
        val code = uri.getQueryParameter("code")
        if (code.isNullOrBlank()) {
            val reason = uri.getQueryParameter("error_description")
                ?: uri.getQueryParameter("error")
                ?: "Login Google dibatalkan."
            Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
            openMainAndFinish()
            return
        }
        handling = true
        lifecycle.coroutineScope.launch {
            GoogleAuthManager.exchangeCode(applicationContext, code)
                .onSuccess { profile ->
                    GoogleAuthManager.saveSession(applicationContext, profile)
                    Toast.makeText(
                        applicationContext,
                        "Berhasil masuk sebagai ${profile.name}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .onFailure {
                    Toast.makeText(
                        applicationContext,
                        it.message ?: "Login Google gagal.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            openMainAndFinish()
        }
    }

    private fun openMainAndFinish() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }
}
