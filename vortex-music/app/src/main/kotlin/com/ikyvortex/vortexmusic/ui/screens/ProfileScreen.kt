/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens

import androidx.compose.material3.MaterialTheme

import androidx.compose.ui.graphics.luminance
import com.ikyvortex.vortexmusic.streak.DailyMissionManager
import com.ikyvortex.vortexmusic.streak.DailyMissionMetric
import com.ikyvortex.vortexmusic.streak.DailyMissionProgressItem
import com.ikyvortex.vortexmusic.streak.DailyMissionUiState
import com.ikyvortex.vortexmusic.ui.screens.Screens

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.ikyvortex.vortexmusic.ui.theme.softProfileCard
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.ikyvortex.vortexmusic.utils.dataStore
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ikyvortex.innertube.models.WatchEndpoint
import com.ikyvortex.innertube.utils.parseCookieString
import com.ikyvortex.vortexmusic.LocalDatabase
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.AccountChannelHandleKey
import com.ikyvortex.vortexmusic.constants.AccountNameKey
import com.ikyvortex.vortexmusic.constants.InnerTubeCookieKey
import com.ikyvortex.vortexmusic.constants.ProfileLocalAvatarUriV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalBannerIsVideoKey
import com.ikyvortex.vortexmusic.constants.ProfileLocalBannerUriKey
import com.ikyvortex.vortexmusic.constants.ProfileLocalBioV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalHandleV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalNameV2Key
import com.ikyvortex.vortexmusic.playback.queues.YouTubeQueue
import com.ikyvortex.vortexmusic.streak.DeveloperRealtimeManager
import com.ikyvortex.vortexmusic.streak.GifDownloadStatus
import com.ikyvortex.vortexmusic.streak.LevelGifManager
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import com.ikyvortex.vortexmusic.streak.MusicJourneyState
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.streak.StreakTier
import com.ikyvortex.vortexmusic.streak.SummaryPeriodFilter
import com.ikyvortex.vortexmusic.streak.TopSongStatItem
import com.ikyvortex.vortexmusic.ui.component.DynamicIslandSettingsDialog
import com.ikyvortex.vortexmusic.ui.component.LevelEmblemIcon
import com.ikyvortex.vortexmusic.ui.component.LevelUpCelebrationDialog
import com.ikyvortex.vortexmusic.ui.component.ProfileShareCanvasData
import com.ikyvortex.vortexmusic.ui.component.ProfileShareCanvasDialog
import com.ikyvortex.vortexmusic.ui.component.StreakDetailModalDialog
import com.ikyvortex.vortexmusic.ui.component.StreakFlameIcon
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun formatDotNumber(value: Int): String {
    return NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)
}

private suspend fun copyPickedMediaToInternalFile(
    context: Context,
    sourceUri: Uri,
    targetPrefix: String,
): Pair<String, Boolean>? = withContext(Dispatchers.IO) {
    runCatching {
        val mime = context.contentResolver.getType(sourceUri).orEmpty().lowercase(Locale.ROOT)
        val pathLower = sourceUri.toString().lowercase(Locale.ROOT)
        val isVideo = mime.startsWith("video/") ||
            pathLower.endsWith(".mp4") ||
            pathLower.endsWith(".webm") ||
            pathLower.endsWith(".mkv") ||
            pathLower.endsWith(".mov")

        val ext = if (isVideo) "mp4" else "jpg"
        val fixedFile = File(context.filesDir, "${targetPrefix}.$ext")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            fixedFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null

        val fileUriString = Uri.fromFile(fixedFile).buildUpon()
            .appendQueryParameter("t", System.currentTimeMillis().toString())
            .build()
            .toString()
        fileUriString to isVideo
    }.getOrNull()
}

@Composable
fun ProfileScreen(
    navController: NavController,
) {
    com.ikyvortex.vortexmusic.ui.theme.SoftMap.active = com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme.current
    com.ikyvortex.vortexmusic.ui.theme.SoftMap.light = !com.ikyvortex.vortexmusic.ui.theme.SoftMap.active &&
        androidx.compose.material3.MaterialTheme.colorScheme.surface.let { 0.2126f * it.red + 0.7152f * it.green + 0.0722f * it.blue } > 0.5f
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val database = LocalDatabase.current

    LaunchedEffect(Unit) {
        StreakManager.ensureInitialized(context)
        MusicJourneyManager.ensureInitialized(context)
    }

    val streakState by StreakManager.state.collectAsState()
    val journeyState by MusicJourneyManager.state.collectAsState()
    val dbSongs by database.mostPlayedSongs(fromTimeStamp = 0L, limit = 10).collectAsState(initial = emptyList())

    var localName by rememberPreference(ProfileLocalNameV2Key, defaultValue = "User")
    var localHandle by rememberPreference(ProfileLocalHandleV2Key, defaultValue = "@user")
    var localBio by rememberPreference(ProfileLocalBioV2Key, defaultValue = "Belum ada bio")
    var localAvatarUri by rememberPreference(ProfileLocalAvatarUriV2Key, defaultValue = "")
    var localBannerUri by rememberPreference(ProfileLocalBannerUriKey, defaultValue = "")
    var localBannerIsVideo by rememberPreference(ProfileLocalBannerIsVideoKey, defaultValue = false)

    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, defaultValue = "")
    val accountName by rememberPreference(AccountNameKey, defaultValue = "")
    val accountHandle by rememberPreference(AccountChannelHandleKey, defaultValue = "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val displayName = remember(localName, accountName, isLoggedIn) {
        when {
            localName.isNotBlank() && localName != "User" -> localName
            isLoggedIn && accountName.isNotBlank() -> accountName
            localName.isNotBlank() -> localName
            else -> "User"
        }
    }
    val displayHandle = remember(localHandle, accountHandle, isLoggedIn) {
        val raw = when {
            localHandle.isNotBlank() && localHandle != "@user" -> localHandle
            isLoggedIn && accountHandle.isNotBlank() -> accountHandle
            localHandle.isNotBlank() -> localHandle
            else -> "@user"
        }
        if (raw.startsWith("@")) raw else "@$raw"
    }

    val bannerMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = copyPickedMediaToInternalFile(context, uri, "profile_banner_media")
                if (saved != null) {
                    localBannerUri = saved.first
                    localBannerIsVideo = saved.second
                    DeveloperRealtimeManager.syncMediaChangeIfDeveloper(
                        context = context,
                        avatarLocalUri = localAvatarUri,
                        bannerLocalUri = saved.first,
                        bannerIsVideo = saved.second,
                    )
                    Toast.makeText(
                        context,
                        if (saved.second) context.getString(R.string.profile_banner_video_applied) else context.getString(R.string.profile_banner_photo_applied),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    localBannerUri = uri.toString()
                    localBannerIsVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
                }
            }
        }
    }

    val exportAllStatsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val ok = MusicJourneyManager.exportAllStatsToUri(context, uri)
                Toast.makeText(
                    context,
                    if (ok) context.getString(R.string.profile_stats_export_success) else context.getString(R.string.profile_stats_export_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importAllStatsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val ok = MusicJourneyManager.importAllStatsFromUri(context, uri)
                Toast.makeText(
                    context,
                    if (ok) context.getString(R.string.profile_stats_import_success) else context.getString(R.string.profile_stats_import_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val mergedTopSongs = remember(journeyState.topSongs, dbSongs) {
        val list = journeyState.topSongs.toMutableList()
        dbSongs.forEach { song ->
            if (song.song.totalPlayTime > 0L) {
                val exists = list.any {
                    it.songId == song.id || it.title.equals(song.song.title, ignoreCase = true)
                }
                if (!exists) {
                    list.add(
                        TopSongStatItem(
                            songId = song.id,
                            title = song.song.title,
                            artist = song.artists.joinToString(", ") { it.name }.ifBlank { "Artis" },
                            playCount = (song.song.totalPlayTime / 180_000L).toInt().coerceAtLeast(1),
                            listeningSeconds = (song.song.totalPlayTime / 1000L).coerceAtLeast(30L),
                            thumbnailUrl = song.song.thumbnailUrl,
                        )
                    )
                }
            }
        }
        list.sortedByDescending { it.playCount }.take(10)
    }

    val topSong = mergedTopSongs.firstOrNull()

    var showEditProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showLevelModal by rememberSaveable { mutableStateOf(false) }
    var showLevelUpCelebration by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(Unit) {
        MusicJourneyManager.levelUpEvent.collect { (from, to) ->
            showLevelUpCelebration = from to to
        }
    }
    var showStreakModal by rememberSaveable { mutableStateOf(false) }
    var showDailyRecordModal by rememberSaveable { mutableStateOf(false) }
    var showMonthlyRecordModal by rememberSaveable { mutableStateOf(false) }
    var showListeningDetailModal by rememberSaveable { mutableStateOf(false) }
    var showTopSongsModal by rememberSaveable { mutableStateOf(false) }
    var showQuickToolsSheet by rememberSaveable { mutableStateOf(false) }
    var showDynamicIslandDialog by rememberSaveable { mutableStateOf(false) }
    var showShareCanvasDialog by rememberSaveable { mutableStateOf(false) }
    var selectedPeriod by rememberSaveable { mutableStateOf(SummaryPeriodFilter.ALL) }

    // Akun developer (ikyvortex12@gmail.com): tampilkan statistik 999+ dan Level 10 – Ikon Musik
    val profileEmailPref by remember {
        context.dataStore.data.map { it[com.ikyvortex.vortexmusic.constants.AccountEmailKey] }
    }.collectAsState(initial = null)
    val isDeveloperAccount = com.ikyvortex.vortexmusic.constants.DeveloperDetector.isDeveloper(profileEmailPref)
    val effectiveStreakDays = if (isDeveloperAccount) maxOf(streakState.currentStreak, 999) else streakState.currentStreak
    val levelSpec = journeyState.levelSpec
    val dailyMissionsState by MusicJourneyManager.dailyMissions.collectAsState()
    val dailyMissionV2State by DailyMissionManager.state.collectAsState()
    LaunchedEffect(levelSpec.level) {
        DailyMissionManager.ensureInitialized(context, levelSpec.level)
        DailyMissionManager.syncActiveLevel(context, levelSpec.level)
    }
    val (periodSeconds, periodSongs) = remember(journeyState, selectedPeriod) {
        journeyState.summaryForPeriod(selectedPeriod)
    }
    val periodHours = (periodSeconds / 3600L).toInt()
    val periodMinutes = ((periodSeconds % 3600L) / 60L).toInt()

    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

    val cardBgBrush = Brush.verticalGradient(
        colors = listOf(
            com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF111318L), // PROFILE_QUIET_V1
            com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0D0F13L),
        )
    )
    val cardBorderBrush = Brush.linearGradient(
        colors = listOf(
            com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.10f),
            com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.05f),
            com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.08f),
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.screenBg(0xFF050507))
            .drawBehind {
                val w = size.width
                val h = size.height

                val wavePath = Path().apply {
                    moveTo(0f, h * 0.18f)
                    cubicTo(
                        w * 0.35f, h * 0.12f,
                        w * 0.55f, h * 0.02f,
                        w * 0.72f, 0f
                    )
                    lineTo(w, 0f)
                    lineTo(w, h * 0.28f)
                    cubicTo(
                        w * 0.65f, h * 0.22f,
                        w * 0.30f, h * 0.26f,
                        0f, h * 0.18f
                    )
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.035f),
                            Color.Transparent,
                        )
                    )
                )
            }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                .testTag("profile_lazy_column"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomPadding + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "profile_top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileWaveformLogoIcon(modifier = Modifier.size(32.dp))
                        Text(
                            text = stringResource(R.string.profile),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                            letterSpacing = (-0.3).sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF14151AL), CircleShape)
                                .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f), CircleShape)
                                .clickable { showQuickToolsSheet = true }
                                .testTag("profile_quick_tools_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.history),
                                contentDescription = stringResource(R.string.profile_quick_tools_cd),
                                tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.9f),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF14151AL), CircleShape)
                                .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f), CircleShape)
                                .clickable { navController.navigate("settings") }
                                .testTag("profile_settings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileGearIcon(modifier = Modifier.size(20.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF14151AL), CircleShape)
                                .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f), CircleShape)
                                .clickable { showShareCanvasDialog = true }
                                .testTag("profile_share_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.share),
                                contentDescription = stringResource(R.string.profile_share_stats_cd),
                                tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            item(key = "profile_identity_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF151821), Color(0xFF0B0C10))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .border(0.8.dp, cardBorderBrush, RoundedCornerShape(22.dp))
                        .testTag("profile_banner_container")
                ) {
                    if (localBannerUri.isNotBlank()) {
                        if (localBannerIsVideo) {
                            LoopingVideoBanner(
                                videoUriString = localBannerUri,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(22.dp))
                            )
                        } else {
                            AsyncImage(
                                model = localBannerUri,
                                contentDescription = "Banner Profil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(22.dp))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.30f),
                                            Color(0xB808090D),
                                            Color(0xE608090D)
                                        )
                                    )
                                )
                        )
                    } else {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val vinylCenter = Offset(w * 0.92f, h * 0.50f)
                            val maxVinylRadius = w * 0.42f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.02f),
                                        Color.Transparent
                                    ),
                                    center = vinylCenter,
                                    radius = maxVinylRadius
                                ),
                                radius = maxVinylRadius,
                                center = vinylCenter
                            )
                            for (ring in 1..6) {
                                val r = maxVinylRadius * (0.30f + ring * 0.11f)
                                drawCircle(
                                    color = Color.White.copy(alpha = if (ring % 2 == 0) 0.08f else 0.04f),
                                    radius = r,
                                    center = vinylCenter,
                                    style = Stroke(width = if (ring == 3) 2.dp.toPx() else 1.dp.toPx())
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF0A0C10).copy(alpha = 0.72f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                                .clickable {
                                    bannerMediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }
                                .padding(8.dp)
                                .testTag("profile_upload_banner_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.edit),
                                    contentDescription = "Upload Banner Foto atau Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 58.dp, bottom = 30.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(106.dp)
                                .clickable { showEditProfileDialog = true }
                                .testTag("profile_avatar_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.2.dp,
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.White,
                                                Color(0xFFB8C0CC),
                                                Color.White
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF14161C)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (localAvatarUri.isNotBlank()) {
                                    AsyncImage(
                                        model = localAvatarUri,
                                        contentDescription = "Avatar Profil",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    EmptyAvatarSilhouetteIcon(
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 2.dp, bottom = 2.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A1C22), CircleShape)
                                    .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable { showEditProfileDialog = true }
                                    .testTag("profile_edit_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.edit),
                                    contentDescription = stringResource(R.string.profile_edit_title),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showEditProfileDialog = true }
                        ) {
                            Text(
                                text = displayName,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = (-0.4).sp,
                                lineHeight = 28.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayHandle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFD0D5E0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                VerifiedSealBadgeIcon(modifier = Modifier.size(17.dp))
                                LevelEmblemIcon(
                                    level = journeyState.levelSpec.level,
                                    staticResId = journeyState.levelSpec.drawableResId,
                                    contentDescription = "Badge Level ${journeyState.levelSpec.level}",
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable { showLevelModal = true },
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = if (localBio.isBlank() || localBio == "Belum ada bio") stringResource(R.string.profile_no_bio) else localBio,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFA0A6B4),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "profile_level_card") {
                val logoAccent = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current.primaryColor
                val animatedXpProgress by animateFloatAsState(
                    targetValue = journeyState.xpProgressFraction,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "profileXpProgress"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .softProfileCard(cardBgBrush, RoundedCornerShape(20.dp), 20.dp)
                        .border(0.8.dp, cardBorderBrush, RoundedCornerShape(20.dp))
                        .clickable { showLevelModal = true }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag("profile_level_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LevelEmblemIcon(
                            level = levelSpec.level,
                            staticResId = levelSpec.drawableResId,
                            contentDescription = "Level ${levelSpec.level}",
                            modifier = Modifier.size(68.dp),
                            contentScale = ContentScale.Fit
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.profile_level_label, levelSpec.level),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFD0D5E0L),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = levelSpec.title,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Icon(
                                    painter = painterResource(R.drawable.navigate_next),
                                    contentDescription = "Lihat Level",
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.72f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = levelSpec.subtitle,
                                fontSize = 12.sp,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(9.dp)
                                        .clip(CircleShape)
                                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.10f))
                                ) {
                                    if (animatedXpProgress > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedXpProgress)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(
                                                            logoAccent.copy(alpha = 0.82f),
                                                            logoAccent
                                                        )
                                                    )
                                                )
                                        )
                                    }
                                }

                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        ) {
                                            append(formatDotNumber(journeyState.xp))
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 11.5.sp
                                            )
                                        ) {
                                            append(" / ${formatDotNumber(journeyState.xpTargetForCurrentBanner)} XP")
                                        }
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

            }
// Misi Harian dipindahkan ke dalam dialog Level Musik


            item(key = "profile_records_row") {
                val activeTier = StreakTier.fromStreak(effectiveStreakDays)
                val activeFlameVisual = activeTier.toVisual()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .softProfileCard(cardBgBrush, RoundedCornerShape(18.dp), 18.dp)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            activeFlameVisual.glowColor.copy(
                                                alpha = if (effectiveStreakDays > 0) 0.10f else 0.03f
                                            ),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.28f, size.height * 0.35f),
                                        radius = size.width * 0.72f
                                    ),
                                    radius = size.width * 0.72f,
                                    center = Offset(size.width * 0.28f, size.height * 0.35f)
                                )
                            }
                            .border(0.8.dp, cardBorderBrush, RoundedCornerShape(18.dp))
                            .clickable { showStreakModal = true }
                            .padding(horizontal = 9.dp, vertical = 11.dp)
                            .testTag("profile_streak_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                StreakFlameIcon(
                                    flame = activeFlameVisual,
                                    size = 30.dp,
                                    animated = true,
                                    animationTriggerToken = streakState.animationTriggerToken
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.streak_label),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (effectiveStreakDays >= 999) "999+ Hari" else stringResource(R.string.streak_days_count, effectiveStreakDays),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MiniColorfulFlameIcon(
                                    flameColor = if (effectiveStreakDays > 0) activeFlameVisual.midColor else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF94A3B8L),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (effectiveStreakDays == 0) stringResource(R.string.profile_start_listening) else stringResource(R.string.profile_keep_listening),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .softProfileCard(cardBgBrush, RoundedCornerShape(18.dp), 18.dp)
                            .border(0.8.dp, cardBorderBrush, RoundedCornerShape(18.dp))
                            .clickable { showDailyRecordModal = true }
                            .padding(horizontal = 9.dp, vertical = 11.dp)
                            .testTag("profile_daily_record_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                MonochromeClockIcon(modifier = Modifier.size(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.profile_daily_record),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isDeveloperAccount) "999+ Jam" else journeyState.dailyRecordCompactText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MonochromeStarIcon(modifier = Modifier.size(12.dp))
                                Text(
                                    text = stringResource(R.string.profile_best_day),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .softProfileCard(cardBgBrush, RoundedCornerShape(18.dp), 18.dp)
                            .border(0.8.dp, cardBorderBrush, RoundedCornerShape(18.dp))
                            .clickable { showMonthlyRecordModal = true }
                            .padding(horizontal = 9.dp, vertical = 11.dp)
                            .testTag("profile_monthly_record_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                MonochromeCalendarIcon(modifier = Modifier.size(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.profile_monthly_record),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isDeveloperAccount) "999+ Jam" else journeyState.monthlyRecordHoursText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MonochromeCrownIcon(modifier = Modifier.size(12.dp))
                                Text(
                                    text = stringResource(R.string.profile_best_month),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item(key = "profile_listening_summary_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .softProfileCard(cardBgBrush, RoundedCornerShape(20.dp), 20.dp)
                        .border(0.8.dp, cardBorderBrush, RoundedCornerShape(20.dp))
                        .clickable { showListeningDetailModal = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .testTag("profile_listening_summary_card")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonochromeBarChartIcon(modifier = Modifier.size(19.dp))
                                Text(
                                    text = stringResource(R.string.profile_listening_summary),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showListeningDetailModal = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_view_details),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L)
                                )
                                Icon(
                                    painter = painterResource(R.drawable.navigate_next),
                                    contentDescription = null,
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1.1f)
                            ) {
                                val showMinutesInstead = periodHours == 0 && periodSeconds > 0L
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 35.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                            )
                                        ) {
                                            if (showMinutesInstead) {
                                                append("${formatDotNumber(periodMinutes.coerceAtLeast(1))} ")
                                            } else {
                                                append("${formatDotNumber(periodHours)} ")
                                            }
                                        }
                                        val unitLabel = if (showMinutesInstead) stringResource(R.string.unit_minutes) else stringResource(R.string.unit_hours)
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                            )
                                        ) {
                                            append(unitLabel)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    MonochromeClockIcon(modifier = Modifier.size(13.dp))
                                    Text(
                                        text = stringResource(R.string.profile_total_listening_time),
                                        fontSize = 12.sp,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .width(1.dp)
                                    .height(48.dp)
                                    .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f))
                            )

                            Row(
                                modifier = Modifier.weight(0.9f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.music_note),
                                    contentDescription = null,
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column {
                                    Text(
                                        text = formatDotNumber(periodSongs),
                                        fontSize = 27.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                    )
                                    Text(
                                        text = stringResource(R.string.profile_total_songs),
                                        fontSize = 12.sp,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SummaryPeriodFilter.entries.forEach { period ->
                                val selected = selectedPeriod == period
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white else com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.06f)
                                        )
                                        .clickable { selectedPeriod = period }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    val periodLabel = when (period) {
                                        SummaryPeriodFilter.ALL -> stringResource(R.string.profile_period_all)
                                        SummaryPeriodFilter.DAY -> stringResource(R.string.profile_period_day)
                                        SummaryPeriodFilter.WEEK -> stringResource(R.string.profile_period_week)
                                        SummaryPeriodFilter.MONTH -> stringResource(R.string.profile_period_month)
                                        SummaryPeriodFilter.YEAR -> stringResource(R.string.profile_period_year)
                                    }
                                    Text(
                                        text = periodLabel,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (selected) com.ikyvortex.vortexmusic.ui.theme.SoftMap.black else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB4BAC6L)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        MonochromeWaveformGraph(
                            periodSeed = selectedPeriod.ordinal,
                            isActive = periodSeconds > 0L,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        )
                    }
                }
            }

            item(key = "profile_top_song_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .softProfileCard(cardBgBrush, RoundedCornerShape(20.dp), 20.dp)
                        .border(0.8.dp, cardBorderBrush, RoundedCornerShape(20.dp))
                        .clickable { showTopSongsModal = true }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag("profile_top_song_card")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonochromeStarIcon(modifier = Modifier.size(19.dp))
                                Text(
                                    text = stringResource(R.string.profile_top_songs_title),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showTopSongsModal = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_view_all),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L)
                                )
                                Icon(
                                    painter = painterResource(R.drawable.navigate_next),
                                    contentDescription = null,
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0A0B0EL))
                                    .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (topSong?.thumbnailUrl != null) {
                                    AsyncImage(
                                        model = topSong.thumbnailUrl,
                                        contentDescription = topSong.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    GeometricLinkinPrismArt(modifier = Modifier.size(44.dp))
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topSong?.title ?: stringResource(R.string.profile_no_songs_yet),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = topSong?.artist ?: stringResource(R.string.profile_play_to_start),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MonochromeHeadphoneMiniIcon(modifier = Modifier.size(14.dp))
                                    Text(
                                        text = stringResource(R.string.profile_play_count, topSong?.playCount ?: 0),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB8BECBL)
                                    )
                                }
                            }

                            if (topSong != null) {
                                Spacer(modifier = Modifier.width(10.dp))

                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF14161BL), CircleShape)
                                        .border(
                                            width = 1.4.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.55f),
                                                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f),
                                                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.45f)
                                                )
                                            ),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            playerConnection?.playQueue(
                                                YouTubeQueue(
                                                    WatchEndpoint(videoId = topSong.songId)
                                                )
                                            )
                                        }
                                        .testTag("profile_play_top_song_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.play),
                                        contentDescription = "Putar ${topSong.title}",
                                        tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "profile_achievement_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .softProfileCard(cardBgBrush, RoundedCornerShape(20.dp), 20.dp)
                        .border(0.8.dp, cardBorderBrush, RoundedCornerShape(20.dp))
                        .clickable { showLevelModal = true }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag("profile_achievement_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonochromeTrophyIcon(modifier = Modifier.size(48.dp))

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .width(1.dp)
                                .height(44.dp)
                                .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f))
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.profile_you_are_at),
                                fontSize = 12.sp,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${stringResource(R.string.profile_level_label, levelSpec.level)} – ${levelSpec.title}!",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.profile_keep_listening_favorite),
                                fontSize = 12.sp,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9096A4L),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        RisingBarsArrowIcon(modifier = Modifier.size(44.dp))
                    }
                }
            }

            item(key = "profile_backup_restore_stats_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .softProfileCard(cardBgBrush, RoundedCornerShape(20.dp), 20.dp)
                        .border(0.8.dp, cardBorderBrush, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("profile_backup_stats_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.profile_backup_restore_stats),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                )
                                Text(
                                    text = stringResource(R.string.profile_backup_restore_stats_desc),
                                    fontSize = 11.5.sp,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
                                    exportAllStatsLauncher.launch(
                                        "Statistik_Musik_${LocalDateTime.now().format(formatter)}.json"
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_export_stats_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.28f))
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.backup),
                                    contentDescription = null,
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.profile_backup_file),
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    importAllStatsLauncher.launch(
                                        arrayOf("application/json", "application/octet-stream", "*/*")
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_import_stats_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black
                                )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.restore),
                                    contentDescription = null,
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.profile_restore_file),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareCanvasDialog) {
        ProfileShareCanvasDialog(
            data = ProfileShareCanvasData(
                displayName = displayName,
                displayHandle = displayHandle,
                bio = localBio,
                avatarUri = localAvatarUri,
                bannerUri = localBannerUri,
                bannerIsVideo = localBannerIsVideo,
                streakState = streakState,
                journeyState = journeyState,
                topSongs = mergedTopSongs,
            ),
            onDismiss = { showShareCanvasDialog = false }
        )
    }

    if (showStreakModal) {
        StreakDetailModalDialog(
            state = streakState,
            onDismiss = { showStreakModal = false }
        )
    }

    if (showEditProfileDialog) {
        EditLocalProfileDialog(
            initialName = displayName,
            initialHandle = displayHandle,
            initialBio = localBio,
            currentAvatarUri = localAvatarUri,
            currentBannerUri = localBannerUri,
            currentBannerIsVideo = localBannerIsVideo,
            isLoggedIn = isLoggedIn,
            onSave = { newName, newHandle, newBio, newAvatar, newBannerUri, newBannerIsVid ->
                localName = newName.trim().ifBlank { "User" }
                localHandle = newHandle.trim().let {
                    if (it.isBlank()) "@user"
                    else if (it.startsWith("@")) it else "@$it"
                }
                localBio = newBio.trim().ifBlank { "Belum ada bio" }
                localAvatarUri = newAvatar
                localBannerUri = newBannerUri
                localBannerIsVideo = newBannerIsVid
                DeveloperRealtimeManager.syncMediaChangeIfDeveloper(
                    context = context,
                    avatarLocalUri = newAvatar,
                    bannerLocalUri = newBannerUri,
                    bannerIsVideo = newBannerIsVid,
                )
                showEditProfileDialog = false
            },
            onOpenYouTubeLogin = {
                showEditProfileDialog = false
                navController.navigate("login")
            },
            onDismiss = { showEditProfileDialog = false }
        )
    }

    if (showLevelModal) {
        ListenerLevelsModalDialog(
            journeyState = journeyState,
            effectiveStreakDays = effectiveStreakDays,
            onExportStatsFile = {
                val formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
                exportAllStatsLauncher.launch(
                    "Statistik_Musik_${LocalDateTime.now().format(formatter)}.json"
                )
            },
            onImportStatsFile = {
                importAllStatsLauncher.launch(
                    arrayOf("application/json", "application/octet-stream", "*/*")
                )
            },
            onPreviewLevelUp = { from, to ->
                showLevelUpCelebration = from to to
            },
            onDismiss = { showLevelModal = false }
        )
    }

    showLevelUpCelebration?.let { (from, to) ->
        LevelUpCelebrationDialog(
            fromLevel = from,
            toLevel = to,
            onDismiss = { showLevelUpCelebration = null }
        )
    }

    if (showDailyRecordModal) {
        DailyRecordDetailDialog(
            journeyState = journeyState,
            isDeveloper = isDeveloperAccount,
            onDismiss = { showDailyRecordModal = false }
        )
    }

    if (showMonthlyRecordModal) {
        MonthlyRecordDetailDialog(
            journeyState = journeyState,
            isDeveloper = isDeveloperAccount,
            onDismiss = { showMonthlyRecordModal = false }
        )
    }

    if (showListeningDetailModal) {
        ListeningSummaryDetailDialog(
            journeyState = journeyState,
            onOpenFullStats = {
                showListeningDetailModal = false
                navController.navigate("stats")
            },
            onDismiss = { showListeningDetailModal = false }
        )
    }

    if (showTopSongsModal) {
        Top10SongsModalDialog(
            songs = mergedTopSongs,
            onPlaySong = { item ->
                playerConnection?.playQueue(
                    YouTubeQueue(WatchEndpoint(videoId = item.songId))
                )
            },
            onDismiss = { showTopSongsModal = false }
        )
    }

    if (showQuickToolsSheet) {
        QuickProfileToolsDialog(
            onNavigateHistory = {
                showQuickToolsSheet = false
                navController.navigate("history")
            },
            onNavigateStats = {
                showQuickToolsSheet = false
                navController.navigate("stats")
            },
            onOpenDynamicIsland = {
                showQuickToolsSheet = false
                showDynamicIslandDialog = true
            },
            onNavigateTheme = {
                showQuickToolsSheet = false
                navController.navigate("settings/appearance/theme")
            },
            onNavigateBackupRestore = {
                showQuickToolsSheet = false
                navController.navigate("settings/backup_restore")
            },
            onNavigateSettings = {
                showQuickToolsSheet = false
                navController.navigate("settings")
            },
            onNavigateTools = {
                showQuickToolsSheet = false
                navController.navigate("tools")
            },
            onNavigateMotionPoster = {
                showQuickToolsSheet = false
                navController.navigate("motion_poster")
            },
            onDismiss = { showQuickToolsSheet = false }
        )
    }

    if (showDynamicIslandDialog) {
        DynamicIslandSettingsDialog(
            onDismiss = { showDynamicIslandDialog = false }
        )
    }
}

@Composable
private fun LoopingVideoBanner(
    videoUriString: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(videoUriString) {
        onDispose {
            runCatching {
                mediaPlayerRef.value?.stop()
            }
            runCatching {
                mediaPlayerRef.value?.release()
            }
            mediaPlayerRef.value = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
            }
        },
        update = { textureView ->
            if (textureView.tag != videoUriString) {
                textureView.tag = videoUriString
                runCatching {
                    mediaPlayerRef.value?.stop()
                    mediaPlayerRef.value?.release()
                }
                mediaPlayerRef.value = null

                fun startVideoOnSurface(surfaceTexture: SurfaceTexture) {
                    runCatching {
                        val mp = MediaPlayer()
                        mediaPlayerRef.value = mp
                        val cleanUri = Uri.parse(videoUriString.substringBefore("?t="))
                        mp.setDataSource(context, cleanUri)
                        mp.setSurface(Surface(surfaceTexture))
                        mp.isLooping = true
                        mp.setVolume(0f, 0f)
                        mp.setOnVideoSizeChangedListener { _, videoW, videoH ->
                            if (videoW > 0 && videoH > 0 && textureView.width > 0 && textureView.height > 0) {
                                val vw = textureView.width.toFloat()
                                val vh = textureView.height.toFloat()
                                val scaleX = vw / videoW.toFloat()
                                val scaleY = vh / videoH.toFloat()
                                val maxScale = maxOf(scaleX, scaleY)
                                val scaledW = videoW * maxScale
                                val scaledH = videoH * maxScale
                                val matrix = Matrix()
                                matrix.setScale(scaledW / vw, scaledH / vh, vw / 2f, vh / 2f)
                                textureView.setTransform(matrix)
                            }
                        }
                        mp.setOnPreparedListener { player ->
                            player.setVolume(0f, 0f)
                            player.isLooping = true
                            player.start()
                        }
                        mp.prepareAsync()
                    }
                }

                if (textureView.isAvailable) {
                    textureView.surfaceTexture?.let { st ->
                        startVideoOnSurface(st)
                    }
                }
                textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        startVideoOnSurface(surface)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching {
                            mediaPlayerRef.value?.stop()
                            mediaPlayerRef.value?.release()
                        }
                        mediaPlayerRef.value = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        }
    )
}

@Composable
private fun EmptyAvatarSilhouetteIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        drawCircle(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.65f),
            radius = w * 0.21f,
            center = Offset(cx, h * 0.32f),
            style = Stroke(width = 2.2.dp.toPx())
        )

        val shouldersPath = Path().apply {
            moveTo(w * 0.16f, h * 0.86f)
            cubicTo(
                w * 0.18f, h * 0.58f,
                w * 0.82f, h * 0.58f,
                w * 0.84f, h * 0.86f
            )
        }
        drawPath(
            path = shouldersPath,
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.65f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun ProfileWaveformLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barWidth = w * 0.12f
        val heights = floatArrayOf(0.32f, 0.62f, 0.92f, 0.56f, 0.30f)
        val spacing = w * 0.18f
        val startX = w * 0.12f
        heights.forEachIndexed { idx, frac ->
            val x = startX + idx * spacing
            val barH = h * frac
            val top = (h - barH) / 2f
            drawLine(
                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                start = Offset(x, top),
                end = Offset(x, top + barH),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
        val sx = w * 0.88f
        val sy = h * 0.12f
        val sr = w * 0.09f
        drawLine(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.85f), Offset(sx - sr, sy), Offset(sx + sr, sy), strokeWidth = 1.2.dp.toPx())
        drawLine(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.85f), Offset(sx, sy - sr), Offset(sx, sy + sr), strokeWidth = 1.2.dp.toPx())
    }
}

@Composable
private fun ProfileGearIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = w * 0.34f
        val innerR = w * 0.16f
        val strokeW = 1.7.dp.toPx()

        for (i in 0 until 8) {
            val angle = (i * 45.0) * PI / 180.0
            val x1 = cx + cos(angle).toFloat() * (outerR * 0.82f)
            val y1 = cy + sin(angle).toFloat() * (outerR * 0.82f)
            val x2 = cx + cos(angle).toFloat() * (outerR * 1.18f)
            val y2 = cy + sin(angle).toFloat() * (outerR * 1.18f)
            drawLine(
                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = strokeW * 1.25f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            radius = outerR * 0.82f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW * 0.9f)
        )
    }
}

@Composable
private fun VerifiedSealBadgeIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = w * 0.46f
        val innerR = w * 0.37f
        val points = 16
        val sealPath = Path()
        for (i in 0 until points) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * (360.0 / points)) * PI / 180.0
            val px = cx + cos(angle).toFloat() * r
            val py = cy + sin(angle).toFloat() * r
            if (i == 0) sealPath.moveTo(px, py) else sealPath.lineTo(px, py)
        }
        sealPath.close()
        drawPath(
            path = sealPath,
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFE5E9F0L)
        )
        val checkPath = Path().apply {
            moveTo(w * 0.33f, h * 0.52f)
            lineTo(w * 0.45f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = checkPath,
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0A0B0EL),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStarShape(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (i * 36.0 - 90.0) * PI / 180.0
        val px = center.x + cos(angle).toFloat() * r
        val py = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(path = path, color = color)
}

@Composable
private fun MiniColorfulFlameIcon(
    flameColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val path = Path().apply {
            moveTo(cx, h * 0.08f)
            cubicTo(w * 0.85f, h * 0.35f, w * 0.88f, h * 0.72f, cx, h * 0.92f)
            cubicTo(w * 0.12f, h * 0.72f, w * 0.15f, h * 0.35f, cx, h * 0.08f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, flameColor)
            )
        )
    }
}

@Composable
private fun MonochromeClockIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w * 0.42f
        val strokeW = (w * 0.09f).coerceAtLeast(1.4.dp.toPx())
        drawCircle(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFE2E8F0L),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW)
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(cx, cy),
            end = Offset(cx, cy - r * 0.55f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(cx, cy),
            end = Offset(cx + r * 0.45f, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MonochromeCalendarIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.085f).coerceAtLeast(1.4.dp.toPx())
        val left = w * 0.14f
        val top = h * 0.20f
        val boxW = w * 0.72f
        val boxH = h * 0.66f

        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFE2E8F0L),
            topLeft = Offset(left, top),
            size = Size(boxW, boxH),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = strokeW)
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(w * 0.32f, h * 0.11f),
            end = Offset(w * 0.32f, h * 0.26f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(w * 0.68f, h * 0.11f),
            end = Offset(w * 0.68f, h * 0.26f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFE2E8F0L),
            start = Offset(left, h * 0.38f),
            end = Offset(left + boxW, h * 0.38f),
            strokeWidth = strokeW * 0.85f
        )
        val dotR = w * 0.045f
        for (row in 0..1) {
            for (col in 0..2) {
                drawCircle(
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                    radius = dotR,
                    center = Offset(w * (0.31f + col * 0.19f), h * (0.52f + row * 0.17f))
                )
            }
        }
    }
}

@Composable
private fun MonochromeStarIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawStarShape(
            center = Offset(size.width / 2f, size.height / 2f),
            outerRadius = size.width * 0.46f,
            innerRadius = size.width * 0.20f,
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFE2E8F0L)
        )
    }
}

@Composable
private fun MonochromeCrownIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            lineTo(w * 0.18f, h * 0.28f)
            lineTo(w * 0.38f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.62f, h * 0.52f)
            lineTo(w * 0.82f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.78f)
            close()
        }
        drawPath(path = path, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFE2E8F0L))
    }
}

@Composable
private fun MonochromeBarChartIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.20f
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
            topLeft = Offset(w * 0.10f, h * 0.42f),
            size = Size(barW, h * 0.48f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            topLeft = Offset(w * 0.40f, h * 0.15f),
            size = Size(barW, h * 0.75f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
            topLeft = Offset(w * 0.70f, h * 0.55f),
            size = Size(barW, h * 0.35f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
    }
}

@Composable
private fun MonochromeWaveformGraph(
    periodSeed: Int,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "profileWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barCount = 68
        val step = w / barCount
        val strokeW = (step * 0.46f).coerceAtLeast(1.4.dp.toPx())

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1).toFloat()
            val baseFrac = if (isActive) {
                val env1 = kotlin.math.exp(-((norm - 0.18f) * (norm - 0.18f)) / 0.012f)
                val env2 = kotlin.math.exp(-((norm - 0.48f) * (norm - 0.48f)) / 0.015f)
                val env3 = kotlin.math.exp(-((norm - 0.80f) * (norm - 0.80f)) / 0.014f)
                val ripple = 0.5f + 0.5f * sin(i * 1.35f + periodSeed * 1.9f + wavePhase * 0.35f)
                (0.16f + (env1 * 0.55f + env2 * 0.82f + env3 * 0.65f) * (0.45f + 0.55f * ripple))
                    .coerceIn(0.14f, 0.98f)
            } else {
                (0.14f + 0.08f * sin(i * 0.45f + wavePhase * 0.25f)).coerceIn(0.10f, 0.26f)
            }

            val barH = h * baseFrac
            val x = i * step + step / 2f
            val topY = h - barH
            val alpha = if (isActive) (0.35f + baseFrac * 0.65f).coerceIn(0.35f, 1f) else 0.24f
            drawLine(
                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = alpha),
                start = Offset(x, topY),
                end = Offset(x, h),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun GeometricLinkinPrismArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.8.dp.toPx()

        val outerTriangle = Path().apply {
            moveTo(w * 0.55f, h * 0.08f)
            lineTo(w * 0.90f, h * 0.72f)
            lineTo(w * 0.12f, h * 0.62f)
            close()
        }
        drawPath(
            path = outerTriangle,
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            style = Stroke(width = strokeW, join = StrokeJoin.Round)
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.85f),
            start = Offset(w * 0.55f, h * 0.08f),
            end = Offset(w * 0.28f, h * 0.92f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.75f),
            start = Offset(w * 0.34f, h * 0.45f),
            end = Offset(w * 0.72f, h * 0.56f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MonochromeHeadphoneMiniIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.5.dp.toPx()
        drawArc(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB8BECBL),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.15f, h * 0.15f),
            size = Size(w * 0.70f, h * 0.70f),
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB8BECBL),
            topLeft = Offset(w * 0.10f, h * 0.48f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB8BECBL),
            topLeft = Offset(w * 0.70f, h * 0.48f),
            size = Size(w * 0.20f, h * 0.36f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

@Composable
private fun MonochromeTrophyIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        drawArc(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.18f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        val cupPath = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            cubicTo(w * 0.74f, h * 0.48f, w * 0.62f, h * 0.58f, cx, h * 0.60f)
            cubicTo(w * 0.38f, h * 0.58f, w * 0.26f, h * 0.48f, w * 0.24f, h * 0.14f)
            close()
        }
        drawPath(
            path = cupPath,
            brush = Brush.horizontalGradient(
                colors = listOf(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF94A3B8L), com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L))
            )
        )

        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
            topLeft = Offset(cx - w * 0.06f, h * 0.58f),
            size = Size(w * 0.12f, h * 0.18f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF94A3B8L), com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF94A3B8L))
            ),
            topLeft = Offset(w * 0.28f, h * 0.75f),
            size = Size(w * 0.44f, h * 0.11f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        drawStarShape(
            center = Offset(cx, h * 0.34f),
            outerRadius = w * 0.10f,
            innerRadius = w * 0.045f,
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF64748BL)
        )
    }
}

@Composable
private fun RisingBarsArrowIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.17f

        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF94A3B8L),
            topLeft = Offset(w * 0.14f, h * 0.62f),
            size = Size(barW, h * 0.28f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
            topLeft = Offset(w * 0.42f, h * 0.44f),
            size = Size(barW, h * 0.46f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            topLeft = Offset(w * 0.70f, h * 0.26f),
            size = Size(barW, h * 0.64f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )

        val strokeW = 2.2.dp.toPx()
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(w * 0.16f, h * 0.48f),
            end = Offset(w * 0.74f, h * 0.10f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(w * 0.54f, h * 0.10f),
            end = Offset(w * 0.74f, h * 0.10f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            start = Offset(w * 0.74f, h * 0.10f),
            end = Offset(w * 0.74f, h * 0.28f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EditLocalProfileDialog(
    initialName: String,
    initialHandle: String,
    initialBio: String,
    currentAvatarUri: String,
    currentBannerUri: String,
    currentBannerIsVideo: Boolean,
    isLoggedIn: Boolean,
    onSave: (String, String, String, String, String, Boolean) -> Unit,
    onOpenYouTubeLogin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(initialName) }
    var handle by rememberSaveable { mutableStateOf(initialHandle) }
    var bio by rememberSaveable { mutableStateOf(initialBio) }
    var avatarUri by rememberSaveable { mutableStateOf(currentAvatarUri) }
    var bannerUri by rememberSaveable { mutableStateOf(currentBannerUri) }
    var bannerIsVideo by rememberSaveable { mutableStateOf(currentBannerIsVideo) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = copyPickedMediaToInternalFile(context, uri, "profile_avatar_media")
                avatarUri = saved?.first ?: uri.toString()
            }
        }
    }

    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = copyPickedMediaToInternalFile(context, uri, "profile_banner_media")
                if (saved != null) {
                    bannerUri = saved.first
                    bannerIsVideo = saved.second
                } else {
                    bannerUri = uri.toString()
                    bannerIsVideo = context.contentResolver.getType(uri)?.startsWith("video/") == true
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF101217L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.profile_edit_profile_banner),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.profile_edit_profile_banner_desc),
                    fontSize = 12.sp,
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF181B24L))
                        .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (bannerUri.isNotBlank()) {
                        if (bannerIsVideo) {
                            LoopingVideoBanner(
                                videoUriString = bannerUri,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = bannerUri,
                                contentDescription = "Preview Banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.black.copy(alpha = 0.45f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF14161CL))
                            .border(2.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, CircleShape)
                            .clickable {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUri.isNotBlank()) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            EmptyAvatarSilhouetteIcon(modifier = Modifier.size(38.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            avatarPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.28f))
                    ) {
                        Text(stringResource(R.string.profile_upload_avatar), color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            bannerPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.28f))
                    ) {
                        Text(stringResource(R.string.profile_banner_photo_video), color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, fontSize = 11.5.sp)
                    }
                }

                if (avatarUri.isNotBlank() || bannerUri.isNotBlank()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (avatarUri.isNotBlank()) {
                            TextButton(onClick = { avatarUri = "" }) {
                                Text(stringResource(R.string.profile_clear_avatar), color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L), fontSize = 11.5.sp)
                            }
                        }
                        if (bannerUri.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    bannerUri = ""
                                    bannerIsVideo = false
                                }
                            ) {
                                Text(stringResource(R.string.profile_remove_banner), color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L), fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.profile_name_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedTextColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        focusedBorderColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedBorderColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f),
                        focusedLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text(stringResource(R.string.profile_handle_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedTextColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        focusedBorderColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedBorderColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f),
                        focusedLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(stringResource(R.string.profile_bio_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedTextColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        focusedBorderColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedBorderColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f),
                        focusedLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        unfocusedLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onOpenYouTubeLogin,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.22f))
                ) {
                    Icon(
                        painter = painterResource(R.drawable.account),
                        contentDescription = null,
                        tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLoggedIn) stringResource(R.string.profile_ytm_connected) else stringResource(R.string.profile_ytm_login_optional),
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.2f))
                    ) {
                        Text(stringResource(R.string.cancel), color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white)
                    }
                    Button(
                        onClick = { onSave(name, handle, bio, avatarUri, bannerUri, bannerIsVideo) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                            contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black
                        )
                    ) {
                        Text(stringResource(R.string.save), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListenerLevelsModalDialog(
    journeyState: MusicJourneyState,
    effectiveStreakDays: Int,
    onExportStatsFile: () -> Unit,
    onImportStatsFile: () -> Unit,
    onPreviewLevelUp: (from: Int, to: Int) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isGifEnabled by LevelGifManager.isGifEnabled.collectAsState()
    val downloadStatus by LevelGifManager.downloadStatus.collectAsState()
    val downloadedCount = remember(downloadStatus, isGifEnabled) {
        LevelGifManager.getDownloadedCount(context)
    }
    val allDownloaded = downloadedCount == LevelGifManager.gifItems.size

    var showStatEditor by rememberSaveable { mutableStateOf(false) }
    var customXpText by rememberSaveable(journeyState.xp) { mutableStateOf(journeyState.xp.toString()) }
    var customHoursText by rememberSaveable(journeyState.totalHours) { mutableStateOf(journeyState.totalHours.toString()) }
    var customSongsText by rememberSaveable(journeyState.totalSongsPlayed) { mutableStateOf(journeyState.totalSongsPlayed.toString()) }
    var customStreakText by rememberSaveable(effectiveStreakDays) { mutableStateOf(effectiveStreakDays.toString()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            shape = RoundedCornerShape(26.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0E1015L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.20f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LevelEmblemIcon(
                        level = journeyState.levelSpec.level,
                        staticResId = journeyState.levelSpec.drawableResId,
                        contentDescription = "Level ${journeyState.levelSpec.level}",
                        modifier = Modifier.size(56.dp),
                        contentScale = ContentScale.Fit
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Level ${journeyState.levelSpec.level} – ${journeyState.levelSpec.title}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatDotNumber(journeyState.xp)} / ${formatDotNumber(journeyState.xpTargetForCurrentBanner)} XP",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val modalMissionState by DailyMissionManager.state.collectAsState()
                val modalDarkBrush = Brush.verticalGradient(
                    listOf(Color(0xFF1A1E29), Color(0xFF12151E))
                )
                val modalBorderBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f))
                )
                DailyMissionsV2ProfileCard(
                    missionState = modalMissionState,
                    levelSpec = journeyState.levelSpec,
                    cardBgBrush = modalDarkBrush,
                    cardBorderBrush = modalBorderBrush,
                    onMissionClick = { item ->
                        if (!item.isCompleted) {
                            Toast.makeText(context, item.spec.description, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                context,
                                "Misi selesai! +${item.spec.rewardXp} XP sudah diterima hari ini",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenAllLevels = {},
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (false) Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L))
                        .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.star),
                                    contentDescription = null,
                                    tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.profile_gif_animation_title),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                    )
                                    Text(
                                        text = if (allDownloaded && isGifEnabled) {
                                            stringResource(R.string.profile_gif_ready_active)
                                        } else if (allDownloaded) {
                                            stringResource(R.string.profile_gif_ready_inactive)
                                        } else {
                                            stringResource(R.string.profile_gif_downloaded_count, downloadedCount)
                                        },
                                        fontSize = 11.sp,
                                        color = if (allDownloaded && isGifEnabled) com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF86EFACL) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L)
                                    )
                                }
                            }

                            if (allDownloaded) {
                                Switch(
                                    checked = isGifEnabled,
                                    onCheckedChange = { checked ->
                                        LevelGifManager.setGifIconsEnabled(context, checked)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black,
                                        checkedTrackColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        uncheckedThumbColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
                                        uncheckedTrackColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF232732L)
                                    )
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.profile_gif_desc),
                            fontSize = 11.5.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                            lineHeight = 16.sp
                        )

                        when (val status = downloadStatus) {
                            is GifDownloadStatus.Downloading -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LinearProgressIndicator(
                                        progress = { status.progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape),
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        trackColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.12f)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Mengunduh ${status.currentFile}...",
                                            fontSize = 11.sp,
                                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${status.completed}/${status.total} (${(status.progress * 100).toInt()}%)",
                                            fontSize = 11.sp,
                                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            is GifDownloadStatus.Error -> {
                                Text(
                                    text = "Error: ${status.message}",
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFF87171L),
                                    fontSize = 11.5.sp
                                )
                                Button(
                                    onClick = { LevelGifManager.startDownload(context) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                                ) {
                                    Text(stringResource(R.string.profile_gif_retry_download), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> {
                                if (!allDownloaded) {
                                    Button(
                                        onClick = { LevelGifManager.startDownload(context) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.download),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.profile_gif_download_all), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val from = (journeyState.levelSpec.level - 1).coerceAtLeast(1)
                                                val to = journeyState.levelSpec.level.coerceAtLeast(2)
                                                onPreviewLevelUp(from, to)
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f))
                                        ) {
                                            Text(stringResource(R.string.profile_gif_preview), fontSize = 11.sp, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, maxLines = 1)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                LevelGifManager.deleteGifs(context)
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFEF4444L).copy(alpha = 0.5f))
                                        ) {
                                            Text(stringResource(R.string.profile_gif_delete), fontSize = 11.sp, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFFCA5A5L), maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.profile_levels_list_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                )
                Spacer(modifier = Modifier.height(8.dp))

                MusicJourneyManager.allLevels.forEach { spec ->
                    val isCurrent = spec.level == journeyState.levelSpec.level
                    val isUnlocked = journeyState.xp >= spec.xpThreshold && spec.level <= journeyState.levelSpec.level
                    val xpLabel = if (spec.level == 10) "15.000+ XP" else "${formatDotNumber(spec.xpThreshold)} XP"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrent) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f)
                                else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.55f) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                val from = (spec.level - 1).coerceAtLeast(1)
                                val to = spec.level.coerceAtLeast(1)
                                onPreviewLevelUp(from, to)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LevelEmblemIcon(
                            level = spec.level,
                            staticResId = spec.drawableResId,
                            contentDescription = "Level ${spec.level}",
                            modifier = Modifier.size(38.dp),
                            contentScale = ContentScale.Fit
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lv.${spec.level} ${spec.title}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = spec.subtitle,
                                fontSize = 11.sp,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = if (isCurrent) "Aktif • $xpLabel" else if (isUnlocked) "✓ $xpLabel" else xpLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportStatsFile,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = stringResource(R.string.profile_backup_stats_short),
                            fontSize = 11.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onImportStatsFile,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = stringResource(R.string.profile_restore_stats_short),
                            fontSize = 11.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = { showStatEditor = !showStatEditor },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (showStatEditor) stringResource(R.string.profile_hide_custom_stats) else stringResource(R.string.profile_show_custom_stats),
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L),
                        fontSize = 12.sp
                    )
                }

                AnimatedVisibility(visible = showStatEditor) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Uji Coba Kondisi Api Streak:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                        )
                        val presets = listOf(
                            0 to "0 Hari (Mati)",
                            5 to "5 Hari (Kuning)",
                            15 to "15 Hari (Oranye)",
                            40 to "40 Hari (Tebal)",
                            80 to "80 Hari (Ungu)",
                            150 to "150 Hari (Biru)",
                            250 to "250+ (Kosmik)"
                        )
                        presets.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { (days, label) ->
                                    OutlinedButton(
                                        onClick = {
                                            customStreakText = days.toString()
                                            StreakManager.setCustomStreakCount(context, days = days)
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f))
                                    ) {
                                        Text(label, fontSize = 10.sp, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, maxLines = 1)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customXpText,
                                onValueChange = { customXpText = it },
                                label = { Text("XP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customHoursText,
                                onValueChange = { customHoursText = it },
                                label = { Text(stringResource(R.string.profile_total_hours)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customSongsText,
                                onValueChange = { customSongsText = it },
                                label = { Text(stringResource(R.string.profile_total_songs)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    MusicJourneyManager.updateCustomStats(
                                        context = context,
                                        totalHours = customHoursText.toIntOrNull() ?: journeyState.totalHours,
                                        totalSongs = customSongsText.toIntOrNull() ?: journeyState.totalSongsPlayed,
                                        dailyRecordMinutes = (journeyState.dailyRecordSeconds / 60L).toInt(),
                                        monthlyRecordHours = (journeyState.monthlyRecordSeconds / 3600L).toInt(),
                                        xp = customXpText.toIntOrNull() ?: journeyState.xp,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                            ) {
                                Text(stringResource(R.string.profile_apply), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    MusicJourneyManager.resetAllToZero(context)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.profile_reset_zero), fontSize = 12.sp, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                ) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun DailyRecordDetailDialog(
    journeyState: MusicJourneyState,
    isDeveloper: Boolean = false,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF101217L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonochromeStarIcon(modifier = Modifier.size(24.dp))
                    Text(
                        text = stringResource(R.string.profile_daily_record),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF171A22L))
                        .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.profile_longest_daily_record),
                            fontSize = 12.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isDeveloper) "999+ Jam" else journeyState.dailyRecordFullText,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.profile_daily_record_desc),
                            fontSize = 11.5.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.profile_daily_history_title),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (journeyState.dailyHistory.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_daily_history_empty),
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    journeyState.dailyHistory.forEach { item ->
                        val hrs = item.listeningSeconds / 3600L
                        val mins = ((item.listeningSeconds % 3600L) / 60L).let {
                            if (hrs == 0L && it == 0L && item.listeningSeconds > 0L) 1L else it
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.displayDate, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFD0D5E0L), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = when {
                                    hrs > 0L && mins > 0L -> "$hrs Jam $mins Menit"
                                    hrs > 0L -> "$hrs Jam"
                                    else -> "$mins Menit"
                                },
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                ) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MonthlyRecordDetailDialog(
    journeyState: MusicJourneyState,
    isDeveloper: Boolean = false,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF101217L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonochromeCrownIcon(modifier = Modifier.size(24.dp))
                    Text(
                        text = stringResource(R.string.profile_monthly_record),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF171A22L))
                        .border(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.profile_highest_monthly_record),
                            fontSize = 12.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isDeveloper) "999+ Jam" else journeyState.monthlyRecordHoursText,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.profile_monthly_stats_title),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (journeyState.monthlyHistory.isEmpty()) {
                    Text(
                        text = stringResource(R.string.profile_monthly_history_empty),
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    journeyState.monthlyHistory.forEachIndexed { idx, entry ->
                        val mins = (entry.listeningSeconds / 60L).coerceAtLeast(1L)
                        val label = if (entry.listeningSeconds < 3600L) "$mins Menit" else "${entry.hoursInt} Jam"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (idx == 0) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.12f) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.displayTitle,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                fontSize = 13.5.sp,
                                fontWeight = if (idx == 0) FontWeight.ExtraBold else FontWeight.Medium
                            )
                            Text(
                                text = label,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                ) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ListeningSummaryDetailDialog(
    journeyState: MusicJourneyState,
    onOpenFullStats: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dayNames = listOf(
        stringResource(R.string.weekday_mon),
        stringResource(R.string.weekday_tue),
        stringResource(R.string.weekday_wed),
        stringResource(R.string.weekday_thu),
        stringResource(R.string.weekday_fri),
        stringResource(R.string.weekday_sat),
        stringResource(R.string.weekday_sun),
    )
    val maxDaySec = (journeyState.weekdaySeconds.maxOrNull() ?: 0L).coerceAtLeast(1L)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF101217L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonochromeBarChartIcon(modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.profile_listening_pattern_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_weekly_pattern_title),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                    )

                    dayNames.forEachIndexed { idx, dayLabel ->
                        val sec = journeyState.weekdaySeconds.getOrElse(idx) { 0L }
                        val fraction = if (sec <= 0L) 0f else (sec.toFloat() / maxDaySec.toFloat()).coerceIn(0.06f, 1f)
                        val hrs = sec / 3600.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = dayLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFD0D5E0L),
                                modifier = Modifier.width(30.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.08f))
                            ) {
                                if (fraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFCBD5E1L), com.ikyvortex.vortexmusic.ui.theme.SoftMap.white)
                                                )
                                            )
                                    )
                                }
                            }
                            Text(
                                text = String.format(Locale.US, "%.1fj", hrs),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                modifier = Modifier.width(38.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFullStats,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.25f))
                    ) {
                        Text(stringResource(R.string.profile_full_stats), color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                    ) {
                        Text(stringResource(R.string.close), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Top10SongsModalDialog(
    songs: List<TopSongStatItem>,
    onPlaySong: (TopSongStatItem) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0E1015L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.20f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonochromeStarIcon(modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.profile_top10_title),
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                        )
                        Text(
                            text = stringResource(R.string.profile_top10_subtitle),
                            fontSize = 12.sp,
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (songs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.profile_top10_empty),
                            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(songs.take(10)) { index, item ->
                            val rankBadge = when (index) {
                                0 -> "🥇"
                                1 -> "🥈"
                                2 -> "🥉"
                                else -> "#${index + 1}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (index < 3) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.10f) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF15171FL)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (index == 0) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.35f) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.06f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onPlaySong(item) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rankBadge,
                                    fontSize = if (index < 3) 18.sp else 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    modifier = Modifier.width(32.dp)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        fontSize = 12.sp,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFA0A6B4L),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.profile_play_count, item.playCount),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                    modifier = Modifier.padding(end = 10.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.14f))
                                        .clickable { onPlaySong(item) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.play),
                                        contentDescription = stringResource(R.string.play),
                                        tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                ) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun QuickProfileToolsDialog(
    onNavigateHistory: () -> Unit,
    onNavigateStats: () -> Unit,
    onOpenDynamicIsland: () -> Unit,
    onNavigateTheme: () -> Unit,
    onNavigateBackupRestore: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigateTools: () -> Unit,
    onNavigateMotionPoster: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF101217L),
            border = BorderStroke(1.dp, com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_quick_shortcuts_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                )
                Spacer(modifier = Modifier.height(4.dp))

                QuickToolItemRow(
                    iconRes = R.drawable.history,
                    title = stringResource(R.string.listen_history),
                    subtitle = stringResource(R.string.profile_shortcut_history_desc),
                    onClick = onNavigateHistory
                )
                QuickToolItemRow(
                    iconRes = R.drawable.stats,
                    title = stringResource(R.string.profile_shortcut_stats_title),
                    subtitle = stringResource(R.string.profile_shortcut_stats_desc),
                    onClick = onNavigateStats
                )
                QuickToolItemRow(
                    iconRes = R.drawable.backup,
                    title = stringResource(R.string.backup_restore),
                    subtitle = stringResource(R.string.profile_shortcut_backup_desc),
                    onClick = onNavigateBackupRestore
                )
                QuickToolItemRow(
                    iconRes = R.drawable.equalizer,
                    title = "Dynamic Island",
                    subtitle = stringResource(R.string.profile_shortcut_island_desc),
                    onClick = onOpenDynamicIsland
                )
                QuickToolItemRow(
                    iconRes = R.drawable.contrast,
                    title = stringResource(R.string.profile_shortcut_theme_title),
                    subtitle = stringResource(R.string.profile_shortcut_theme_desc),
                    onClick = onNavigateTheme
                )
                QuickToolItemRow(
                    iconRes = R.drawable.tune,
                    title = stringResource(R.string.tools_header_title),
                    subtitle = stringResource(R.string.profile_shortcut_tools_desc),
                    onClick = onNavigateTools
                )
                QuickToolItemRow(
                    iconRes = R.drawable.equalizer,
                    title = stringResource(R.string.profile_shortcut_poster_title),
                    subtitle = stringResource(R.string.profile_shortcut_poster_desc),
                    onClick = onNavigateMotionPoster
                )
                QuickToolItemRow(
                    iconRes = R.drawable.tune,
                    title = stringResource(R.string.profile_shortcut_settings_title),
                    subtitle = stringResource(R.string.profile_shortcut_settings_desc),
                    onClick = onNavigateSettings
                )

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white, contentColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.black)
                ) {
                    Text(stringResource(R.string.close), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun QuickToolItemRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF161820L))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white)
            Text(subtitle, fontSize = 11.5.sp, color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L))
        }
        Icon(
            painter = painterResource(R.drawable.navigate_next),
            contentDescription = null,
            tint = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF989EA9L),
            modifier = Modifier.size(18.dp)
        )
    }
}


@Composable
private fun DailyMissionsSectionCard(
    missionsState: com.ikyvortex.vortexmusic.streak.DailyMissionsState,
    level: Int,
    levelTitle: String,
    onOpenLevels: () -> Unit,
) {
    val completedCount = missionsState.missions.count { it.claimed }
    val totalCount = missionsState.missions.size.coerceAtLeast(1)
    val cardShape = RoundedCornerShape(22.dp)
    val accent = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current.primaryColor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF111318), Color(0xFF0D0F13))
                ),
                cardShape
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.09f), cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Misi Harian • Level $level",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$levelTitle • +${missionsState.todayXpEarned} XP hari ini",
                    color = Color(0xFF9CA3AF),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "$completedCount/$totalCount",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            val lastMissionIdx = missionsState.missions.lastIndex
            missionsState.missions.forEachIndexed { idx, mission ->
                val done = mission.claimed
                val frac = (mission.progress.toFloat() / mission.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val mIconRes = when (mission.type) {
                    com.ikyvortex.vortexmusic.streak.DailyMissionType.PLAY_SONGS -> R.drawable.music_note
                    com.ikyvortex.vortexmusic.streak.DailyMissionType.LISTEN_MINUTES -> R.drawable.history
                    com.ikyvortex.vortexmusic.streak.DailyMissionType.OPEN_LYRICS -> R.drawable.lyrics
                    com.ikyvortex.vortexmusic.streak.DailyMissionType.LIKE_SONG -> R.drawable.favorite
                    com.ikyvortex.vortexmusic.streak.DailyMissionType.VISIT_EXPLORE -> R.drawable.search
                    com.ikyvortex.vortexmusic.streak.DailyMissionType.OPEN_STUDIO -> R.drawable.grid_view
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (done) Color(0xFF22C55E) else Color.White.copy(alpha = 0.07f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Text(
                                    text = "✓",
                                    color = Color(0xFF05180B),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else {
                                Icon(
                                    painter = painterResource(mIconRes),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mission.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mission.description,
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = if (done) "✓ +${mission.xpReward} XP" else "+${mission.xpReward} XP",
                            color = if (done) Color(0xFF86EFAC) else Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.09f))
                        ) {
                            if (frac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(if (done) Color(0xFF22C55E) else accent)
                                )
                            }
                        }
                        Text(
                            text = "${mission.progress}/${mission.target}",
                            color = if (done) Color(0xFF86EFAC) else Color(0xFF9CA3AF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (idx < lastMissionIdx) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(Color.White.copy(alpha = 0.07f))
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (missionsState.bonusClaimed) "★ Bonus Semua Misi Diterima (+${missionsState.bonusXp} XP)" else "★ Bonus Semua Misi (+${missionsState.bonusXp} XP)",
                color = if (missionsState.bonusClaimed) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Cek Lv 1–10 >",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onOpenLevels() }
            )
        }
    }
}


@Composable
private fun DailyMissionsV2ProfileCard(
    missionState: DailyMissionUiState,
    levelSpec: com.ikyvortex.vortexmusic.streak.ListenerLevelSpec,
    cardBgBrush: Brush,
    cardBorderBrush: Brush,
    onMissionClick: (DailyMissionProgressItem) -> Unit,
    onOpenAllLevels: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current.primaryColor
    val activeGreen = if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
    val badgeBg = if (isDark) Color(0xFF14532D).copy(alpha = 0.45f) else Color(0xFFDCFCE7)
    val textPrimary = if (isDark) Color.White else Color(0xFF0F172A)
    val textMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val chipBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val itemBg = if (isDark) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.035f)
    val borderSubtle = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBgBrush, RoundedCornerShape(20.dp))
            .border(1.dp, cardBorderBrush, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("profile_daily_missions_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Misi Harian • Level ${levelSpec.level}",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${levelSpec.title} • +${missionState.xpEarnedTodayFromMissions} XP hari ini",
                        fontSize = 11.5.sp,
                        color = textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (missionState.allClearBonusClaimed) badgeBg else chipBg)
                        .border(
                            0.75.dp,
                            if (missionState.allClearBonusClaimed) activeGreen.copy(alpha = 0.5f) else borderSubtle,
                            CircleShape
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${missionState.completedCount}/${missionState.totalCount}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (missionState.allClearBonusClaimed) activeGreen else textPrimary,
                        softWrap = false
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                missionState.items.forEach { item ->
                    val completed = item.isCompleted
                    val iconRes = missionV2MetricIconRes(item.spec.metric)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (completed) activeGreen.copy(alpha = if (isDark) 0.10f else 0.08f) else itemBg
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (completed) activeGreen.copy(alpha = 0.42f) else borderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onMissionClick(item) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (completed) badgeBg else chipBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(if (completed) R.drawable.check else iconRes),
                                    contentDescription = null,
                                    tint = if (completed) activeGreen else accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.spec.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.spec.description,
                                    fontSize = 11.sp,
                                    color = textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (completed) badgeBg else chipBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (completed) "✓ +${item.spec.rewardXp} XP" else "+${item.spec.rewardXp} XP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (completed) activeGreen else textPrimary,
                                    softWrap = false
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(chipBg)
                            ) {
                                if (item.progressFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(item.progressFraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(if (completed) activeGreen else accent)
                                    )
                                }
                            }

                            Text(
                                text = "${item.clampedProgress}/${item.spec.target}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (completed) activeGreen else textMuted,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (missionState.allClearBonusClaimed) badgeBg else chipBg)
                    .border(
                        0.75.dp,
                        if (missionState.allClearBonusClaimed) activeGreen.copy(alpha = 0.45f) else borderSubtle,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onOpenAllLevels)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.star),
                        contentDescription = null,
                        tint = if (missionState.allClearBonusClaimed) activeGreen else accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Bonus Semua Misi (+${missionState.allClearBonusXp} XP)",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (missionState.allClearBonusClaimed) activeGreen else textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (missionState.allClearBonusClaimed) "✓ Diterima" else "Cek Lv 1–10 >",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (missionState.allClearBonusClaimed) activeGreen else textMuted,
                    softWrap = false
                )
            }
        }
    }
}

private fun missionV2MetricIconRes(metric: DailyMissionMetric): Int = when (metric) {
    DailyMissionMetric.PLAY_SONGS,
    DailyMissionMetric.DISTINCT_SONGS_TODAY -> R.drawable.music_note
    DailyMissionMetric.LISTEN_MINUTES -> R.drawable.timer
    DailyMissionMetric.DISTINCT_ARTISTS_TODAY,
    DailyMissionMetric.VISIT_ARTIST -> R.drawable.artist
    DailyMissionMetric.LIKE_SONG -> R.drawable.favorite
    DailyMissionMetric.OPEN_LYRICS -> R.drawable.lyrics
    DailyMissionMetric.SEARCH_MUSIC -> R.drawable.search
    DailyMissionMetric.VISIT_PLAYLIST -> R.drawable.playlist_play
    DailyMissionMetric.ADD_TO_PLAYLIST -> R.drawable.playlist_add
    DailyMissionMetric.DOWNLOAD_SONG -> R.drawable.download
}
