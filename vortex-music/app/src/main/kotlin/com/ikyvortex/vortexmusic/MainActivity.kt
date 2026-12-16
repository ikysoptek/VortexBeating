/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.ikyvortex.innertube.YouTube
import com.ikyvortex.innertube.models.SongItem
import com.ikyvortex.innertube.models.WatchEndpoint
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.constants.AppBarHeight
import com.ikyvortex.vortexmusic.constants.AppLanguageKey
import com.ikyvortex.vortexmusic.constants.LastSeenVersionKey
import com.ikyvortex.vortexmusic.constants.CheckForUpdatesKey
import com.ikyvortex.vortexmusic.constants.DarkModeKey
import com.ikyvortex.vortexmusic.constants.DefaultOpenTabKey
import com.ikyvortex.vortexmusic.constants.DisableScreenshotKey
import com.ikyvortex.vortexmusic.constants.DynamicThemeKey
import com.ikyvortex.vortexmusic.constants.EnableHighRefreshRateKey
import com.ikyvortex.vortexmusic.constants.ListenTogetherUsernameKey
import com.ikyvortex.vortexmusic.constants.MiniPlayerBottomSpacing
import com.ikyvortex.vortexmusic.constants.MiniPlayerHeight
import com.ikyvortex.vortexmusic.constants.NavigationBarAnimationSpec
import com.ikyvortex.vortexmusic.constants.NavigationBarHeight
import com.ikyvortex.vortexmusic.constants.PauseSearchHistoryKey
import com.ikyvortex.vortexmusic.constants.PureBlackKey
import com.ikyvortex.vortexmusic.constants.SYSTEM_DEFAULT
import com.ikyvortex.vortexmusic.constants.SelectedThemeColorKey
import com.ikyvortex.vortexmusic.constants.SlimNavBarHeight
import com.ikyvortex.vortexmusic.constants.SlimNavBarKey
import com.ikyvortex.vortexmusic.constants.StopMusicOnTaskClearKey
import com.ikyvortex.vortexmusic.constants.UpdateNotificationsEnabledKey
import com.ikyvortex.vortexmusic.constants.UpdateArchitectureKey
import com.ikyvortex.vortexmusic.constants.UpdateVariantKey
import com.ikyvortex.vortexmusic.constants.UseNewMiniPlayerDesignKey
import com.ikyvortex.vortexmusic.constants.SelectedFontKey
import com.ikyvortex.vortexmusic.constants.FontScaleKey
import com.ikyvortex.vortexmusic.constants.FontBoldnessKey
import com.ikyvortex.vortexmusic.db.MusicDatabase
import com.ikyvortex.vortexmusic.db.entities.SearchHistory
import com.ikyvortex.vortexmusic.extensions.toEnum
import com.ikyvortex.vortexmusic.extensions.toMediaItem
import com.ikyvortex.vortexmusic.models.toMediaMetadata
import com.ikyvortex.vortexmusic.playback.DownloadUtil
import com.ikyvortex.vortexmusic.playback.MusicService
import com.ikyvortex.vortexmusic.playback.MusicService.MusicBinder
import com.ikyvortex.vortexmusic.playback.PlayerConnection
import com.ikyvortex.vortexmusic.playback.queues.YouTubeQueue
import com.ikyvortex.vortexmusic.ui.component.AccountSettingsDialog
import com.ikyvortex.vortexmusic.ui.component.AppNavigationBar
import com.ikyvortex.vortexmusic.ui.component.AppNavigationRail
import com.ikyvortex.vortexmusic.ui.component.BottomSheetMenu
import com.ikyvortex.vortexmusic.ui.component.BottomSheetPage
import com.ikyvortex.vortexmusic.ui.component.LocalBottomSheetPageState
import com.ikyvortex.vortexmusic.ui.component.LocalMenuState
import com.ikyvortex.vortexmusic.ui.component.rememberBottomSheetState
import com.ikyvortex.vortexmusic.ui.component.shimmer.ShimmerTheme
import com.ikyvortex.vortexmusic.ui.menu.YouTubeSongMenu
import com.ikyvortex.vortexmusic.ui.player.BottomSheetPlayer
import com.ikyvortex.vortexmusic.ui.screens.LoginScreen
import com.ikyvortex.vortexmusic.ui.screens.Screens
import com.ikyvortex.vortexmusic.ui.screens.VortexLoggedInKey
import com.ikyvortex.vortexmusic.auth.AUTH_PROVIDER_GOOGLE_NATIVE
import com.ikyvortex.vortexmusic.auth.VortexAuthProviderKey
import com.ikyvortex.vortexmusic.ui.screens.navigationBuilder
import com.ikyvortex.vortexmusic.ui.screens.settings.DarkMode
import com.ikyvortex.vortexmusic.ui.screens.settings.NavigationTab
import com.ikyvortex.vortexmusic.ui.theme.ColorSaver
import com.ikyvortex.vortexmusic.ui.theme.DefaultThemeColor
import com.ikyvortex.vortexmusic.ui.theme.AuraMusicTheme
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.theme.extractThemeColor
import com.ikyvortex.vortexmusic.ui.utils.appBarScrollBehavior
import com.ikyvortex.vortexmusic.ui.utils.frostedGlassSurface
import com.ikyvortex.vortexmusic.ui.utils.liquidGlassPill
import com.ikyvortex.vortexmusic.ui.utils.obsidianGlassSurface
import com.ikyvortex.vortexmusic.ui.utils.resetHeightOffset
import com.ikyvortex.vortexmusic.utils.AppLanguageManager
import com.ikyvortex.vortexmusic.utils.SyncUtils
import com.ikyvortex.vortexmusic.utils.Updater
import com.ikyvortex.vortexmusic.utils.dataStore
import com.ikyvortex.vortexmusic.utils.get
import com.ikyvortex.vortexmusic.utils.rememberEnumPreference
import com.ikyvortex.vortexmusic.utils.rememberPreference
import com.ikyvortex.vortexmusic.utils.reportException
import com.ikyvortex.vortexmusic.utils.setAppLocale
import com.ikyvortex.vortexmusic.viewmodels.HomeViewModel
import com.ikyvortex.vortexmusic.voice.LocalVoiceCommandController
import com.ikyvortex.vortexmusic.voice.VoiceCommandController
import com.ikyvortex.vortexmusic.voice.VoiceCommandOverlay
import com.ikyvortex.vortexmusic.voice.VoiceCommandViewModel
import com.ikyvortex.vortexmusic.streak.StreakManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object {
        private const val ACTION_SEARCH = "com.ikyvortex.vortexmusic.action.SEARCH"
        private const val ACTION_LIBRARY = "com.ikyvortex.vortexmusic.action.LIBRARY"
    }

    private fun isRunningOnTv(): Boolean {
        val uiModeManager = getSystemService(UI_MODE_SERVICE) as android.app.UiModeManager
        return uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
               packageManager.hasSystemFeature("android.software.leanback")
    }

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils
    
    @Inject
    lateinit var listenTogetherManager: com.ikyvortex.vortexmusic.listentogether.ListenTogetherManager

    @Inject
    lateinit var hardwareIntegrationManager: com.ikyvortex.vortexmusic.hardware.HardwareIntegrationManager

    private lateinit var navController: NavHostController
    private var pendingIntent: Intent? = null
    private var latestVersionName by mutableStateOf(BuildConfig.VERSION_NAME)

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service is MusicBinder) {
                try {
                    playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                    Timber.tag("MainActivity").d("PlayerConnection created successfully")
                    listenTogetherManager.setPlayerConnection(playerConnection)
                } catch (e: Exception) {
                    Timber.tag("MainActivity").e(e, "Failed to create PlayerConnection")
                    lifecycleScope.launch {
                        delay(500)
                        try {
                            playerConnection = PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                            listenTogetherManager.setPlayerConnection(playerConnection)
                        } catch (e2: Exception) {
                            Timber.tag("MainActivity").e(e2, "Failed to create PlayerConnection on retry")
                        }
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            listenTogetherManager.setPlayerConnection(null)
            playerConnection?.dispose()
            playerConnection = null
        }
    }

    override fun onStart() {
        super.onStart()
        com.ikyvortex.vortexmusic.ui.component.DynamicIslandOverlayState.setAppInForeground(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1000)
            }
        }

        bindService(
            Intent(this, MusicService::class.java),
            serviceConnection,
            BIND_AUTO_CREATE
        )
    }

    override fun onStop() {
        com.ikyvortex.vortexmusic.ui.component.DynamicIslandOverlayState.setAppInForeground(false)
        val isCurrentlyPlaying = playerConnection?.isPlaying?.value == true
        if (isFinishing || !isCurrentlyPlaying) {
            com.ikyvortex.vortexmusic.ui.component.DynamicIslandOverlayState.resetOnAppExit(this)
        }
        unbindService(serviceConnection)
        super.onStop()
    }

    override fun onDestroy() {
        com.ikyvortex.vortexmusic.ui.component.DynamicIslandOverlayState.resetOnAppExit(this)
        super.onDestroy()
        if (dataStore.get(StopMusicOnTaskClearKey, false) && 
            playerConnection?.isPlaying?.value == true && 
            isFinishing
        ) {
            stopService(Intent(this, MusicService::class.java))
            unbindService(serviceConnection)
            playerConnection = null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (::navController.isInitialized) {
            handleDeepLinkIntent(intent, navController)
        } else {
            pendingIntent = intent
        }
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLanguageManager.wrapContext(newBase))
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (BuildConfig.FLAVOR.contains("tv")) {
            try {
                val tvActivityClass = Class.forName("com.ikyvortex.vortexmusic.TvMainActivity")
                val intent = Intent(this, tvActivityClass.asSubclass(Activity::class.java))
                startActivity(intent)
                finish()
                return
            } catch (e: ClassNotFoundException) {
                // TV activity not found, continue with normal UI
            }
        }

        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        listenTogetherManager.initialize()
        hardwareIntegrationManager.start()

        val savedLanguage = AppLanguageManager.getSavedLanguage(this)
        AppLanguageManager.applyResourcesOnly(this, savedLanguage)

        lifecycleScope.launch {
            com.ikyvortex.vortexmusic.ui.component.DynamicIslandOverlayState.initializeOnAppProcessStart(this@MainActivity)
        }

        lifecycleScope.launch {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        setContent {
            AuraMusicApp(
                latestVersionName = latestVersionName,
                onLatestVersionNameChange = { latestVersionName = it },
                playerConnection = playerConnection,
                database = database,
                downloadUtil = downloadUtil,
                syncUtils = syncUtils,
            )
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun AuraMusicApp(
        latestVersionName: String,
        onLatestVersionNameChange: (String) -> Unit,
        playerConnection: PlayerConnection?,
        database: MusicDatabase,
        downloadUtil: DownloadUtil,
        syncUtils: SyncUtils,
    ) {
        val checkForUpdates by rememberPreference(CheckForUpdatesKey, defaultValue = true)

        LaunchedEffect(checkForUpdates) {
            if (checkForUpdates) {
                withContext(Dispatchers.IO) {
                    val updatesEnabled = dataStore.get(CheckForUpdatesKey, true)
                    val notifEnabled = dataStore.get(UpdateNotificationsEnabledKey, true)
                    val preferredVariant = dataStore.get(UpdateVariantKey, if (BuildConfig.CAST_AVAILABLE) "gms" else "foss")
                    val preferredArchitecture = dataStore.get(UpdateArchitectureKey, "automatic")
                    if (!updatesEnabled) return@withContext
                    
                    Updater.checkForUpdate(forceRefresh = true).onSuccess { (releaseInfo, hasUpdate) ->
                        if (releaseInfo != null) {
                            val rawVersion = releaseInfo.versionName
                            val normalizedVersion = try {
                                val versionRegex = Regex("(\\d+\\.\\d+(\\.\\d+)?)")
                                versionRegex.find(rawVersion)?.groupValues?.get(1) ?: rawVersion
                            } catch (e: Exception) {
                                rawVersion
                            }
                            onLatestVersionNameChange(normalizedVersion)
                            
                            if (hasUpdate && notifEnabled) {
                                val downloadUrl = Updater.getDownloadUrlForCurrentVariant(releaseInfo, preferredVariant, preferredArchitecture)
                                if (downloadUrl != null) {
                                    val intent = Intent(Intent.ACTION_VIEW, downloadUrl.toUri())

                                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                                        (PendingIntent.FLAG_IMMUTABLE)
                                    val pending = PendingIntent.getActivity(this@MainActivity, 1001, intent, flags)

                                    val notif = NotificationCompat.Builder(this@MainActivity, "updates")
                                        .setSmallIcon(R.drawable.ic_notification_icon)
                                        .setContentTitle(getString(R.string.update_available_title))
                                        .setContentText(getString(R.string.new_version_available_desc, releaseInfo.versionName))
                                        .setContentIntent(pending)
                                        .setAutoCancel(true)
                                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                                        .build()

                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                    ) {
                                        NotificationManagerCompat.from(this@MainActivity).notify(1001, notif)
                                    }
                                }
                            }
                            
                            runBlocking {
                                dataStore.edit { 
                                    it[LastSeenVersionKey] = BuildConfig.VERSION_NAME
                                }
                            }
                        }
                    }
                }
            } else {
                onLatestVersionNameChange(BuildConfig.VERSION_NAME)
            }
        }

        val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = false)
        val enableHighRefreshRate by rememberPreference(EnableHighRefreshRateKey, defaultValue = true)
        val preferredRefreshRate by rememberPreference(
            com.ikyvortex.vortexmusic.constants.PreferredRefreshRateKey,
            defaultValue = "AUTO"
        )
        val hideSystemNavBar by rememberPreference(
            com.ikyvortex.vortexmusic.constants.HideSystemNavBarKey,
            defaultValue = false
        )

        LaunchedEffect(hideSystemNavBar) {
            val controller = WindowCompat.getInsetsController(this@MainActivity.window, this@MainActivity.window.decorView)
            if (hideSystemNavBar) {
                controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            } else {
                controller.show(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            }
        }

        LaunchedEffect(enableHighRefreshRate, preferredRefreshRate) {
            val window = this@MainActivity.window
            val targetHz: Float? = when (preferredRefreshRate) {
                "60" -> 60f
                "90" -> 90f
                "120" -> 120f
                else -> if (enableHighRefreshRate) null else 60f
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val layoutParams = window.attributes
                if (targetHz == null) {
                    layoutParams.preferredDisplayModeId = 0
                } else {
                    val modes = window.windowManager.defaultDisplay.supportedModes
                    val matchedMode = modes.minByOrNull { kotlin.math.abs(it.refreshRate - targetHz) }
                    if (matchedMode != null) {
                        layoutParams.preferredDisplayModeId = matchedMode.modeId
                    }
                }
                window.attributes = layoutParams
            } else {
                val params = window.attributes
                params.preferredRefreshRate = targetHz ?: 0f
                window.attributes = params
            }
        }

        val (darkTheme, onDarkThemeChange) = rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.ON)
        val useDarkTheme = remember(darkTheme) {
            darkTheme != DarkMode.OFF
        }

        LaunchedEffect(useDarkTheme) {
            setSystemBarAppearance(useDarkTheme)
        }

        val pureBlack = useDarkTheme

        val selectedFont by rememberPreference(SelectedFontKey, defaultValue = "DEFAULT")
        val fontScale by rememberPreference(FontScaleKey, defaultValue = 1f)
        val fontBoldness by rememberPreference(FontBoldnessKey, defaultValue = 0f)
        val (appLogoTheme, _) = rememberEnumPreference(
            com.ikyvortex.vortexmusic.constants.AppLogoThemeKey,
            defaultValue = com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme.MONOCHROME_WHITE
        )

        var themeColor by rememberSaveable(stateSaver = ColorSaver) {
            mutableStateOf(appLogoTheme.accentColor)
        }

        LaunchedEffect(enableDynamicTheme, appLogoTheme) {
            if (!enableDynamicTheme) {
                themeColor = appLogoTheme.accentColor
            }
        }

        LaunchedEffect(playerConnection, enableDynamicTheme, appLogoTheme) {
            val playerConnection = playerConnection
            if (!enableDynamicTheme || playerConnection == null) {
                themeColor = appLogoTheme.accentColor
                return@LaunchedEffect
            }

            playerConnection.service.currentMediaMetadata.collectLatest { song ->
                if (song?.thumbnailUrl != null) {
                    withContext(Dispatchers.IO) {
                        try {
                            val result = imageLoader.execute(
                                ImageRequest.Builder(this@MainActivity)
                                    .data(song.thumbnailUrl)
                                    .allowHardware(false)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .networkCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build()
                            )
                            themeColor = result.image?.toBitmap()?.extractThemeColor() ?: appLogoTheme.accentColor
                        } catch (e: Exception) {
                            themeColor = appLogoTheme.accentColor
                        }
                    }
                } else {
                    themeColor = appLogoTheme.accentColor
                }
            }
        }

        val (appVisualStyle, _) = rememberEnumPreference(
            com.ikyvortex.vortexmusic.constants.AppVisualStyleKey,
            defaultValue = com.ikyvortex.vortexmusic.constants.AppVisualStyle.LIQUID_GLASS
        )
        val (styledThemeId, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeIdKey,
            defaultValue = com.ikyvortex.vortexmusic.ui.theme.styled.ThemeCatalog.DEFAULT_THEME_ID
        )
        val (styledThemeEffectEnabled, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeEffectEnabledKey,
            defaultValue = false
        )
        val (styledEffectIntensityStr, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeEffectIntensityKey,
            defaultValue = "MEDIUM"
        )
        val (styledEffectSpeedStr, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeEffectSpeedKey,
            defaultValue = "NORMAL"
        )
        val (styledEffectMusicOnly, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeEffectMusicOnlyKey,
            defaultValue = false
        )
        val (styledEffectPauseBattery, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeEffectPauseBatteryKey,
            defaultValue = true
        )
        val (styledEffectBeatReact, _) = rememberPreference(
            com.ikyvortex.vortexmusic.constants.StyledThemeEffectBeatReactKey,
            defaultValue = false
        )
        val activeStyledTheme = remember(styledThemeId) {
            com.ikyvortex.vortexmusic.ui.theme.styled.ThemeCatalog.findById(styledThemeId)
        }
        val effectiveDarkTheme = remember(activeStyledTheme, useDarkTheme) {
            activeStyledTheme.resolveUseDark(systemIsDark = useDarkTheme, userPrefDark = useDarkTheme)
        }

        // Gerbang Wajib Login (Google native). Sesi lama tanpa provider Google dianggap belum login.
        val initialVortexLogin = remember { dataStore.get(VortexLoggedInKey, false) }
        val initialVortexProvider = remember { dataStore.get(VortexAuthProviderKey, "") }
        val vortexLoginFlag by rememberPreference(VortexLoggedInKey, defaultValue = initialVortexLogin)
        val vortexProvider by rememberPreference(VortexAuthProviderKey, defaultValue = initialVortexProvider)
        val isVortexLoggedIn = vortexLoginFlag && vortexProvider == AUTH_PROVIDER_GOOGLE_NATIVE

        AuraMusicTheme(
            darkTheme = effectiveDarkTheme,
            pureBlack = pureBlack,
            themeColor = themeColor,
            selectedFont = selectedFont,
            fontScale = fontScale,
            fontBoldness = fontBoldness,
            visualStyle = appVisualStyle.name,
            styledThemeId = activeStyledTheme.id,
            styledThemeEffectEnabled = styledThemeEffectEnabled,
        ) {
            if (!isVortexLoggedIn) {
                val gateNavController = rememberNavController()
                CompositionLocalProvider(
                    LocalPlayerAwareWindowInsets provides WindowInsets.systemBars
                ) {
                    LoginScreen(navController = gateNavController)
                }
                return@AuraMusicTheme
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (activeStyledTheme.id == com.ikyvortex.vortexmusic.ui.theme.styled.ThemeCatalog.LEGACY_THEME_ID) {
                    com.ikyvortex.vortexmusic.ui.utils.GlassmorphicAmbientBackdrop(
                        isDark = effectiveDarkTheme
                    )
                } else {
                    com.ikyvortex.vortexmusic.ui.theme.styled.ThemeBackdropLayer(
                        theme = activeStyledTheme,
                        isDark = effectiveDarkTheme,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                LaunchedEffect(Unit) {
                    val shouldAnnounce = com.ikyvortex.vortexmusic.ui.theme.styled.ThemeStateManager.ensureMigrated(this@MainActivity)
                    if (shouldAnnounce) {
                        com.ikyvortex.vortexmusic.ui.theme.styled.ThemeStateManager.markAnnouncementShown(this@MainActivity)
                    }
                }
                var styledEffectRoute by remember { mutableStateOf<String?>(null) }
                var styledEffectPlayerExpanded by remember { mutableStateOf(false) }
                val isPlaybackPlaying by (playerConnection?.isPlaying ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) }).collectAsState()
                com.ikyvortex.vortexmusic.ui.theme.styled.ThemeEffectHost(
                    theme = activeStyledTheme,
                    isDark = effectiveDarkTheme,
                    effectEnabled = styledThemeEffectEnabled,
                    intensity = com.ikyvortex.vortexmusic.ui.theme.styled.EffectIntensity.fromPref(styledEffectIntensityStr),
                    speed = com.ikyvortex.vortexmusic.ui.theme.styled.EffectSpeed.fromPref(styledEffectSpeedStr),
                    onlyWhenMusicPlaying = styledEffectMusicOnly,
                    beatReactEnabled = styledEffectBeatReact,
                    pauseOnBatterySaver = styledEffectPauseBattery,
                    currentRoute = styledEffectRoute,
                    isPlayerExpanded = styledEffectPlayerExpanded,
                    hasBlockingModal = false,
                    isMusicPlaying = isPlaybackPlaying,
                    beatPulseProvider = {
                        val posMs = playerConnection?.player?.currentPosition ?: 0L
                        val beatFrac = ((posMs % 500L).toFloat() / 500f)
                        (1f - beatFrac).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxSize()
                )
                val focusManager = LocalFocusManager.current
                val density = LocalDensity.current
                val configuration = LocalWindowInfo.current
                val cutoutInsets = WindowInsets.displayCutout
                val windowsInsets = WindowInsets.systemBars
                val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }
                val bottomInsetDp = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

                val navController = rememberNavController()
                // Poster Musik: playlist -> layar poster
                androidx.compose.runtime.DisposableEffect(navController) {
                    com.ikyvortex.vortexmusic.poster.PosterSession.navigateCallback = {
                        navController.navigate("poster")
                    }
                    onDispose {
                        com.ikyvortex.vortexmusic.poster.PosterSession.navigateCallback = null
                    }
                }
                val homeViewModel: HomeViewModel = hiltViewModel()
                val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                LaunchedEffect(navBackStackEntry?.destination?.route) {
                    styledEffectRoute = navBackStackEntry?.destination?.route
                    val missionRoute = navBackStackEntry?.destination?.route
                    val missionArgs = navBackStackEntry?.arguments
                    when (missionRoute) {
                        "search/{query}" -> {
                            val q = missionArgs?.getString("query").orEmpty().ifBlank { navBackStackEntry?.id.orEmpty() }
                            com.ikyvortex.vortexmusic.streak.DailyMissionManager.onSearchPerformed(this@MainActivity, q)
                        }
                        "online_playlist/{playlistId}",
                        "online_podcast/{playlistId}",
                        "local_playlist/{playlistId}",
                        "auto_playlist/{playlist}",
                        "cache_playlist/{playlist}",
                        "top_playlist/{top}" -> {
                            val pid = missionArgs?.getString("playlistId")
                                ?: missionArgs?.getString("playlist")
                                ?: missionArgs?.getString("top")
                                ?: navBackStackEntry?.id.orEmpty()
                            com.ikyvortex.vortexmusic.streak.DailyMissionManager.onPlaylistVisited(
                                context = this@MainActivity,
                                playlistKey = "$missionRoute:$pid",
                            )
                        }
                        "artist/{artistId}" -> {
                            val aid = missionArgs?.getString("artistId").orEmpty().ifBlank { navBackStackEntry?.id.orEmpty() }
                            com.ikyvortex.vortexmusic.streak.DailyMissionManager.onArtistVisited(this@MainActivity, aid)
                        }
                    }
                }
                val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

                // Voice command system
                val voiceCommandViewModel: VoiceCommandViewModel = hiltViewModel()
                val voiceUiState by voiceCommandViewModel.uiState.collectAsState()

                var hasMicPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val micPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasMicPermission = granted
                    voiceCommandViewModel.onMicPermissionChanged(granted)
                    if (granted) {
                        voiceCommandViewModel.startManualSession()
                    }
                }

                LaunchedEffect(Unit) {
                    voiceCommandViewModel.onMicPermissionChanged(hasMicPermission)
                    voiceCommandViewModel.onAppForeground()
                }

                DisposableEffect(Unit) {
                    onDispose {
                        voiceCommandViewModel.onAppBackground()
                    }
                }

                LaunchedEffect(playerConnection) {
                    voiceCommandViewModel.bindHandlers(
                        playerConnectionProvider = { playerConnection },
                        onSearch = { query ->
                            navController.navigate("search/$query")
                        },
                        onNavigate = { route ->
                            navController.navigate(route)
                        }
                    )
                }

                val voiceCommandController = remember(voiceCommandViewModel, hasMicPermission) {
                    object : VoiceCommandController {
                        override fun requestManualActivation() {
                            if (hasMicPermission) {
                                voiceCommandViewModel.startManualSession()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }
                }

                val (slimNav) = rememberPreference(SlimNavBarKey, defaultValue = false)

                LaunchedEffect(Unit) {
                    StreakManager.ensureInitialized(this@MainActivity)
                    com.ikyvortex.vortexmusic.streak.MusicJourneyManager.ensureInitialized(this@MainActivity)
                }

                val (appExperienceModePref, onAppExperienceModePrefChange) = rememberPreference(
                    com.ikyvortex.vortexmusic.constants.AppExperienceModeKey,
                    defaultValue = com.ikyvortex.vortexmusic.webtoon.AppExperienceMode.MUSIC.name
                )
                val activeExperienceMode = remember(appExperienceModePref) {
                    com.ikyvortex.vortexmusic.webtoon.AppExperienceMode.fromPref(appExperienceModePref)
                }
                var showModeSwitcherPopup by rememberSaveable { mutableStateOf(false) }

                val navigationItems = remember(activeExperienceMode) {
                    if (activeExperienceMode == com.ikyvortex.vortexmusic.webtoon.AppExperienceMode.STORY) {
                        listOf(Screens.StoryHome, Screens.StorySchedule, Screens.StorySearch, Screens.StoryLibrary)
                    } else {
                        listOf(Screens.Home, Screens.Search, Screens.Library, Screens.Tools, Screens.Profile)
                    }
                }
                
                val (useNewMiniPlayerDesign) = rememberPreference(UseNewMiniPlayerDesignKey, defaultValue = true)
                val defaultOpenTab = remember {
                    dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
                }
                val tabOpenedFromShortcut = remember {
                    when (intent?.action) {
                        ACTION_SEARCH -> NavigationTab.SEARCH
                        ACTION_LIBRARY -> NavigationTab.LIBRARY
                        else -> null
                    }
                }

                val topLevelScreens = remember {
                    listOf(
                        Screens.Home.route,
                        Screens.Search.route,
                        Screens.Library.route,
                        Screens.Tools.route,
                        Screens.Profile.route,
                        "listen_together",
                        "settings",
                    )
                }

                val (query, onQueryChange) = rememberSaveable(stateSaver = TextFieldValue.Saver) {
                    mutableStateOf(TextFieldValue())
                }

                val onSearch: (String) -> Unit = remember {
                    { searchQuery ->
                        if (searchQuery.isNotEmpty()) {
                            navController.navigate("search/${URLEncoder.encode(searchQuery, "UTF-8")}")

                            if (dataStore[PauseSearchHistoryKey] != true) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    database.query {
                                        insert(SearchHistory(query = searchQuery))
                                    }
                                }
                            }
                        }
                    }
                }

                val currentRoute by remember {
                    derivedStateOf { navBackStackEntry?.destination?.route }
                }

                val inSearchScreen by remember {
                    derivedStateOf { currentRoute?.startsWith("search/") == true }
                }
                val navigationItemRoutes = remember(navigationItems) {
                    navigationItems.map { it.route }.toSet()
                }

                val isStoryViewerRoute = currentRoute?.startsWith("story_viewer") == true
                val shouldShowNavigationBar = remember(currentRoute, navigationItemRoutes, isStoryViewerRoute) {
                    !isStoryViewerRoute && (
                        currentRoute == null ||
                            navigationItemRoutes.contains(currentRoute) ||
                            currentRoute?.startsWith("search/") == true ||
                            currentRoute?.startsWith("story_schedule") == true
                        )
                }

                val windowSize = configuration.containerDpSize
                val isLandscape = windowSize.width > windowSize.height
                val isTabletWidth = windowSize.width >= 600.dp && windowSize.height >= 480.dp

                val showRail = (isLandscape || isTabletWidth) && !inSearchScreen
                val navDragTransitionState = com.ikyvortex.vortexmusic.ui.component.rememberNavDragTransitionState()

                val navPadding = if (shouldShowNavigationBar && !showRail) {
                    if (slimNav) SlimNavBarHeight else NavigationBarHeight
                } else {
                    0.dp
                }

                val navigationBarHeight by animateDpAsState(
                    targetValue = if (shouldShowNavigationBar && !showRail) NavigationBarHeight else 0.dp,
                    animationSpec = NavigationBarAnimationSpec,
                    label = "navBarHeight",
                )

                val playerBottomSheetState = rememberBottomSheetState(
                    dismissedBound = 0.dp,
                    collapsedBound = bottomInset +
                        (if (!showRail && shouldShowNavigationBar) navPadding else 0.dp) +
                        (if (useNewMiniPlayerDesign) MiniPlayerBottomSpacing else 0.dp) +
                        MiniPlayerHeight,
                    expandedBound = maxHeight,
                )
                val isPlayerExpandedForStyledEffect by remember(playerBottomSheetState) {
                    androidx.compose.runtime.derivedStateOf {
                        playerBottomSheetState.progress > 0.08f || playerBottomSheetState.isExpanded
                    }
                }
                LaunchedEffect(isPlayerExpandedForStyledEffect) {
                    styledEffectPlayerExpanded = isPlayerExpandedForStyledEffect
                }

                val playerAwareWindowInsets = remember(
                    bottomInset,
                    shouldShowNavigationBar,
                    playerBottomSheetState.isDismissed,
                    showRail,
                    currentRoute,
                ) {
                    var bottom = bottomInset
                    if (shouldShowNavigationBar && !showRail) {
                        bottom += NavigationBarHeight
                    }
                    if (!playerBottomSheetState.isDismissed) bottom += MiniPlayerHeight
                    val topOffset = if (currentRoute == Screens.Search.route || currentRoute == Screens.Profile.route || currentRoute?.startsWith("story_") == true) 0.dp else AppBarHeight
                    windowsInsets
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                        .add(WindowInsets(top = topOffset, bottom = bottom))
                }
                appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    }
                )

                val topAppBarScrollBehavior = appBarScrollBehavior(
                    canScroll = {
                        !inSearchScreen &&
                            (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                    },
                )

                LaunchedEffect(navBackStackEntry) {
                    if (inSearchScreen) {
                        val searchQuery = withContext(Dispatchers.IO) {
                            if (navBackStackEntry?.arguments?.getString("query")!!.contains("%")) {
                                navBackStackEntry?.arguments?.getString("query")!!
                            } else {
                                URLDecoder.decode(
                                    navBackStackEntry?.arguments?.getString("query")!!,
                                    "UTF-8"
                                )
                            }
                        }
                        onQueryChange(
                            TextFieldValue(
                                searchQuery,
                                TextRange(searchQuery.length)
                            )
                        )
                    } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        onQueryChange(TextFieldValue())
                    }

                    if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                        if (navigationItems.fastAny { it.route == previousTab }) {
                            topAppBarScrollBehavior.state.resetHeightOffset()
                        }
                    }

                    topAppBarScrollBehavior.state.resetHeightOffset()

                    navController.currentBackStackEntry?.destination?.route?.let {
                        setPreviousTab(it)
                    }
                }

                LaunchedEffect(playerConnection) {
                    val player = playerConnection?.player ?: return@LaunchedEffect
                    if (player.currentMediaItem == null) {
                        if (!playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.dismiss()
                        }
                    } else if (player.isPlaying) {
                        if (playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.collapseSoft()
                        }
                    }
                }

                // Mode bersih saat diam: sembunyikan mini-player otomatis ketika musik tidak diputar
                val isPlayingCleanMode by (playerConnection?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) })
                LaunchedEffect(isPlayingCleanMode, playerBottomSheetState.isExpanded, playerConnection) {
                    if (playerConnection == null) return@LaunchedEffect
                    if (isPlayingCleanMode) {
                        if (playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.collapseSoft()
                        }
                    } else if (!playerBottomSheetState.isExpanded && !playerBottomSheetState.isDismissed) {
                        delay(2500L)
                        if (!playerConnection.isPlaying.value && !playerBottomSheetState.isExpanded) {
                            playerBottomSheetState.dismiss()
                        }
                    }
                }

                DisposableEffect(playerConnection, playerBottomSheetState) {
                    val player = playerConnection?.player ?: return@DisposableEffect onDispose { }
                    val listener = object : Player.Listener {
                        override fun onMediaItemTransition(
                            mediaItem: MediaItem?,
                            reason: Int,
                        ) {
                            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
                                mediaItem != null &&
                                playerBottomSheetState.isDismissed
                            ) {
                                playerBottomSheetState.collapseSoft()
                            }
                        }
                    }
                    player.addListener(listener)
                    onDispose {
                        player.removeListener(listener)
                    }
                }

                var shouldShowTopBar by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(navBackStackEntry) {
                    val route = navBackStackEntry?.destination?.route
                    shouldShowTopBar = route in topLevelScreens &&
                        route != "settings" &&
                        route != Screens.Search.route &&
                        route != Screens.Profile.route
                }

                val coroutineScope = rememberCoroutineScope()
                var sharedSong: SongItem? by remember {
                    mutableStateOf(null)
                }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    if (pendingIntent != null) {
                        pendingIntent?.let { handleDeepLinkIntent(it, navController) }
                        pendingIntent = null
                    } else {
                        handleDeepLinkIntent(intent, navController)
                    }
                }

                DisposableEffect(Unit) {
                    val listener = Consumer<Intent> { intent ->
                        handleDeepLinkIntent(intent, navController)
                    }

                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }

                val currentTitleRes = remember(navBackStackEntry) {
                    when (navBackStackEntry?.destination?.route) {
                        Screens.Home.route -> R.string.home
                        Screens.Search.route -> R.string.search
                        Screens.Library.route -> R.string.filter_library
                        Screens.Tools.route -> R.string.tools_tab
                        "listen_together" -> R.string.together
                        else -> null
                    }
                }

                var showAccountDialog by remember { mutableStateOf(false) }
                var showProfilePopover by remember { mutableStateOf(false) }
                var showSplashOverlay by rememberSaveable { mutableStateOf(!com.ikyvortex.vortexmusic.auth.GoogleAuthManager.skipNextColdSplash) }
                var isBottomChromeCollapsed by remember { mutableStateOf(false) }

                LaunchedEffect(currentRoute, playerBottomSheetState.isExpanded) {
                    isBottomChromeCollapsed = false
                }

                val bottomChromeCollapseProgress by animateFloatAsState(
                    targetValue = if (isBottomChromeCollapsed && !playerBottomSheetState.isExpanded) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = 340f
                    ),
                    label = "bottomChromeCollapseProgress"
                )

                val bottomChromeNestedScroll = remember {
                    object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                        override fun onPreScroll(
                            available: androidx.compose.ui.geometry.Offset,
                            source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
                        ): androidx.compose.ui.geometry.Offset {
                            val dy = available.y
                            if (dy < -10f && !isBottomChromeCollapsed) {
                                isBottomChromeCollapsed = true
                            } else if (dy > 10f && isBottomChromeCollapsed) {
                                isBottomChromeCollapsed = false
                            }
                            return androidx.compose.ui.geometry.Offset.Zero
                        }
                    }
                }
                var showDynamicIslandDialog by rememberSaveable { mutableStateOf(false) }
                val (dynamicIslandAutoMode, _) = rememberPreference(
                    com.ikyvortex.vortexmusic.constants.DynamicIslandAutoEnableOnStartKey,
                    defaultValue = true
                )
                val (dynamicIslandEnabled, _) = rememberPreference(
                    com.ikyvortex.vortexmusic.constants.DynamicIslandEnabledKey,
                    defaultValue = false
                )
                val (dynamicIslandDismissed, onDynamicIslandDismissedChange) = rememberPreference(
                    com.ikyvortex.vortexmusic.constants.DynamicIslandDismissedKey,
                    defaultValue = false
                )

                val baseBg = if (useDarkTheme) VortexObsidianGlass.ObsidianBg else Color.White

                CompositionLocalProvider(
                    com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme provides appLogoTheme,
                    LocalDatabase provides database,
                    LocalContentColor provides if (useDarkTheme) Color.White else Color(0xFF0A0C10),
                    LocalPlayerConnection provides playerConnection,
                    LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    LocalDownloadUtil provides downloadUtil,
                    LocalShimmerTheme provides ShimmerTheme,
                    LocalSyncUtils provides syncUtils,
                    LocalListenTogetherManager provides listenTogetherManager,
                    LocalHardwareIntegrationManager provides hardwareIntegrationManager,
                    LocalVoiceCommandController provides voiceCommandController,
                    com.ikyvortex.vortexmusic.ui.screens.story.LocalAppExperienceMode provides activeExperienceMode,
                    com.ikyvortex.vortexmusic.ui.screens.story.LocalOpenModeMenu provides { showModeSwitcherPopup = true },
                    com.ikyvortex.vortexmusic.ui.screens.story.LocalExpandMusicPlayer provides { playerBottomSheetState.expandSoft() },
                ) {

                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            AnimatedVisibility(
                                visible = shouldShowTopBar,
                                enter = fadeIn(animationSpec = tween(durationMillis = 300)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 200))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.background.copy(
                                                alpha = if (useDarkTheme) 0.92f else 0.95f
                                            )
                                        )
                                        .windowInsetsPadding(
                                            WindowInsets.systemBars.only(WindowInsetsSides.Top)
                                        )
                                        .windowInsetsPadding(
                                            if (showRail) {
                                                WindowInsets(left = NavigationBarHeight)
                                                    .add(cutoutInsets.only(WindowInsetsSides.Start))
                                            } else {
                                                cutoutInsets.only(WindowInsetsSides.Start + WindowInsetsSides.End)
                                            }
                                        )
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Kiri: Logo vektor modern Vortex + "VORTEX Music"
                                        com.ikyvortex.vortexmusic.ui.component.VortexTopBarBrand(
                                            logoTheme = appLogoTheme,
                                            modifier = Modifier.clickable(
                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                if (currentRoute == Screens.Home.route) {
                                                    navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                                    coroutineScope.launch {
                                                        topAppBarScrollBehavior.state.resetHeightOffset()
                                                    }
                                                } else {
                                                    val startDestId = navController.graph.startDestinationId
                                                    navController.navigate(Screens.Home.route) {
                                                        popUpTo(startDestId) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            }
                                        )

                                        // Kanan: HANYA 2 tombol lingkaran kaca gelap (Search & Avatar Profil)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val iconTint = if (useDarkTheme) Color(0xFFE2E8F0) else Color(0xFF0A0C10)
                                            val (localProfileAvatarUri, _) = rememberPreference(
                                                com.ikyvortex.vortexmusic.constants.ProfileLocalAvatarUriV2Key,
                                                defaultValue = ""
                                            )

                                            // 1. Tombol Lingkaran Kaca Gelap: Cari (Search)
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .obsidianGlassSurface(shape = CircleShape)
                                                    .clickable {
                                                        val startDestId = navController.graph.startDestinationId
                                                        navController.navigate(Screens.Search.route) {
                                                            popUpTo(startDestId) {
                                                                saveState = true
                                                            }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.search),
                                                    contentDescription = stringResource(R.string.search),
                                                    tint = iconTint,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }

                                            // 2. Tombol Lingkaran Kaca Gelap: Avatar Profil (Buka Floating Profile Popover)
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .obsidianGlassSurface(
                                                        shape = CircleShape,
                                                        isHighlighted = showProfilePopover
                                                    )
                                                    .clickable {
                                                        showProfilePopover = !showProfilePopover
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BadgedBox(badge = {
                                                    if (latestVersionName != BuildConfig.VERSION_NAME) {
                                                        Badge()
                                                    }
                                                }) {
                                                    val avatarModel = localProfileAvatarUri.ifBlank { accountImageUrl.orEmpty() }
                                                    if (avatarModel.isNotBlank()) {
                                                        AsyncImage(
                                                            model = avatarModel,
                                                            contentDescription = stringResource(R.string.account),
                                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(26.dp)
                                                                .clip(CircleShape)
                                                        )
                                                    } else {
                                                        Icon(
                                                            painter = painterResource(R.drawable.account),
                                                            contentDescription = stringResource(R.string.account),
                                                            tint = iconTint,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            val onNavItemClick: (Screens, Boolean) -> Unit = remember(navController, coroutineScope, topAppBarScrollBehavior, playerBottomSheetState) {
                                { screen: Screens, _: Boolean ->
                                    if (playerBottomSheetState.isExpanded) {
                                        playerBottomSheetState.collapseSoft()
                                    }

                                    val actualRoute = navController.currentBackStackEntry?.destination?.route
                                    if (actualRoute == screen.route) {
                                        navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                        coroutineScope.launch {
                                            topAppBarScrollBehavior.state.resetHeightOffset()
                                        }
                                    } else {
                                        val startRoute = navController.graph.startDestinationRoute ?: Screens.Home.route
                                        if (screen.route == startRoute) {
                                            if (!navController.popBackStack(startRoute, inclusive = false)) {
                                                navController.navigate(startRoute) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        inclusive = true
                                                    }
                                                    launchSingleTop = true
                                                }
                                            }
                                        } else {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }
                            }

                            val navBarTotalHeight = bottomInset + NavigationBarHeight

                            if (!showRail && currentRoute != "wrapped") {
                                val sheetProgress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                val effectiveNavCollapse = if (shouldShowNavigationBar) {
                                    (bottomChromeCollapseProgress * (1f - sheetProgress)).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                val miniDropTarget = navPadding + (if (useNewMiniPlayerDesign) MiniPlayerBottomSpacing else 0.dp)

                                Box(modifier = Modifier.graphicsLayer { clip = false }) {
                                    // Frosted scrim di belakang MiniPlayer + navigasi Bubble Glass agar konten
                                    // daftar (mis. "Pilihan cepat" / "Putar semua") tidak tembus mengganggu keterbacaan.
                                    if (shouldShowNavigationBar) {
                                        val scrimBase = MaterialTheme.colorScheme.background
                                        val scrimHeight = bottomInset + NavigationBarHeight +
                                            (if (!playerBottomSheetState.isDismissed) MiniPlayerHeight else 0.dp) + 34.dp
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(scrimHeight)
                                                .graphicsLayer {
                                                    alpha = (1f - sheetProgress * 4f).coerceIn(0f, 1f) *
                                                        (1f - effectiveNavCollapse * 0.6f)
                                                }
                                                .background(
                                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color.Transparent,
                                                            scrimBase.copy(alpha = 0.82f),
                                                            scrimBase.copy(alpha = 0.96f)
                                                        )
                                                    )
                                                )
                                        )
                                    }
                                    BottomSheetPlayer(
                                        state = playerBottomSheetState,
                                        navController = navController,
                                        pureBlack = pureBlack,
                                        bottomBarCollapseProgress = effectiveNavCollapse,
                                        slimNav = slimNav,
                                        modifier = Modifier.graphicsLayer {
                                            if (effectiveNavCollapse > 0.001f) {
                                                // Gaya Antidop: MiniPlayer turun bersama navigasi (slide down + fade out)
                                                translationY = (navBarTotalHeight.toPx() + MiniPlayerHeight.toPx()) * effectiveNavCollapse
                                                alpha = (1f - effectiveNavCollapse).coerceIn(0f, 1f)
                                            }
                                        }
                                    )

                                    AppNavigationBar(
                                        navigationItems = navigationItems,
                                        currentRoute = currentRoute,
                                        onItemClick = onNavItemClick,
                                        pureBlack = pureBlack,
                                        slimNav = slimNav,
                                        dragTransitionState = navDragTransitionState,
                                        collapseProgress = effectiveNavCollapse,
                                        onExpandCollapsedNav = { isBottomChromeCollapsed = false },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .height(bottomInset + navPadding)
                                            .graphicsLayer {
                                                clip = false
                                                val navBarHeightPx = navigationBarHeight.toPx()
                                                val totalHeightPx = navBarTotalHeight.toPx()

                                                if (navBarHeightPx == 0f) {
                                                    translationY = totalHeightPx
                                                    alpha = 0f
                                                } else {
                                                    val progress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                                    val slideOffset = totalHeightPx * progress
                                                    val hideOffset = totalHeightPx * (1 - navBarHeightPx / NavigationBarHeight.toPx())
                                                    // Gaya Antidop: saat scroll ke bawah, navigasi turun halus + memudar
                                                    translationY = slideOffset + hideOffset + totalHeightPx * effectiveNavCollapse
                                                    alpha = (1f - effectiveNavCollapse).coerceIn(0f, 1f)
                                                }
                                            }
                                    )
                                }
                            } else {
                                if (currentRoute != "wrapped") {
                                    BottomSheetPlayer(
                                        state = playerBottomSheetState,
                                        navController = navController,
                                        pureBlack = pureBlack
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .height(bottomInsetDp)
                                        .graphicsLayer {
                                            val progress = playerBottomSheetState.progress
                                            alpha = if (progress > 0f || (useNewMiniPlayerDesign && !shouldShowNavigationBar)) 0f else 1f
                                        }
                                        .background(baseBg)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(bottomChromeNestedScroll)
                            .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            val onRailItemClick: (Screens, Boolean) -> Unit = remember(navController, coroutineScope, topAppBarScrollBehavior, playerBottomSheetState) {
                                { screen: Screens, _: Boolean ->
                                    if (playerBottomSheetState.isExpanded) {
                                        playerBottomSheetState.collapseSoft()
                                    }

                                    val actualRoute = navController.currentBackStackEntry?.destination?.route
                                    if (actualRoute == screen.route) {
                                        navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                                        coroutineScope.launch {
                                            topAppBarScrollBehavior.state.resetHeightOffset()
                                        }
                                    } else {
                                        val startRoute = navController.graph.startDestinationRoute ?: Screens.Home.route
                                        if (screen.route == startRoute) {
                                            if (!navController.popBackStack(startRoute, inclusive = false)) {
                                                navController.navigate(startRoute) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        inclusive = true
                                                    }
                                                    launchSingleTop = true
                                                }
                                            }
                                        } else {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    }
                                }
                            }

                            if (showRail && currentRoute != "wrapped") {
                                AppNavigationRail(
                                    navigationItems = navigationItems,
                                    currentRoute = currentRoute,
                                    onItemClick = onRailItemClick,
                                    pureBlack = pureBlack,
                                )
                            }

                            val rawFingerSubSlotOffset = if (navDragTransitionState.isDragging && shouldShowNavigationBar) {
                                (navDragTransitionState.activeSlotIndex.toFloat() - navDragTransitionState.fractionalIndex)
                                    .coerceIn(-1f, 1f)
                            } else {
                                0f
                            }
                            val animatedFingerSubSlotOffset by animateFloatAsState(
                                targetValue = rawFingerSubSlotOffset,
                                animationSpec = if (navDragTransitionState.isDragging) {
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessHigh
                                    )
                                } else {
                                    spring(
                                        dampingRatio = 0.78f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                },
                                label = "navFingerViewportOffset"
                            )

                            val resolveTabIndex: (String?) -> Int = remember(navigationItems) {
                                { route ->
                                    if (route == null) {
                                        -1
                                    } else {
                                        navigationItems.indexOfFirst { item ->
                                            item.route == route ||
                                                (item.route == Screens.Search.route && (route.startsWith("search/") || route == "search_input")) ||
                                                route.startsWith("${item.route}/")
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        val offsetFraction = animatedFingerSubSlotOffset
                                        if (kotlin.math.abs(offsetFraction) > 0.001f) {
                                            translationX = offsetFraction * size.width * 0.14f
                                            val depthScale = 1f - kotlin.math.abs(offsetFraction) * 0.022f
                                            scaleX = depthScale
                                            scaleY = depthScale
                                        }
                                    }
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                        NavigationTab.HOME -> Screens.Home
                                        NavigationTab.LIBRARY -> Screens.Library
                                        NavigationTab.PROFILE -> Screens.Profile
                                        else -> Screens.Home
                                    }.route,
                                    enterTransition = {
                                        val targetIdx = resolveTabIndex(targetState.destination.route)
                                        val initialIdx = resolveTabIndex(initialState.destination.route)

                                        if (targetIdx != -1 && initialIdx != -1 && targetIdx != initialIdx) {
                                            val direction = if (targetIdx > initialIdx) 1 else -1
                                            slideInHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = 0.82f,
                                                    stiffness = 430f
                                                ),
                                                initialOffsetX = { fullWidth -> (fullWidth * 0.28f * direction).toInt() }
                                            ) + fadeIn(
                                                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                                            ) + scaleIn(
                                                initialScale = 0.965f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.82f,
                                                    stiffness = 430f
                                                )
                                            )
                                        } else {
                                            slideInHorizontally(
                                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                                initialOffsetX = { it / 7 }
                                            ) + fadeIn(tween(200))
                                        }
                                    },
                                    exitTransition = {
                                        val initialIdx = resolveTabIndex(initialState.destination.route)
                                        val targetIdx = resolveTabIndex(targetState.destination.route)

                                        if (targetIdx != -1 && initialIdx != -1 && targetIdx != initialIdx) {
                                            val direction = if (targetIdx > initialIdx) -1 else 1
                                            slideOutHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = 430f
                                                ),
                                                targetOffsetX = { fullWidth -> (fullWidth * 0.24f * direction).toInt() }
                                            ) + fadeOut(
                                                animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing)
                                            ) + scaleOut(
                                                targetScale = 0.965f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = 430f
                                                )
                                            )
                                        } else {
                                            slideOutHorizontally(
                                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                                targetOffsetX = { -it / 8 }
                                            ) + fadeOut(tween(180))
                                        }
                                    },
                                    popEnterTransition = {
                                        val targetIdx = resolveTabIndex(targetState.destination.route)
                                        val initialIdx = resolveTabIndex(initialState.destination.route)

                                        if (targetIdx != -1 && initialIdx != -1 && targetIdx != initialIdx) {
                                            val direction = if (targetIdx > initialIdx) 1 else -1
                                            slideInHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = 0.82f,
                                                    stiffness = 430f
                                                ),
                                                initialOffsetX = { fullWidth -> (fullWidth * 0.28f * direction).toInt() }
                                            ) + fadeIn(
                                                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                                            ) + scaleIn(
                                                initialScale = 0.965f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.82f,
                                                    stiffness = 430f
                                                )
                                            )
                                        } else {
                                            slideInHorizontally(
                                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                                initialOffsetX = { -it / 7 }
                                            ) + fadeIn(tween(200))
                                        }
                                    },
                                    popExitTransition = {
                                        val initialIdx = resolveTabIndex(initialState.destination.route)
                                        val targetIdx = resolveTabIndex(targetState.destination.route)

                                        if (targetIdx != -1 && initialIdx != -1 && targetIdx != initialIdx) {
                                            val direction = if (targetIdx > initialIdx) -1 else 1
                                            slideOutHorizontally(
                                                animationSpec = spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = 430f
                                                ),
                                                targetOffsetX = { fullWidth -> (fullWidth * 0.24f * direction).toInt() }
                                            ) + fadeOut(
                                                animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing)
                                            ) + scaleOut(
                                                targetScale = 0.965f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.84f,
                                                    stiffness = 430f
                                                )
                                            )
                                        } else {
                                            slideOutHorizontally(
                                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                                targetOffsetX = { it / 8 }
                                            ) + fadeOut(tween(180))
                                        }
                                    },
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                                ) {
                                    navigationBuilder(
                                        navController = navController,
                                        scrollBehavior = topAppBarScrollBehavior,
                                        latestVersionName = latestVersionName,
                                        activity = this@MainActivity,
                                        snackbarHostState = snackbarHostState
                                    )
                                }
                            }
                        }
                    }

                    BottomSheetMenu(
                        state = LocalMenuState.current,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    BottomSheetPage(
                        state = LocalBottomSheetPageState.current,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    if (showAccountDialog) {
                        AccountSettingsDialog(
                            navController = navController,
                            onDismiss = {
                                showAccountDialog = false
                                homeViewModel.refresh()
                            },
                            latestVersionName = latestVersionName
                        )
                    }

                    sharedSong?.let { song ->
                        playerConnection?.let {
                            Dialog(
                                onDismissRequest = { sharedSong = null },
                                properties = DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                Surface(
                                    modifier = Modifier.padding(24.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = AlertDialogDefaults.containerColor,
                                    tonalElevation = AlertDialogDefaults.TonalElevation,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        YouTubeSongMenu(
                                            song = song,
                                            navController = navController,
                                            onDismiss = { sharedSong = null },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    VoiceCommandOverlay(
                        state = voiceUiState,
                        onDismiss = { voiceCommandViewModel.dismissOverlay() },
                    )

                    if (showDynamicIslandDialog) {
                        com.ikyvortex.vortexmusic.ui.component.DynamicIslandSettingsDialog(
                            onDismiss = { showDynamicIslandDialog = false }
                        )
                    }

                    // Host Studio Video Lirik (Video Kode JS) & Poster Bergerak di root MainActivity
                    // agar tidak ikut keluar, reset, atau membatalkan export saat lagu berganti otomatis
                    com.ikyvortex.vortexmusic.tools.MotionPosterSession.activeRequest.value?.let { req ->
                        val isExporting = com.ikyvortex.vortexmusic.tools.MotionPosterSession.isExporting.value
                        androidx.compose.runtime.key(req.sessionId) {
                            Dialog(
                                onDismissRequest = {
                                    if (!isExporting) com.ikyvortex.vortexmusic.tools.MotionPosterSession.close()
                                },
                                properties = DialogProperties(
                                    usePlatformDefaultWidth = false,
                                    dismissOnBackPress = !isExporting,
                                    dismissOnClickOutside = false,
                                ),
                            ) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.background,
                                ) {
                                    com.ikyvortex.vortexmusic.tools.MotionPosterScreen(
                                        initialTitle = req.title,
                                        initialArtist = req.artist,
                                        initialThumbnailUrl = req.thumbnailUrl,
                                        initialLyrics = req.lyrics,
                                        initialAudioUri = req.audioUri,
                                        initialMediaId = req.mediaId,
                                        initialDurationMs = req.durationMs,
                                        initialStartSec = req.startSec,
                                        initialDurSec = req.durSec,
                                        codeOnly = req.codeOnly,
                                        cinemaOnly = req.cinemaOnly,
                                        onDismiss = { com.ikyvortex.vortexmusic.tools.MotionPosterSession.close() },
                                    )
                                }
                            }
                        }
                    }

                    if (showModeSwitcherPopup) {
                        com.ikyvortex.vortexmusic.ui.screens.story.AppModeSwitcherDialog(
                            currentMode = activeExperienceMode,
                            navController = navController,
                            onSelectMode = { targetMode ->
                                if (targetMode != activeExperienceMode) {
                                    onAppExperienceModePrefChange(targetMode.name)
                                }
                                if (playerBottomSheetState.isExpanded) {
                                    playerBottomSheetState.collapseSoft()
                                }
                                val destRoute = if (targetMode == com.ikyvortex.vortexmusic.webtoon.AppExperienceMode.STORY) {
                                    Screens.StoryHome.route
                                } else {
                                    Screens.Home.route
                                }
                                navController.navigate(destRoute) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = false }
                                    launchSingleTop = true
                                }
                            },
                            onOpenFullPlayer = { playerBottomSheetState.expandSoft() },
                            onDismiss = { showModeSwitcherPopup = false }
                        )
                    }

                    // Tombol pengalih Mode Musik <-> Mode Baca di tepi kiri (ringkas, tanpa Box full-screen pemblokir sentuhan)
                    com.ikyvortex.vortexmusic.ui.screens.story.ModeSwitchFloatingPill(
                        visible = !playerBottomSheetState.isExpanded && currentRoute != "wrapped" && !isStoryViewerRoute,
                        onClick = { showModeSwitcherPopup = true },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .zIndex(91f)
                    )

                    // Chat AI VMC di sisi kanan tanpa membungkus layar penuh
                    // VmcAiFloating dinonaktifkan agar tidak memasang BoxWithConstraints(fillMaxSize) pemblokir scroll

                    com.ikyvortex.vortexmusic.ui.component.DynamicIslandOverlay(
                        isPlayerExpanded = playerBottomSheetState.isExpanded,
                        onExpandPlayer = { playerBottomSheetState.expandSoft() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(100f)
                    )

                    // Floating Glass Profile Popover (muncul saat avatar pojok kanan atas diketuk)
                    com.ikyvortex.vortexmusic.ui.component.FloatingProfilePopover(
                        visible = showProfilePopover,
                        accountImageUrl = accountImageUrl,
                        onDismiss = { showProfilePopover = false },
                        onOpenProfile = {
                            val startDestId = navController.graph.startDestinationId
                            navController.navigate(Screens.Profile.route) {
                                popUpTo(startDestId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenSettings = {
                            navController.navigate("settings") {
                                launchSingleTop = true
                            }
                        },
                        onOpenLogoThemes = {
                            navController.navigate("settings/appearance/theme") {
                                launchSingleTop = true
                            }
                        },
                        modifier = Modifier.zIndex(150f)
                    )

                    // Splash / Opening Animation Overlay saat aplikasi pertama kali dibuka
                    if (showSplashOverlay) {
                        com.ikyvortex.vortexmusic.ui.component.VortexSplashOverlay(
                            logoTheme = appLogoTheme,
                            onFinished = { showSplashOverlay = false },
                            modifier = Modifier.zIndex(200f)
                        )
                    }
                }
            }
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?, navController: NavHostController) {
        if (intent == null) return

        if (intent.action == com.ikyvortex.vortexmusic.alarm.AlarmReceiver.ACTION_OPEN_ALARM) {
            intent.action = null
            handleAlarmFire()
            return
        }

        val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri() ?: return
        intent.data = null
        intent.removeExtra(Intent.EXTRA_TEXT)
        val coroutineScope = lifecycle.coroutineScope

        val listenCode = uri.getQueryParameter("code")
            ?: uri.getQueryParameter("room")
            ?: uri.pathSegments.getOrNull(1)
        val isListenLink = uri.pathSegments.firstOrNull() == "listen" || uri.host?.equals("listen", ignoreCase = true) == true
        if (!listenCode.isNullOrBlank() && isListenLink) {
            val username = dataStore.get(ListenTogetherUsernameKey, "").ifBlank { "Guest" }
            listenTogetherManager.joinRoom(listenCode, username)
            return
        }

        when (val path = uri.pathSegments.firstOrNull()) {
            "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                if (playlistId.startsWith("OLAK5uy_")) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube.albumSongs(playlistId).onSuccess { songs ->
                            songs.firstOrNull()?.album?.id?.let { browseId ->
                                withContext(Dispatchers.Main) {
                                    navController.navigate("album/$browseId")
                                }
                            }
                        }.onFailure { reportException(it) }
                    }
                } else {
                    navController.navigate("online_playlist/$playlistId")
                }
            }

            "browse" -> uri.lastPathSegment?.let { browseId ->
                navController.navigate("album/$browseId")
            }

            "channel", "c" -> uri.lastPathSegment?.let { artistId ->
                navController.navigate("artist/$artistId")
            }

            "search" -> {
                uri.getQueryParameter("q")?.let {
                    navController.navigate("search/${URLEncoder.encode(it, "UTF-8")}")
                }
            }

            else -> {
                val videoId = when {
                    path == "watch" -> uri.getQueryParameter("v")
                    uri.host == "youtu.be" -> uri.pathSegments.firstOrNull()
                    path == "play" && uri.host == "www.auramusic.site" -> uri.pathSegments.getOrNull(1)
                    (uri.scheme == "auramusic" || uri.scheme == "vortexmusic") && uri.host == "play" -> uri.pathSegments.firstOrNull()
                    else -> null
                }

                val playlistId = uri.getQueryParameter("list")

                if (videoId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube.queue(listOf(videoId), playlistId).onSuccess { queue ->
                            withContext(Dispatchers.Main) {
                                playerConnection?.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = queue.firstOrNull()?.id, playlistId = playlistId),
                                        queue.firstOrNull()?.toMediaMetadata()
                                    )
                                )
                            }
                        }.onFailure {
                            reportException(it)
                        }
                    }
                } else if (playlistId != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        YouTube.queue(null, playlistId).onSuccess { queue ->
                            val firstItem = queue.firstOrNull()
                            withContext(Dispatchers.Main) {
                                playerConnection?.playQueue(
                                    YouTubeQueue(
                                        WatchEndpoint(videoId = firstItem?.id, playlistId = playlistId),
                                        firstItem?.toMediaMetadata()
                                    )
                                )
                            }
                        }.onFailure {
                            reportException(it)
                        }
                    }
                }
            }
        }
    }

    private fun handleAlarmFire() {
        val ds = dataStore
        val csv = ds.get(com.ikyvortex.vortexmusic.constants.AlarmSongIdsKey, "")
        val songIds = csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (songIds.isEmpty()) return
        val shuffle = ds.get(com.ikyvortex.vortexmusic.constants.AlarmShuffleKey, false)

        lifecycle.coroutineScope.launch(Dispatchers.IO) {
            val songs = database.getSongsByIds(songIds)
            val ordered = if (shuffle) songs.shuffled() else songs
            val mediaItems = ordered.map { it.toMediaItem() }
            if (mediaItems.isEmpty()) return@launch
            withContext(Dispatchers.Main) {
                var attempts = 0
                while (playerConnection == null && attempts < 30) {
                    delay(100)
                    attempts++
                }
                playerConnection?.playQueue(
                    com.ikyvortex.vortexmusic.playback.queues.ListQueue(
                        title = getString(R.string.alarm_title),
                        items = mediaItems,
                        startIndex = 0,
                        position = 0L,
                    )
                )
            }
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            window.statusBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            window.navigationBarColor = (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalPlayerConnection = staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalListenTogetherManager = staticCompositionLocalOf<com.ikyvortex.vortexmusic.listentogether.ListenTogetherManager?> { null }
val LocalHardwareIntegrationManager = staticCompositionLocalOf<com.ikyvortex.vortexmusic.hardware.HardwareIntegrationManager?> { null }
val LocalIsPlayerExpanded = compositionLocalOf { false }
