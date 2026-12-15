/**
 * Antidop Musik Project (C) 2026
 */

package com.ikyvortex.vortexmusic.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.ikyvortex.vortexmusic.db.MusicDatabase
import com.ikyvortex.vortexmusic.lyrics.LyricsHelper
import com.ikyvortex.vortexmusic.playback.MusicService
import com.ikyvortex.vortexmusic.playback.MusicService.MusicBinder
import com.ikyvortex.vortexmusic.playback.PlayerConnection
import com.ikyvortex.vortexmusic.ui.theme.AuraMusicTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class LockScreenPlayerActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.ikyvortex.vortexmusic.utils.AppLocaleManager.wrapContext(newBase))
    }

    companion object {
        private const val TAG = "LockScreenPlayerActivity"

        @Volatile
        var isActivityActive: Boolean = false
            private set
    }

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private var isPreviewMode by mutableStateOf(false)
    private var isServiceBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicBinder) {
                try {
                    playerConnection = PlayerConnection(
                        context = this@LockScreenPlayerActivity,
                        binder = service,
                        database = database,
                        scope = lifecycleScope
                    )
                } catch (e: Exception) {
                    Timber.tag(TAG).e(e, "Failed to connect PlayerConnection on lock screen")
                    lifecycleScope.launch {
                        delay(400)
                        runCatching {
                            playerConnection = PlayerConnection(
                                context = this@LockScreenPlayerActivity,
                                binder = service,
                                database = database,
                                scope = lifecycleScope
                            )
                        }
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playerConnection?.dispose()
            playerConnection = null
        }
    }

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT && !isPreviewMode) {
                finishWithoutTransition()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyLockScreenWindowFlags()
        super.onCreate(savedInstanceState)

        isPreviewMode = intent?.getBooleanExtra(LockScreenHelper.EXTRA_PREVIEW, false) == true
        LockScreenHelper.cancelLockScreenNotification(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val bindIntent = Intent(this, MusicService::class.java)
        isServiceBound = runCatching {
            bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)

        if (!isPreviewMode) {
            runCatching {
                registerReceiver(unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT))
            }
        }

        setContent {
            val (selectedThemeColorInt, _) = com.ikyvortex.vortexmusic.utils.rememberPreference(
                com.ikyvortex.vortexmusic.constants.SelectedThemeColorKey,
                defaultValue = 0xFFE0E0E0.toInt()
            )
            val (useMaterialYou, _) = com.ikyvortex.vortexmusic.utils.rememberPreference(
                com.ikyvortex.vortexmusic.constants.UseMaterialYouKey,
                defaultValue = false
            )
            val (paletteStyle, _) = com.ikyvortex.vortexmusic.utils.rememberEnumPreference(
                com.ikyvortex.vortexmusic.constants.ThemePaletteStyleKey,
                defaultValue = com.ikyvortex.vortexmusic.constants.ThemePaletteStyle.VIBRANT
            )
            val (logoColorMode, _) = com.ikyvortex.vortexmusic.utils.rememberEnumPreference(
                com.ikyvortex.vortexmusic.constants.LogoColorModeKey,
                defaultValue = com.ikyvortex.vortexmusic.constants.LogoColorMode.FOLLOW_THEME
            )
            val (customLogoColorInt, _) = com.ikyvortex.vortexmusic.utils.rememberPreference(
                com.ikyvortex.vortexmusic.constants.CustomLogoColorKey,
                defaultValue = 0xFFE0E0E0.toInt()
            )
            val (visualStyle, _) = com.ikyvortex.vortexmusic.utils.rememberEnumPreference(
                com.ikyvortex.vortexmusic.constants.AppVisualStyleKey,
                defaultValue = com.ikyvortex.vortexmusic.constants.AppVisualStyle.LIQUID_GLASS
            )

            val (styledThemeId, _) = com.ikyvortex.vortexmusic.utils.rememberPreference(
                com.ikyvortex.vortexmusic.constants.StyledThemeIdKey,
                defaultValue = com.ikyvortex.vortexmusic.ui.theme.styled.ThemeCatalog.DEFAULT_THEME_ID
            )
            val (activeIconPref, _) = com.ikyvortex.vortexmusic.utils.rememberPreference(
                com.ikyvortex.vortexmusic.constants.ActiveLauncherIconAliasKey,
                defaultValue = com.ikyvortex.vortexmusic.utils.LauncherIconAlias.DEFAULT.name
            )
            val activeIconAlias = com.ikyvortex.vortexmusic.utils.LauncherIconAlias.fromPrefValue(activeIconPref)

            com.ikyvortex.vortexmusic.ui.theme.VortexThemeRuntimeState.logoColorMode = logoColorMode
            com.ikyvortex.vortexmusic.ui.theme.VortexThemeRuntimeState.customLogoColor = androidx.compose.ui.graphics.Color(customLogoColorInt)
            com.ikyvortex.vortexmusic.ui.theme.VortexThemeRuntimeState.activeIconDrawableRes = activeIconAlias.inAppDrawableRes

            AuraMusicTheme(
                darkTheme = true,
                pureBlack = false,
                themeColor = androidx.compose.ui.graphics.Color(selectedThemeColorInt),
                styledThemeId = styledThemeId,
                styledThemeEffectEnabled = false,
                visualStyle = visualStyle.name,
            ) {
                LockScreenPlayerContent(
                    playerConnection = playerConnection,
                    database = database,
                    lyricsHelper = lyricsHelper,
                    isPreviewMode = isPreviewMode,
                    onUnlockRequested = { requestUnlockAndFinish() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isPreviewMode = intent.getBooleanExtra(LockScreenHelper.EXTRA_PREVIEW, false)
        LockScreenHelper.cancelLockScreenNotification(this)
    }

    override fun onResume() {
        super.onResume()
        isActivityActive = true
        LockScreenHelper.cancelLockScreenNotification(this)
        if (!isPreviewMode) {
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km != null && !km.isKeyguardLocked) {
                // Device is already unlocked; do not trap the user
                finishWithoutTransition()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        isActivityActive = false
    }

    override fun onDestroy() {
        isActivityActive = false
        runCatching { unregisterReceiver(unlockReceiver) }
        playerConnection?.dispose()
        playerConnection = null
        if (isServiceBound) {
            runCatching { unbindService(serviceConnection) }
            isServiceBound = false
        }
        super.onDestroy()
    }

    private fun applyLockScreenWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
    }

    private fun requestUnlockAndFinish() {
        if (isPreviewMode) {
            finish()
            return
        }

        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km != null && km.isKeyguardLocked) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        finishWithoutTransition()
                    }

                    override fun onDismissCancelled() {
                        // Keep lock screen player visible if user cancelled PIN/biometric
                    }

                    override fun onDismissError() {
                        finishWithoutTransition()
                    }
                }
            )
        } else {
            finishWithoutTransition()
        }
    }

    @Suppress("DEPRECATION")
    private fun finishWithoutTransition() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            overridePendingTransition(0, 0)
        }
    }
}
