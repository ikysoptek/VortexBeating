/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens.wrapped

import android.app.Activity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.ConclusionPage
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.PlaylistPage
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedComparisonScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedDayOfWeekScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedDiscoveryScoreScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedIntro
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedMinutesScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedMinutesTease
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedRepeatOffenderScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedShareCardScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTimeOfDayScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTop5AlbumsScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTop5ArtistsScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTop5SongsScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTopAlbumScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTopArtistAlbumsScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTopArtistScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTopSongScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTotalAlbumsScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTotalArtistsScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.pages.WrappedTotalSongsScreen
import kotlinx.coroutines.launch

sealed class WrappedScreenType {
    object Welcome : WrappedScreenType()
    object MinutesTease : WrappedScreenType()
    object MinutesReveal : WrappedScreenType()
    object TotalSongs : WrappedScreenType()
    object TopSongReveal : WrappedScreenType()
    object Top5Songs : WrappedScreenType()
    object TotalAlbums : WrappedScreenType()
    object TopAlbumReveal : WrappedScreenType()
    object Top5Albums : WrappedScreenType()
    object TotalArtists : WrappedScreenType()
    object TopArtistReveal : WrappedScreenType()
    object Top5Artists : WrappedScreenType()
    object TopArtistAlbums : WrappedScreenType()
    object DayOfWeek : WrappedScreenType()
    object TimeOfDay : WrappedScreenType()
    object RepeatOffender : WrappedScreenType()
    object DiscoveryScore : WrappedScreenType()
    object Comparison : WrappedScreenType()
    object ShareCard : WrappedScreenType()
    object Playlist : WrappedScreenType()
    object Conclusion : WrappedScreenType()
}

internal val LocalWrappedAudioService = staticCompositionLocalOf<WrappedAudioService?> { null }

@Composable
fun WrappedScreen(navController: NavController) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current

    val manager = remember {
        provideWrappedManager(context)
    }
    val audioService = remember {
        WrappedAudioService(context)
    }

    DisposableEffect(Unit) {
        val wasPlaying = playerConnection?.isPlaying?.value == true
        if (wasPlaying) {
            playerConnection?.player?.pause()
        }
        onDispose {
            audioService.release()
        }
    }

    LaunchedEffect(Unit) {
        manager.prepare()
    }

    CompositionLocalProvider(
        LocalWrappedManager provides manager,
        LocalWrappedAudioService provides audioService
    ) {
        WrappedScreenContent(navController = navController)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WrappedScreenContent(navController: NavController) {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val manager = LocalWrappedManager.current
    val audioService = LocalWrappedAudioService.current
    val state by manager.state.collectAsState()
    val isMuted = audioService?.isMuted?.collectAsState()?.value ?: false
    val messagePair = remember(state.totalMinutes) {
        WrappedRepository.getMessage(state.totalMinutes)
    }

    val screens = remember {
        listOf(
            WrappedScreenType.Welcome,
            WrappedScreenType.MinutesTease,
            WrappedScreenType.MinutesReveal,
            WrappedScreenType.TotalSongs,
            WrappedScreenType.TopSongReveal,
            WrappedScreenType.Top5Songs,
            WrappedScreenType.TotalAlbums,
            WrappedScreenType.Top5Albums,
            WrappedScreenType.TotalArtists,
            WrappedScreenType.TopArtistReveal,
            WrappedScreenType.Top5Artists,
            WrappedScreenType.TopArtistAlbums,
            WrappedScreenType.DayOfWeek,
            WrappedScreenType.TimeOfDay,
            WrappedScreenType.RepeatOffender,
            WrappedScreenType.DiscoveryScore,
            WrappedScreenType.Comparison,
            WrappedScreenType.ShareCard,
            WrappedScreenType.Playlist,
            WrappedScreenType.Conclusion
        )
    }
    val pagerState = rememberPagerState(pageCount = { screens.size })
    val lifecycleOwner = LocalLifecycleOwner.current

    // ---- Gaya Instagram Story: bar progres per slide, otomatis lanjut, tahan = jeda ----
    var isPaused by remember { mutableStateOf(false) }
    var progressPage by remember { mutableIntStateOf(-1) }
    val storyProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(pagerState.currentPage, isPaused) {
        val page = pagerState.currentPage
        if (progressPage != page) {
            storyProgress.snapTo(0f)
            progressPage = page
        }
        val type = screens[page]
        val manual = type is WrappedScreenType.Welcome ||
            type is WrappedScreenType.ShareCard ||
            type is WrappedScreenType.Playlist ||
            type is WrappedScreenType.Conclusion
        if (manual) {
            storyProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPaused) return@LaunchedEffect
        val remaining = ((1f - storyProgress.value) * STORY_SLIDE_MS).toInt().coerceAtLeast(1)
        storyProgress.animateTo(
            1f,
            androidx.compose.animation.core.tween(remaining, easing = androidx.compose.animation.core.LinearEasing)
        )
        if (page < screens.lastIndex) pagerState.animateScrollToPage(page + 1)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioService?.pause()
                Lifecycle.Event.ON_RESUME -> audioService?.resume()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(pagerState.currentPage, state.trackMap) {
        if (state.trackMap.isNotEmpty()) {
            val currentScreen = screens[pagerState.currentPage]
            audioService?.playTrack(state.trackMap[currentScreen])
        }
    }

    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Scaffold(
        containerColor = Color.Black
    ) { internalPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(internalPadding)
                .pointerInput(pagerState) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            coroutineScope.launch {
                                if (offset.x < size.width * 0.3f) {
                                    if (pagerState.currentPage > 0) {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                } else if (pagerState.currentPage < screens.lastIndex) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        }
                    )
                }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (screens[page]) {
                    is WrappedScreenType.Welcome -> WrappedIntro {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(page = 1)
                        }
                    }

                    is WrappedScreenType.MinutesTease -> WrappedMinutesTease(
                        isVisible = pagerState.currentPage == page,
                        onNavigateForward = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(page = 2)
                            }
                        }
                    )

                    is WrappedScreenType.MinutesReveal -> WrappedMinutesScreen(
                        range = Pair(messagePair.tease, messagePair.reveal),
                        totalMinutes = state.totalMinutes,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TotalSongs -> WrappedTotalSongsScreen(
                        uniqueSongCount = state.uniqueSongCount,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TopSongReveal -> WrappedTopSongScreen(
                        topSong = state.topSongs.firstOrNull(),
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.Top5Songs -> WrappedTop5SongsScreen(
                        topSongs = state.topSongs,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TotalAlbums -> WrappedTotalAlbumsScreen(
                        uniqueAlbumCount = state.totalAlbums,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TopAlbumReveal -> WrappedTopAlbumScreen(
                        topAlbum = state.topAlbum,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.Top5Albums -> WrappedTop5AlbumsScreen(
                        topAlbums = state.top5Albums,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TotalArtists -> WrappedTotalArtistsScreen(
                        uniqueArtistCount = state.uniqueArtistCount,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TopArtistReveal -> WrappedTopArtistScreen(
                        topArtist = state.topArtists.firstOrNull(),
                        fallbackThumb = state.artistFallbackThumbs[state.topArtists.firstOrNull()?.id],
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.Top5Artists -> WrappedTop5ArtistsScreen(
                        topArtists = state.topArtists,
                        fallbackThumbs = state.artistFallbackThumbs,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TopArtistAlbums -> WrappedTopArtistAlbumsScreen(
                        topArtistName = state.topArtists.firstOrNull()?.artist?.name,
                        topArtistAlbums = state.topArtistAlbums,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.DayOfWeek -> WrappedDayOfWeekScreen(
                        listeningByDayOfWeek = state.listeningByDayOfWeek,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.TimeOfDay -> WrappedTimeOfDayScreen(
                        listeningByTimeOfDay = state.listeningByTimeOfDay,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.RepeatOffender -> WrappedRepeatOffenderScreen(
                        repeatOffenderSong = state.repeatOffenderSong,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.DiscoveryScore -> WrappedDiscoveryScoreScreen(
                        discoveryScore = state.discoveryScore,
                        uniqueArtistCount = state.uniqueArtistCount,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.Comparison -> WrappedComparisonScreen(
                        currentMinutes = state.totalMinutes,
                        previousMonthMinutes = state.previousMonthMinutes,
                        currentUniqueSongs = state.uniqueSongCount,
                        previousMonthUniqueSongs = state.previousMonthUniqueSongs,
                        currentUniqueArtists = state.uniqueArtistCount,
                        previousMonthUniqueArtists = state.previousMonthUniqueArtists,
                        monthOverMonthChange = state.monthOverMonthChange,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.ShareCard -> WrappedShareCardScreen(
                        state = state,
                        isVisible = pagerState.currentPage == page
                    )

                    is WrappedScreenType.Playlist -> PlaylistPage()
                    is WrappedScreenType.Conclusion -> ConclusionPage(onClose = { navController.popBackStack() })
                }
            }

            // Top Story Progress & Controls Overlay (pure monochrome white)
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = topPadding.coerceAtLeast(14.dp),
                        start = 16.dp,
                        end = 16.dp
                    )
            ) {
                // Bar progres bergaya Instagram Story (segmen aktif terisi otomatis)
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                ) {
                    screens.indices.forEach { idx ->
                        val fraction = when {
                            idx < pagerState.currentPage -> 1f
                            idx == pagerState.currentPage -> storyProgress.value
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                    .background(Color.White)
                            )
                        }
                    }
                }

                // Header Row: Close button, Page counter pill, Mute/Unmute button
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { navController.popBackStack() }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.close),
                            contentDescription = stringResource(R.string.close),
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = { audioService?.toggleMute() }
                    ) {
                        val iconRes = if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                        val contentDesc = if (isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute)
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = contentDesc,
                            tint = Color.White
                        )
                    }
                }
            }

        }
    }
}

/** Lama tiap slide Recap sebelum otomatis lanjut (ms), seperti Instagram Story. */
private const val STORY_SLIDE_MS = 7000
