/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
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
import androidx.compose.ui.graphics.luminance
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
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.utils.liquidGlassPill
import com.ikyvortex.vortexmusic.ui.utils.obsidianGlassSurface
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

@Composable
private fun Modifier.profileObsidianCard(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp),
    corner: androidx.compose.ui.unit.Dp = 20.dp,
    isHighlighted: Boolean = false,
    accentCyan: Boolean = false,
): Modifier {
    return if (com.ikyvortex.vortexmusic.ui.theme.SoftMap.active) {
        val fallbackBrush = Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        this.softProfileCard(fallbackBrush, shape, corner)
    } else {
        this.obsidianGlassSurface(
            shape = shape,
            isHighlighted = isHighlighted,
            accentCyan = accentCyan,
        )
    }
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

    val effectiveStreakDays = streakState.currentStreak
    val levelSpec = journeyState.levelSpec
    val (periodSeconds, periodSongs) = remember(journeyState, selectedPeriod) {
        journeyState.summaryForPeriod(selectedPeriod)
    }
    val periodHours = (periodSeconds / 3600L).toInt()
    val periodMinutes = ((periodSeconds % 3600L) / 60L).toInt()

    val bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val isSoftProfile = com.ikyvortex.vortexmusic.ui.theme.SoftMap.active
    val isDarkProfile = !com.ikyvortex.vortexmusic.ui.theme.SoftMap.light
    val cyanAccent = if (isDarkProfile) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep
    val obsidianTextPrimary = if (isSoftProfile) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
    else if (isDarkProfile) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val obsidianTextMuted = if (isSoftProfile) com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)
    else if (isDarkProfile) VortexObsidianGlass.MutedSlate else Color(0xFF475569)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (!isSoftProfile && isDarkProfile) Color.Transparent
                else com.ikyvortex.vortexmusic.ui.theme.SoftMap.screenBg(0xFF050507)
            )
            .drawBehind {
                if (!isSoftProfile && isDarkProfile) {
                    val w = size.width
                    val h = size.height
                    val wavePath = Path().apply {
                        moveTo(0f, h * 0.16f)
                        cubicTo(
                            w * 0.35f, h * 0.10f,
                            w * 0.58f, h * 0.02f,
                            w * 0.78f, 0f
                        )
                        lineTo(w, 0f)
                        lineTo(w, h * 0.24f)
                        cubicTo(
                            w * 0.65f, h * 0.20f,
                            w * 0.30f, h * 0.23f,
                            0f, h * 0.16f
                        )
                        close()
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                VortexObsidianGlass.CyanNeon.copy(alpha = 0.06f),
                                Color.Transparent,
                            )
                        )
                    )
                }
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
                        ProfileWaveformLogoIcon(modifier = Modifier.size(30.dp))
                        Text(
                            text = stringResource(R.string.profile),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = obsidianTextPrimary,
                            letterSpacing = (-0.45).sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .obsidianGlassSurface(shape = CircleShape)
                                .clickable { showQuickToolsSheet = true }
                                .testTag("profile_quick_tools_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.history),
                                contentDescription = stringResource(R.string.profile_quick_tools_cd),
                                tint = obsidianTextPrimary.copy(alpha = 0.92f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .obsidianGlassSurface(shape = CircleShape, accentCyan = true)
                                .clickable { navController.navigate("settings") }
                                .testTag("profile_settings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileGearIcon(modifier = Modifier.size(19.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .obsidianGlassSurface(shape = CircleShape)
                                .clickable { showShareCanvasDialog = true }
                                .testTag("profile_share_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.share),
                                contentDescription = stringResource(R.string.profile_share_stats_cd),
                                tint = if (isSoftProfile) obsidianTextPrimary else cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Clean Monochrome: avatar tengah + ambient blur redup, nama, badge, @handle, bio
            item(key = "profile_clean_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("profile_banner_container"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clickable { showEditProfileDialog = true }
                            .testTag("profile_avatar_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (localAvatarUri.isNotBlank()) {
                            AsyncImage(
                                model = localAvatarUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(120.dp)
                                    .alpha(0.20f)
                                    .blur(36.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(obsidianTextPrimary.copy(alpha = 0.10f), Color.Transparent)
                                        ),
                                        CircleShape
                                    )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .clip(CircleShape)
                                .background(obsidianTextPrimary.copy(alpha = 0.08f)),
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
                                EmptyAvatarSilhouetteIcon(modifier = Modifier.size(44.dp))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = 10.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF181B24), CircleShape)
                                .clickable { showEditProfileDialog = true }
                                .testTag("profile_edit_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.edit),
                                contentDescription = stringResource(R.string.profile_edit_title),
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { showEditProfileDialog = true }
                    ) {
                        Text(
                            text = displayName,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = obsidianTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        VerifiedSealBadgeIcon(modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = displayHandle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = obsidianTextMuted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (localBio.isBlank() || localBio == "Belum ada bio") stringResource(R.string.profile_no_bio) else localBio,
                        fontSize = 12.5.sp,
                        color = obsidianTextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                bannerMediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("profile_upload_banner_button")
                    ) {
                        Text(
                            text = if (localBannerUri.isBlank()) stringResource(R.string.profile_banner_photo_video) else if (localBannerIsVideo) stringResource(R.string.profile_change_video) else stringResource(R.string.profile_change_banner),
                            fontSize = 11.sp,
                            color = obsidianTextMuted.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Statistik typographic: 1 baris polos dipisah garis vertikal tipis
            item(key = "profile_typo_stats") {
                val sepColor = obsidianTextPrimary.copy(alpha = 0.16f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${effectiveStreakDays} " + stringResource(R.string.streak_days_count, effectiveStreakDays).substringAfter(" "),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = obsidianTextPrimary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showStreakModal = true }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("profile_streak_card")
                    )
                    Box(Modifier.width(1.dp).height(18.dp).background(sepColor))
                    Text(
                        text = "${formatDotNumber(journeyState.totalHours)} " + stringResource(R.string.unit_hours),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = obsidianTextPrimary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showListeningDetailModal = true }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("profile_daily_record_card")
                    )
                    Box(Modifier.width(1.dp).height(18.dp).background(sepColor))
                    Text(
                        text = "${formatDotNumber(journeyState.totalSongsPlayed)} " + stringResource(R.string.songs),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = obsidianTextPrimary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showMonthlyRecordModal = true }
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .testTag("profile_monthly_record_card")
                    )
                }
            }

            // Level & XP: 1 garis tipis 3dp putih/silver
            item(key = "profile_thin_level") {
                val thinProgress by animateFloatAsState(
                    targetValue = journeyState.xpProgressFraction,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "profileThinXp"
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLevelModal = true }
                        .padding(vertical = 8.dp)
                        .testTag("profile_level_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lv.${levelSpec.level} ${levelSpec.title}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = obsidianTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${formatDotNumber(journeyState.xp)} / ${formatDotNumber(journeyState.xpTargetForCurrentBanner)} XP",
                            fontSize = 12.sp,
                            color = obsidianTextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(obsidianTextPrimary.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(thinProgress.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFFCBD5E1), Color.White)
                                            .map { c -> if (isDarkProfile) c else obsidianTextPrimary }
                                    )
                                )
                        )
                    }
                }
            }

            if (false) item(key = "profile_identity_header") {
                val cardShape = RoundedCornerShape(22.dp)
                val useLightHeroText = localBannerUri.isNotBlank() || (isDarkProfile && !isSoftProfile)
                val heroFg = if (useLightHeroText) Color.White else com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                val heroSub = if (useLightHeroText) Color(0xFFD0D5E0) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF64748BL)
                val heroBio = if (useLightHeroText) Color(0xFF9EA4B0) else com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF64748BL)
                val headerCardBrush = Brush.verticalGradient(
                    colors = listOf(
                        com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF171922L),
                        com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0E1016L)
                    )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .let { mod ->
                            if (isSoftProfile) {
                                mod.softProfileCard(headerCardBrush, cardShape, 22.dp)
                            } else {
                                mod
                                    .clip(cardShape)
                                    .background(headerCardBrush, cardShape)
                                    .border(
                                        width = 1.dp,
                                        color = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(
                                            alpha = if (isDarkProfile) 0.14f else 0.10f
                                        ),
                                        shape = cardShape
                                    )
                            }
                        }
                        .testTag("profile_banner_container")
                ) {
                    // Custom photo/video banner or subtle monochrome vinyl grooves
                    if (localBannerUri.isNotBlank()) {
                        if (localBannerIsVideo) {
                            LoopingVideoBanner(
                                videoUriString = localBannerUri,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(cardShape)
                            )
                        } else {
                            AsyncImage(
                                model = localBannerUri,
                                contentDescription = "Banner Profil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(cardShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x45050609),
                                            Color(0x9908090D),
                                            Color(0xD808090D)
                                        )
                                    )
                                )
                        )
                    } else if (!isSoftProfile) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val vinylCenter = Offset(w * 0.90f, h * 0.50f)
                            val maxVinylRadius = w * 0.44f
                            val ringBaseColor = if (isDarkProfile) Color.White else Color(0xFF0F172A)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        ringBaseColor.copy(alpha = if (isDarkProfile) 0.10f else 0.06f),
                                        ringBaseColor.copy(alpha = 0.03f),
                                        Color.Transparent
                                    ),
                                    center = vinylCenter,
                                    radius = maxVinylRadius
                                ),
                                radius = maxVinylRadius,
                                center = vinylCenter
                            )
                            for (ring in 1..5) {
                                val r = maxVinylRadius * (0.28f + ring * 0.13f)
                                drawCircle(
                                    color = ringBaseColor.copy(
                                        alpha = if (ring % 2 == 0) {
                                            if (isDarkProfile) 0.09f else 0.06f
                                        } else {
                                            if (isDarkProfile) 0.05f else 0.035f
                                        }
                                    ),
                                    radius = r,
                                    center = vinylCenter,
                                    style = Stroke(width = if (ring == 2) 1.3.dp.toPx() else 0.8.dp.toPx())
                                )
                            }
                        }
                    }

                    // Upload Banner Pill (Top-Right)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 12.dp)
                            .clip(CircleShape)
                            .background(
                                if (useLightHeroText) Color(0x8A0D1017)
                                else com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.08f),
                                CircleShape
                            )
                            .border(
                                width = 1.dp,
                                color = if (useLightHeroText) Color.White.copy(alpha = 0.22f)
                                else com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.18f),
                                shape = CircleShape
                            )
                            .clickable {
                                bannerMediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("profile_upload_banner_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.edit),
                                contentDescription = "Upload Banner Foto atau Video",
                                tint = heroFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (localBannerUri.isBlank()) stringResource(R.string.profile_banner_photo_video) else if (localBannerIsVideo) stringResource(R.string.profile_change_video) else stringResource(R.string.profile_change_banner),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = heroFg
                            )
                        }
                    }

                    // Identity Row (Avatar + Name/Handle/Bio)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 46.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clickable { showEditProfileDialog = true }
                                .testTag("profile_avatar_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.linearGradient(
                                            colors = if (useLightHeroText) {
                                                listOf(Color.White, Color(0xFF94A3B8), Color.White)
                                            } else {
                                                listOf(
                                                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white,
                                                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = 0.5f),
                                                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                                )
                                            }
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF14161DL)),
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
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 2.dp, bottom = 2.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF181B24), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable { showEditProfileDialog = true }
                                    .testTag("profile_edit_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.edit),
                                    contentDescription = stringResource(R.string.profile_edit_title),
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showEditProfileDialog = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = heroFg,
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

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = displayHandle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = heroSub,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "✦",
                                    fontSize = 10.sp,
                                    color = heroSub
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Text(
                                text = if (localBio.isBlank() || localBio == "Belum ada bio") stringResource(R.string.profile_no_bio) else localBio,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = heroBio,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (false) item(key = "profile_level_card") {
                val animatedXpProgress by animateFloatAsState(
                    targetValue = journeyState.xpProgressFraction,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                    label = "profileXpProgress"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .profileObsidianCard(
                            shape = RoundedCornerShape(20.dp),
                            corner = 20.dp,
                            accentCyan = true
                        )
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        (if (isSoftProfile) com.ikyvortex.vortexmusic.ui.theme.SoftMap.white else VortexObsidianGlass.CyanNeon).copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.16f, size.height * 0.5f),
                                    radius = size.height * 0.95f
                                ),
                                radius = size.height * 0.95f,
                                center = Offset(size.width * 0.16f, size.height * 0.5f)
                            )
                        }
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
                            modifier = Modifier.size(64.dp),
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
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSoftProfile) com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFD0D5E0L) else cyanAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = levelSpec.title,
                                        fontSize = 18.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = obsidianTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Icon(
                                    painter = painterResource(R.drawable.navigate_next),
                                    contentDescription = "Lihat Level",
                                    tint = if (isSoftProfile) obsidianTextPrimary.copy(alpha = 0.72f) else cyanAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = levelSpec.subtitle,
                                fontSize = 12.sp,
                                color = obsidianTextMuted,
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
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDarkProfile) Color.White.copy(alpha = 0.09f)
                                            else Color.Black.copy(alpha = 0.08f)
                                        )
                                ) {
                                    if (animatedXpProgress > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedXpProgress)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = if (isSoftProfile) listOf(
                                                            com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFD8DEE9L),
                                                            com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                                        ) else listOf(
                                                            VortexObsidianGlass.CyanNeonDeep,
                                                            VortexObsidianGlass.CyanNeon,
                                                            VortexObsidianGlass.CyanNeonBright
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
                                                color = if (isSoftProfile) obsidianTextPrimary else VortexObsidianGlass.CyanNeonBright,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        ) {
                                            append(formatDotNumber(journeyState.xp))
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = obsidianTextMuted,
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
            }

            if (false) item(key = "profile_records_row") {
                val activeTier = StreakTier.fromStreak(effectiveStreakDays)
                val activeFlameVisual = activeTier.toVisual()
                val statCardShape = RoundedCornerShape(18.dp)
                val statCardBrush = Brush.verticalGradient(
                    colors = listOf(
                        com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF171922L),
                        com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF0F1117L)
                    )
                )
                val statCardBorder = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(
                    alpha = if (isDarkProfile) 0.12f else 0.09f
                )
                val statValueColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                val statLabelColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFFB0B6C2L)
                val statSubColor = com.ikyvortex.vortexmusic.ui.theme.SoftMap.c(0xFF9EA4B0L)

                // 3 Separate Stat Cards: Streak | Rekor Harian | Rekor Bulanan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Box 1: Streak
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .let { mod ->
                                if (isSoftProfile) {
                                    mod.softProfileCard(statCardBrush, statCardShape, 18.dp)
                                } else {
                                    mod
                                        .clip(statCardShape)
                                        .background(statCardBrush, statCardShape)
                                        .drawBehind {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        activeFlameVisual.glowColor.copy(
                                                            alpha = if (effectiveStreakDays > 0) 0.24f else 0.08f
                                                        ),
                                                        Color.Transparent
                                                    ),
                                                    center = Offset(size.width * 0.5f, size.height * 0.28f),
                                                    radius = size.width * 0.72f
                                                ),
                                                radius = size.width * 0.72f,
                                                center = Offset(size.width * 0.5f, size.height * 0.28f)
                                            )
                                        }
                                        .border(1.dp, statCardBorder, statCardShape)
                                }
                            }
                            .clickable { showStreakModal = true }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                            .testTag("profile_streak_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StreakFlameIcon(
                            flame = activeFlameVisual,
                            size = 28.dp,
                            animated = true,
                            animationTriggerToken = streakState.animationTriggerToken
                        )
                        Text(
                            text = stringResource(R.string.streak_label),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statLabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.streak_days_count, effectiveStreakDays),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statValueColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MiniColorfulFlameIcon(
                                flameColor = activeFlameVisual.outerColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (effectiveStreakDays > 0) stringResource(R.string.profile_keep_listening) else stringResource(R.string.profile_start_listening),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = statSubColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Box 2: Rekor Harian
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .let { mod ->
                                if (isSoftProfile) {
                                    mod.softProfileCard(statCardBrush, statCardShape, 18.dp)
                                } else {
                                    mod
                                        .clip(statCardShape)
                                        .background(statCardBrush, statCardShape)
                                        .border(1.dp, statCardBorder, statCardShape)
                                }
                            }
                            .clickable { showDailyRecordModal = true }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                            .testTag("profile_daily_record_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MonochromeClockIcon(modifier = Modifier.size(26.dp))
                        Text(
                            text = stringResource(R.string.profile_daily_record),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statLabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = journeyState.dailyRecordCompactText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statValueColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MonochromeStarIcon(modifier = Modifier.size(11.dp))
                            Text(
                                text = stringResource(R.string.profile_best_day),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = statSubColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Box 3: Rekor Bulanan
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .let { mod ->
                                if (isSoftProfile) {
                                    mod.softProfileCard(statCardBrush, statCardShape, 18.dp)
                                } else {
                                    mod
                                        .clip(statCardShape)
                                        .background(statCardBrush, statCardShape)
                                        .border(1.dp, statCardBorder, statCardShape)
                                }
                            }
                            .clickable { showMonthlyRecordModal = true }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                            .testTag("profile_monthly_record_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MonochromeCalendarIcon(modifier = Modifier.size(26.dp))
                        Text(
                            text = stringResource(R.string.profile_monthly_record),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statLabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = journeyState.monthlyRecordHoursText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statValueColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MonochromeCrownIcon(modifier = Modifier.size(11.dp))
                            Text(
                                text = stringResource(R.string.profile_best_month),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = statSubColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(key = "profile_listening_summary_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .profileObsidianCard(shape = RoundedCornerShape(20.dp), corner = 20.dp)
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
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(15.dp)
                                        .clip(CircleShape)
                                        .background(if (isSoftProfile) obsidianTextPrimary else cyanAccent)
                                )
                                MonochromeBarChartIcon(modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.profile_listening_summary),
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = obsidianTextPrimary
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
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSoftProfile) obsidianTextMuted else cyanAccent
                                )
                                Icon(
                                    painter = painterResource(R.drawable.navigate_next),
                                    contentDescription = null,
                                    tint = if (isSoftProfile) obsidianTextMuted else cyanAccent,
                                    modifier = Modifier.size(16.dp)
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
                                                fontSize = 34.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = obsidianTextPrimary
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
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSoftProfile) obsidianTextPrimary else cyanAccent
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
                                        color = obsidianTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .width(0.8.dp)
                                    .height(46.dp)
                                    .background(
                                        if (isDarkProfile) VortexObsidianGlass.CyanNeon.copy(alpha = 0.22f)
                                        else Color.Black.copy(alpha = 0.12f)
                                    )
                            )

                            Row(
                                modifier = Modifier.weight(0.9f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.music_note),
                                    contentDescription = null,
                                    tint = if (isSoftProfile) obsidianTextPrimary else cyanAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        text = formatDotNumber(periodSongs),
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = obsidianTextPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.profile_total_songs),
                                        fontSize = 12.sp,
                                        color = obsidianTextMuted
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
                                        .liquidGlassPill(isSelected = selected, shape = CircleShape)
                                        .clickable { selectedPeriod = period }
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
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
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = when {
                                            isSoftProfile -> com.ikyvortex.vortexmusic.ui.theme.SoftMap.white
                                            selected && isDarkProfile -> Color(0xFFE0F2FE)
                                            selected && !isDarkProfile -> VortexObsidianGlass.CyanNeonDeep
                                            else -> obsidianTextMuted
                                        }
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
                        .profileObsidianCard(shape = RoundedCornerShape(20.dp), corner = 20.dp)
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
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(15.dp)
                                        .clip(CircleShape)
                                        .background(if (isSoftProfile) obsidianTextPrimary else cyanAccent)
                                )
                                MonochromeStarIcon(modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.profile_top_songs_title),
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = obsidianTextPrimary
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
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSoftProfile) obsidianTextMuted else cyanAccent
                                )
                                Icon(
                                    painter = painterResource(R.drawable.navigate_next),
                                    contentDescription = null,
                                    tint = if (isSoftProfile) obsidianTextMuted else cyanAccent,
                                    modifier = Modifier.size(16.dp)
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
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isDarkProfile) Color(0xFF0A0D14) else Color(0xFFE2E8F0))
                                    .border(
                                        0.9.dp,
                                        VortexObsidianGlass.CyanNeon.copy(alpha = if (isDarkProfile) 0.36f else 0.22f),
                                        RoundedCornerShape(14.dp)
                                    ),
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
                                    GeometricLinkinPrismArt(modifier = Modifier.size(42.dp))
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = topSong?.title ?: stringResource(R.string.profile_no_songs_yet),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = obsidianTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = topSong?.artist ?: stringResource(R.string.profile_play_to_start),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = obsidianTextMuted,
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSoftProfile) obsidianTextMuted else VortexObsidianGlass.CyanNeonBright
                                    )
                                }
                            }

                            if (topSong != null) {
                                Spacer(modifier = Modifier.width(10.dp))

                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .obsidianGlassSurface(
                                            shape = CircleShape,
                                            isHighlighted = true,
                                            accentCyan = true,
                                            baseTint = cyanAccent.copy(alpha = if (isDarkProfile) 0.22f else 0.14f)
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
                                        tint = if (isSoftProfile) obsidianTextPrimary else if (isDarkProfile) VortexObsidianGlass.CyanNeonBright else VortexObsidianGlass.CyanNeonDeep,
                                        modifier = Modifier.size(21.dp)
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
                        .profileObsidianCard(
                            shape = RoundedCornerShape(20.dp),
                            corner = 20.dp,
                            accentCyan = true
                        )
                        .clickable { showLevelModal = true }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                        .testTag("profile_achievement_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonochromeTrophyIcon(modifier = Modifier.size(46.dp))

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .width(0.8.dp)
                                .height(42.dp)
                                .background(
                                    if (isDarkProfile) VortexObsidianGlass.CyanNeon.copy(alpha = 0.22f)
                                    else Color.Black.copy(alpha = 0.12f)
                                )
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.profile_you_are_at),
                                fontSize = 11.5.sp,
                                color = obsidianTextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${stringResource(R.string.profile_level_label, levelSpec.level)} – ${levelSpec.title}!",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = obsidianTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.profile_keep_listening_favorite),
                                fontSize = 12.sp,
                                color = obsidianTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        RisingBarsArrowIcon(modifier = Modifier.size(42.dp))
                    }
                }
            }

            item(key = "profile_backup_restore_stats_card") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .profileObsidianCard(shape = RoundedCornerShape(20.dp), corner = 20.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("profile_backup_stats_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(15.dp)
                                    .clip(CircleShape)
                                    .background(if (isSoftProfile) obsidianTextPrimary else cyanAccent)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.profile_backup_restore_stats),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = obsidianTextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.profile_backup_restore_stats_desc),
                                    fontSize = 11.5.sp,
                                    color = obsidianTextMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .obsidianGlassSurface(shape = RoundedCornerShape(14.dp))
                                    .clickable {
                                        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
                                        exportAllStatsLauncher.launch(
                                            "Statistik_Musik_${LocalDateTime.now().format(formatter)}.json"
                                        )
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag("profile_export_stats_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.backup),
                                    contentDescription = null,
                                    tint = obsidianTextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.profile_backup_file),
                                    color = obsidianTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .obsidianGlassSurface(
                                        shape = RoundedCornerShape(14.dp),
                                        isHighlighted = true,
                                        accentCyan = true,
                                        baseTint = if (isSoftProfile) null else cyanAccent.copy(alpha = if (isDarkProfile) 0.24f else 0.16f)
                                    )
                                    .clickable {
                                        importAllStatsLauncher.launch(
                                            arrayOf("application/json", "application/octet-stream", "*/*")
                                        )
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag("profile_import_stats_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.restore),
                                    contentDescription = null,
                                    tint = if (isSoftProfile) obsidianTextPrimary else if (isDarkProfile) VortexObsidianGlass.CyanNeonBright else VortexObsidianGlass.CyanNeonDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.profile_restore_file),
                                    color = if (isSoftProfile) obsidianTextPrimary else if (isDarkProfile) Color(0xFFE0F2FE) else VortexObsidianGlass.CyanNeonDeep,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
            onDismiss = { showDailyRecordModal = false }
        )
    }

    if (showMonthlyRecordModal) {
        MonthlyRecordDetailDialog(
            journeyState = journeyState,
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
            val alpha = if (isActive) (0.38f + baseFrac * 0.62f).coerceIn(0.38f, 1f) else 0.24f
            val barColor = if (com.ikyvortex.vortexmusic.ui.theme.SoftMap.active || !com.ikyvortex.vortexmusic.ui.theme.SoftMap.light) {
                if (com.ikyvortex.vortexmusic.ui.theme.SoftMap.active) {
                    com.ikyvortex.vortexmusic.ui.theme.SoftMap.white.copy(alpha = alpha)
                } else if (baseFrac > 0.55f) {
                    Color.White.copy(alpha = alpha)
                } else {
                    Color(0xFF94A3B8).copy(alpha = alpha * 0.85f)
                }
            } else if (baseFrac > 0.55f) {
                Color(0xFF0F172A).copy(alpha = alpha)
            } else {
                Color(0xFF64748B).copy(alpha = alpha * 0.85f)
            }
            drawLine(
                color = barColor,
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

                Box(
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
                            text = journeyState.dailyRecordFullText,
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
                            text = journeyState.monthlyRecordHoursText,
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
