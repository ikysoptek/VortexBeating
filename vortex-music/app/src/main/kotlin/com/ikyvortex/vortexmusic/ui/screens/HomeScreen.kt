/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens
import com.ikyvortex.vortexmusic.ui.screens.wrapped.WrappedConstants

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import com.ikyvortex.vortexmusic.ui.theme.AuraAnimatedVisibility
import com.ikyvortex.vortexmusic.ui.theme.AuraTransitions
import com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme
import com.ikyvortex.vortexmusic.ui.theme.SoftPalette
import com.ikyvortex.vortexmusic.ui.theme.StaggeredAnimatedVisibility
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.theme.softNeo
import com.ikyvortex.vortexmusic.ui.theme.tabularNumbers
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation

import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ikyvortex.innertube.models.AlbumItem
import com.ikyvortex.innertube.models.ArtistItem
import com.ikyvortex.innertube.models.EpisodeItem
import com.ikyvortex.innertube.models.PlaylistItem
import com.ikyvortex.innertube.models.PodcastItem
import com.ikyvortex.innertube.models.SongItem
import com.ikyvortex.innertube.models.YTItem
import com.ikyvortex.innertube.utils.parseCookieString
import com.ikyvortex.vortexmusic.LocalDatabase
import com.ikyvortex.vortexmusic.LocalListenTogetherManager
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.GridItemSize
import com.ikyvortex.vortexmusic.constants.GridItemsSizeKey
import com.ikyvortex.vortexmusic.constants.GridThumbnailHeight
import com.ikyvortex.vortexmusic.constants.HomeLayoutMode
import com.ikyvortex.vortexmusic.constants.HomeLayoutModeKey
import com.ikyvortex.vortexmusic.constants.InnerTubeCookieKey
import com.ikyvortex.vortexmusic.constants.ListItemHeight
import com.ikyvortex.vortexmusic.constants.ListThumbnailSize
import com.ikyvortex.vortexmusic.constants.SmallGridThumbnailHeight
import com.ikyvortex.vortexmusic.constants.ThumbnailCornerRadius
import com.ikyvortex.vortexmusic.ui.component.PlayingIndicatorBox
import com.ikyvortex.vortexmusic.db.entities.Album
import com.ikyvortex.vortexmusic.db.entities.Artist
import com.ikyvortex.vortexmusic.db.entities.LocalItem
import com.ikyvortex.vortexmusic.db.entities.Playlist
import com.ikyvortex.vortexmusic.db.entities.Song
import com.ikyvortex.vortexmusic.extensions.toMediaItem
import com.ikyvortex.vortexmusic.models.toMediaMetadata
import com.ikyvortex.vortexmusic.playback.queues.LocalAlbumRadio
import com.ikyvortex.vortexmusic.playback.queues.YouTubeAlbumRadio
import com.ikyvortex.vortexmusic.playback.queues.YouTubeQueue
import com.ikyvortex.vortexmusic.playback.queues.ListQueue
import com.ikyvortex.vortexmusic.ui.component.YouTubeListItem
import com.ikyvortex.vortexmusic.ui.component.AlbumGridItem
import com.ikyvortex.vortexmusic.ui.component.ArtistGridItem
import com.ikyvortex.vortexmusic.ui.component.ChipsRow
import com.ikyvortex.vortexmusic.ui.component.HeroCarousel
import com.ikyvortex.vortexmusic.ui.component.HideOnScrollFAB
import com.ikyvortex.vortexmusic.ui.component.HomeStreakCard
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import com.ikyvortex.vortexmusic.streak.StreakManager
import com.ikyvortex.vortexmusic.streak.StreakTier
import com.ikyvortex.vortexmusic.ui.component.LevelEmblemIcon
import com.ikyvortex.vortexmusic.ui.component.StreakFlameIcon
import com.ikyvortex.vortexmusic.ui.component.StreakDetailModalDialog
import com.ikyvortex.vortexmusic.ui.component.LocalBottomSheetPageState
import com.ikyvortex.vortexmusic.ui.component.LocalMenuState
import com.ikyvortex.vortexmusic.ui.component.NavigationTitle
import com.ikyvortex.vortexmusic.ui.component.PlaylistGridItem
import com.ikyvortex.vortexmusic.ui.component.PlaylistThumbnail
import com.ikyvortex.vortexmusic.ui.component.SongGridItem
import com.ikyvortex.vortexmusic.ui.component.SongListItem
import com.ikyvortex.vortexmusic.ui.component.SpeedDialGridItem
import com.ikyvortex.vortexmusic.ui.component.YouTubeGridItem
import com.ikyvortex.vortexmusic.ui.component.shimmer.GridItemPlaceHolder
import com.ikyvortex.vortexmusic.ui.component.shimmer.ShimmerHost
import com.ikyvortex.vortexmusic.ui.component.shimmer.TextPlaceholder
import com.ikyvortex.vortexmusic.ui.menu.AlbumMenu
import com.ikyvortex.vortexmusic.ui.menu.ArtistMenu
import com.ikyvortex.vortexmusic.ui.menu.PlaylistMenu
import com.ikyvortex.vortexmusic.ui.menu.SongMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubeAlbumMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubeArtistMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubePlaylistMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubeSongMenu
import com.ikyvortex.vortexmusic.ui.utils.SnapLayoutInfoProvider
import com.ikyvortex.vortexmusic.ui.utils.liquidGlassFromPrefs
import com.ikyvortex.vortexmusic.ui.utils.obsidianGlassSurface
import com.ikyvortex.vortexmusic.constants.LiquidGlassApplyHomeCardsKey
import com.ikyvortex.vortexmusic.utils.makeTimeString
import com.ikyvortex.vortexmusic.utils.rememberEnumPreference
import com.ikyvortex.vortexmusic.utils.rememberPreference
import com.ikyvortex.vortexmusic.viewmodels.HomeViewModel
import com.ikyvortex.vortexmusic.viewmodels.CommunityPlaylistItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.random.Random

private const val SpeedDialLoadingMinDurationMillis = 650L

private data class CompactQuickPlayCardItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val thumbnailUrl: String?,
    val isActive: Boolean,
    val onClick: () -> Unit,
    val onLongClick: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    navController: NavController,
    snackbarHostState: SnackbarHostState,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val quickPicks by viewModel.quickPicks.collectAsState()
    val forgottenFavorites by viewModel.forgottenFavorites.collectAsState()
    val keepListening by viewModel.keepListening.collectAsState()
    val similarRecommendations by viewModel.similarRecommendations.collectAsState()
    val accountPlaylists by viewModel.accountPlaylists.collectAsState()
    val homePage by viewModel.homePage.collectAsState()
    val explorePage by viewModel.explorePage.collectAsState()
    val speedDialItems by viewModel.speedDialItems.collectAsState()
    val pinnedSpeedDialItems by viewModel.pinnedSpeedDialItems.collectAsState()
    val communityPlaylists by viewModel.communityPlaylists.collectAsState()
    val resumeAudiobook by viewModel.resumeAudiobook.collectAsState()

    val allLocalItems by viewModel.allLocalItems.collectAsState()
    val allYtItems by viewModel.allYtItems.collectAsState()
    val selectedChip by viewModel.selectedChip.collectAsState()

    val isLoading: Boolean by viewModel.isLoading.collectAsState()
    val isMoodAndGenresLoading by remember(isLoading, explorePage) {
        derivedStateOf { isLoading && explorePage?.moodAndGenres == null }
    }
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()

    val quickPicksLazyGridState = rememberLazyGridState()
    val forgottenFavoritesLazyGridState = rememberLazyGridState()

    val accountName by viewModel.accountName.collectAsState()
    val accountImageUrl by viewModel.accountImageUrl.collectAsState()
    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")

    val glassApplyHomeCards by rememberPreference(LiquidGlassApplyHomeCardsKey, defaultValue = true)

    val shouldShowWrappedCard by viewModel.showWrappedCard.collectAsState()
    val wrappedState by viewModel.wrappedManager.state.collectAsState()
    val isWrappedDataReady = wrappedState.isDataReady

    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }
    val url = if (isLoggedIn) accountImageUrl else null

    val scope = rememberCoroutineScope()
    val lazylistState = rememberLazyListState()
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
    val homeLayoutMode by rememberEnumPreference(HomeLayoutModeKey, defaultValue = HomeLayoutMode.GRID)
    val currentGridHeight = if (gridItemSize == GridItemSize.BIG) GridThumbnailHeight else SmallGridThumbnailHeight
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    val wrappedDismissed by backStackEntry?.savedStateHandle?.getStateFlow("wrapped_seen", false)
        ?.collectAsState() ?: remember { mutableStateOf(false) }

    val wrappedFoundMsg = stringResource(R.string.wrapped_found_in_settings)
    LaunchedEffect(wrappedDismissed) {
        if (wrappedDismissed) {
            viewModel.markWrappedAsSeen()
            scope.launch {
                snackbarHostState.showSnackbar(wrappedFoundMsg)
            }
            backStackEntry?.savedStateHandle?.set("wrapped_seen", false) // Reset the value
        }
    }

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazylistState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { lazylistState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastVisibleIndex ->
                val len = lazylistState.layoutInfo.totalItemsCount
                if (lastVisibleIndex != null && lastVisibleIndex >= len - 3) {
                    viewModel.loadMoreYouTubeItems(homePage?.continuation)
                }
            }
    }

    if (selectedChip != null) {
        BackHandler {
            // if a chip is selected, go back to the normal homepage first
            viewModel.toggleChip(selectedChip)
        }
    }

    val localGridItem: @Composable (LocalItem) -> Unit = {
        when (it) {
            is Song -> SongGridItem(
                song = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (it.id == mediaMetadata?.id) {
                                playerConnection.togglePlayPause()
                            } else {
                                playerConnection.playQueue(
                                    YouTubeQueue.radio(it.toMediaMetadata()),
                                )
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(
                                HapticFeedbackType.LongPress,
                            )
                            menuState.show {
                                SongMenu(
                                    originalSong = it,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ),
                isActive = it.id == mediaMetadata?.id,
                isPlaying = isPlaying,
            )

            is Album -> AlbumGridItem(
                album = it,
                isActive = it.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                coroutineScope = scope,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            navController.navigate("album/${it.id}")
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                AlbumMenu(
                                    originalAlbum = it,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    )
            )

            is Artist -> ArtistGridItem(
                artist = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            navController.navigate("artist/${it.id}")
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(
                                HapticFeedbackType.LongPress,
                            )
                            menuState.show {
                                ArtistMenu(
                                    originalArtist = it,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ),
            )

            is Playlist -> PlaylistGridItem(
                playlist = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            val browseId = it.playlist.browseId
                            if (it.songCount == 0 && !browseId.isNullOrBlank()) {
                                navController.navigate("online_playlist/${browseId.removePrefix("VL")}")
                            } else {
                                navController.navigate("local_playlist/${it.id}")
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                PlaylistMenu(
                                    playlist = it,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ),
            )
        }
    }

    val localListItem: @Composable (LocalItem) -> Unit = {
        when (it) {
            is Song -> SongListItem(
                song = it,
                isActive = it.id == mediaMetadata?.id,
                isPlaying = isPlaying,
                isSwipeable = false,
                trailingContent = {
                    IconButton(
                        onClick = {
                            menuState.show {
                                SongMenu(
                                    originalSong = it,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (it.id == mediaMetadata?.id) {
                                playerConnection.togglePlayPause()
                            } else {
                                playerConnection.playQueue(
                                    YouTubeQueue.radio(it.toMediaMetadata()),
                                )
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                SongMenu(
                                    originalSong = it,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        }
                    )
            )
            is Album -> AlbumGridItem(
                album = it,
                isActive = it.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                coroutineScope = scope,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { navController.navigate("album/${it.id}") },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                AlbumMenu(
                                    originalAlbum = it,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    )
            )
            is Artist -> ArtistGridItem(
                artist = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { navController.navigate("artist/${it.id}") },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                ArtistMenu(
                                    originalArtist = it,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    )
            )
            is Playlist -> PlaylistGridItem(
                playlist = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            val browseId = it.playlist.browseId
                            if (it.songCount == 0 && !browseId.isNullOrBlank()) {
                                navController.navigate("online_playlist/${browseId.removePrefix("VL")}")
                            } else {
                                navController.navigate("local_playlist/${it.id}")
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                PlaylistMenu(
                                    playlist = it,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    )
            )
        }
    }

    val ytGridItem: @Composable (YTItem) -> Unit = { item ->
        YouTubeGridItem(
            item = item,
            isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
            isPlaying = isPlaying,
            coroutineScope = scope,
            thumbnailRatio = 1f,
            modifier = Modifier
                .combinedClickable(
                    onClick = {
                        when (item) {
                            is SongItem -> playerConnection.playQueue(
                                YouTubeQueue.radio(item.toMediaMetadata())
                            )

                            is AlbumItem -> navController.navigate("album/${item.id}")
                            is ArtistItem -> navController.navigate("artist/${item.id}")
                            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                            is PodcastItem -> navController.navigate("online_podcast/${item.id}")
                            is EpisodeItem -> playerConnection.playQueue(
                                YouTubeQueue.radio(item.toMediaMetadata())
                            )
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                            when (item) {
                                is SongItem -> YouTubeSongMenu(
                                    song = item,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )

                                is AlbumItem -> YouTubeAlbumMenu(
                                    albumItem = item,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )

                                is ArtistItem -> YouTubeArtistMenu(
                                    artist = item,
                                    onDismiss = menuState::dismiss
                                )

                                is PlaylistItem -> YouTubePlaylistMenu(
                                    playlist = item,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss
                                )

                                is PodcastItem -> YouTubePlaylistMenu(
                                    playlist = item.asPlaylistItem(),
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss
                                )

                                is EpisodeItem -> YouTubeSongMenu(
                                    song = item.asSongItem(),
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    }
                )
        )
    }

    LaunchedEffect(quickPicks) {
        quickPicksLazyGridState.scrollToItem(0)
    }

    LaunchedEffect(forgottenFavorites) {
        forgottenFavoritesLazyGridState.scrollToItem(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                onRefresh = viewModel::refresh
            ),
        contentAlignment = Alignment.TopStart
    ) {
        val horizontalLazyGridItemWidthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
        val horizontalLazyGridItemWidth = maxWidth * horizontalLazyGridItemWidthFactor
        val quickPicksSnapLayoutInfoProvider = remember(quickPicksLazyGridState) {
            SnapLayoutInfoProvider(
                lazyGridState = quickPicksLazyGridState,
                positionInLayout = { layoutSize, itemSize ->
                    (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
                }
            )
        }
        val forgottenFavoritesSnapLayoutInfoProvider = remember(forgottenFavoritesLazyGridState) {
            SnapLayoutInfoProvider(
                lazyGridState = forgottenFavoritesLazyGridState,
                positionInLayout = { layoutSize, itemSize ->
                    (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
                }
            )
        }

        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val isEditorial = com.ikyvortex.vortexmusic.ui.theme.LocalAppVisualStyle.current == "EDITORIAL"
        val greetingResId = remember {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            when (hour) {
                in 4..10 -> R.string.greeting_morning
                in 11..14 -> R.string.greeting_afternoon
                in 15..17 -> R.string.greeting_evening
                else -> R.string.greeting_night
            }
        }
        val greetingText = stringResource(greetingResId)
        var fallbackMoodChip by remember { mutableStateOf<String?>(null) }

        val compactGridItems = remember(
            keepListening,
            quickPicks,
            speedDialItems,
            homePage,
            mediaMetadata?.id,
            mediaMetadata?.album?.id
        ) {
            val result = mutableListOf<CompactQuickPlayCardItem>()
            val seenIds = mutableSetOf<String>()

            fun addLocalItem(localItem: LocalItem) {
                if (result.size >= 6 || !seenIds.add(localItem.id)) return
                when (localItem) {
                    is Song -> result.add(
                        CompactQuickPlayCardItem(
                            id = localItem.id,
                            title = localItem.title,
                            subtitle = localItem.artists.joinToString { it.name }.ifBlank { null },
                            thumbnailUrl = localItem.thumbnailUrl,
                            isActive = localItem.id == mediaMetadata?.id,
                            onClick = {
                                if (localItem.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(YouTubeQueue.radio(localItem.toMediaMetadata()))
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    SongMenu(
                                        originalSong = localItem,
                                        navController = navController,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }
                        )
                    )
                    is Album -> result.add(
                        CompactQuickPlayCardItem(
                            id = localItem.id,
                            title = localItem.title,
                            subtitle = localItem.artists.joinToString { it.name }.ifBlank { null },
                            thumbnailUrl = localItem.thumbnailUrl,
                            isActive = localItem.id == mediaMetadata?.album?.id,
                            onClick = { navController.navigate("album/${localItem.id}") },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    AlbumMenu(
                                        originalAlbum = localItem,
                                        navController = navController,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }
                        )
                    )
                    is Artist -> result.add(
                        CompactQuickPlayCardItem(
                            id = localItem.id,
                            title = localItem.title,
                            thumbnailUrl = localItem.thumbnailUrl,
                            isActive = false,
                            onClick = { navController.navigate("artist/${localItem.id}") },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    ArtistMenu(
                                        originalArtist = localItem,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }
                        )
                    )
                    is Playlist -> result.add(
                        CompactQuickPlayCardItem(
                            id = localItem.id,
                            title = localItem.title,
                            thumbnailUrl = localItem.thumbnailUrl,
                            isActive = false,
                            onClick = {
                                val browseId = localItem.playlist.browseId
                                if (localItem.songCount == 0 && !browseId.isNullOrBlank()) {
                                    navController.navigate("online_playlist/${browseId.removePrefix("VL")}")
                                } else {
                                    navController.navigate("local_playlist/${localItem.id}")
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    PlaylistMenu(
                                        playlist = localItem,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }
                        )
                    )
                }
            }

            fun addYtItem(ytItem: YTItem) {
                if (result.size >= 6 || !seenIds.add(ytItem.id)) return
                result.add(
                    CompactQuickPlayCardItem(
                        id = ytItem.id,
                        title = ytItem.title,
                        subtitle = when (ytItem) {
                            is SongItem -> ytItem.artists.joinToString { it.name }.ifBlank { null }
                            is AlbumItem -> ytItem.artists?.joinToString { it.name }?.ifBlank { null }
                            is PlaylistItem -> ytItem.author?.name
                            is PodcastItem -> ytItem.author?.name
                            is EpisodeItem -> ytItem.author?.name
                            else -> null
                        },
                        thumbnailUrl = ytItem.thumbnail,
                        isActive = ytItem.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
                        onClick = {
                            when (ytItem) {
                                is SongItem -> playerConnection.playQueue(YouTubeQueue.radio(ytItem.toMediaMetadata()))
                                is AlbumItem -> navController.navigate("album/${ytItem.id}")
                                is ArtistItem -> navController.navigate("artist/${ytItem.id}")
                                is PlaylistItem -> navController.navigate("online_playlist/${ytItem.id}")
                                is PodcastItem -> navController.navigate("online_podcast/${ytItem.id}")
                                is EpisodeItem -> playerConnection.playQueue(YouTubeQueue.radio(ytItem.toMediaMetadata()))
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                when (ytItem) {
                                    is SongItem -> YouTubeSongMenu(
                                        song = ytItem,
                                        navController = navController,
                                        onDismiss = menuState::dismiss
                                    )
                                    is AlbumItem -> YouTubeAlbumMenu(
                                        albumItem = ytItem,
                                        navController = navController,
                                        onDismiss = menuState::dismiss
                                    )
                                    is ArtistItem -> YouTubeArtistMenu(
                                        artist = ytItem,
                                        onDismiss = menuState::dismiss
                                    )
                                    is PlaylistItem -> YouTubePlaylistMenu(
                                        playlist = ytItem,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss
                                    )
                                    is PodcastItem -> YouTubePlaylistMenu(
                                        playlist = ytItem.asPlaylistItem(),
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss
                                    )
                                    is EpisodeItem -> YouTubeSongMenu(
                                        song = ytItem.asSongItem(),
                                        navController = navController,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }
                        }
                    )
                )
            }

            keepListening?.forEach { addLocalItem(it) }
            quickPicks?.forEach { addLocalItem(it) }
            speedDialItems.forEach { addYtItem(it) }
            homePage?.sections?.flatMap { it.items }?.forEach { addYtItem(it) }
            result
        }

        LazyColumn(
            state = lazylistState,
            modifier = if (isDark && !LocalSoftTheme.current) Modifier.fillMaxSize().background(Color(0xFF050507)) else Modifier,
            contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
        ) {
            // Refresh indicator at top
            item(key = "refresh_indicator") {
                AnimatedVisibility(
                    visible = isRefreshing,
                    enter = androidx.compose.animation.fadeIn(),
                    exit = androidx.compose.animation.fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ContainedLoadingIndicator()
                    }
                }
            }

            if (selectedChip != null) {
                item(key = "home_active_chip_bar") {
                    ChipsRow(
                        chips = homePage?.chips?.map { it to it.title } ?: emptyList(),
                        currentValue = selectedChip,
                        onValueUpdate = { viewModel.toggleChip(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp)
                    )
                }
            }

            if (selectedChip == null) {
                // 1. Time-based Greeting ("Selamat malam" / "Selamat pagi" / "Selamat siang" / "Selamat sore")
                // 1. Editorial borderless header: "Beranda" kiri, riwayat + avatar kanan
                item(key = "home_header_editorial") {
                    val headFg = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 6.dp, bottom = 10.dp)
                            .animateItem(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.home),
                            color = headFg,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.history),
                                contentDescription = stringResource(R.string.history),
                                tint = headFg.copy(alpha = 0.88f),
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { navController.navigate("history") }
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(headFg.copy(alpha = 0.10f), CircleShape)
                                    .clickable { navController.navigate("account") },
                                contentAlignment = Alignment.Center
                            ) {
                                if (url != null) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.person),
                                        contentDescription = null,
                                        tint = headFg.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Pilihan Cepat: grid 2 kolom compact (cover kecil kiri, judul & artis kanan)
                if (compactGridItems.isNotEmpty()) {
                    item(key = "home_quick_picks_grid") {
                        val qFg = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                        val qSub = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .animateItem(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            compactGridItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { qp ->
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .combinedClickable(
                                                    onClick = { qp.onClick() },
                                                    onLongClick = { qp.onLongClick() }
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(qFg.copy(alpha = 0.08f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!qp.thumbnailUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = qp.thumbnailUrl,
                                                        contentDescription = qp.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        painter = painterResource(R.drawable.music_note),
                                                        contentDescription = null,
                                                        tint = qSub,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = qp.title,
                                                    color = if (qp.isActive) MaterialTheme.colorScheme.primary else qFg,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!qp.subtitle.isNullOrBlank()) {
                                                    Text(
                                                        text = qp.subtitle,
                                                        color = qSub,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 3. Vortex Status Bar: 1 baris kapsul tipis (Streak | Level | Wrapped & Mix)
                item(key = "home_status_bar") {
                    var showStatusStreakModal by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        StreakManager.ensureInitialized(context)
                        MusicJourneyManager.ensureInitialized(context)
                    }
                    val sStreak by StreakManager.state.collectAsState()
                    val sJourney by MusicJourneyManager.state.collectAsState()
                    val sTier = StreakTier.fromStreak(sStreak.currentStreak)
                    val sFg = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
                    val sSub = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
                    val dividerColor = sFg.copy(alpha = 0.14f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF0E1015) else Color(0xFFF1F3F7), CircleShape)
                            .padding(horizontal = 14.dp)
                            .animateItem(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showStatusStreakModal = true },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            StreakFlameIcon(
                                flame = sTier.toVisual(),
                                size = 20.dp,
                                animated = true,
                                animationTriggerToken = sStreak.animationTriggerToken
                            )
                            Text(
                                text = stringResource(R.string.streak_days_count, sStreak.currentStreak),
                                style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                                color = sFg,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Box(Modifier.width(1.dp).height(18.dp).background(dividerColor))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    val startDestId = navController.graph.startDestinationId
                                    navController.navigate(Screens.Profile.route) {
                                        popUpTo(startDestId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            LevelEmblemIcon(
                                level = sJourney.levelSpec.level,
                                staticResId = sJourney.levelSpec.drawableResId,
                                contentDescription = "Level ${sJourney.levelSpec.level}",
                                modifier = Modifier.size(22.dp),
                                contentScale = ContentScale.Fit
                            )
                            Text(
                                text = "Lv.${sJourney.levelSpec.level} ${sJourney.levelSpec.title}",
                                color = sFg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(18.dp).background(dividerColor))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (isWrappedDataReady) navController.navigate("wrapped")
                                    else navController.navigate("mixes")
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.wrapped_and_mix),
                                color = sSub,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Icon(
                                painter = painterResource(R.drawable.navigate_next),
                                contentDescription = null,
                                tint = sSub,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (showStatusStreakModal) {
                        StreakDetailModalDialog(
                            state = sStreak,
                            onDismiss = { showStatusStreakModal = false }
                        )
                    }
                }

                // (Legacy, dinonaktifkan) header sapaan lama
                if (false) item(key = "home_greeting_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp, bottom = 12.dp)
                            .animateItem()
                    ) {
                        if (isEditorial && !com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme.current) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "EDITORIAL EDITION",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(
                                            if (isDark) Color(0xFFF5F2EB).copy(alpha = 0.22f)
                                            else Color(0xFF111111).copy(alpha = 0.20f)
                                        )
                                )
                                Text(
                                    text = "VOL. 26",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = greetingText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = if (isEditorial) 25.sp else 22.sp,
                                fontWeight = if (isEditorial) FontWeight.ExtraBold else FontWeight.Bold,
                                letterSpacing = if (isEditorial) (-0.6).sp else (-0.45).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 2. Large Full-Bleed Hero Card Pager
                if (false) item(key = "home_editorial_hero_pager") {
                    val heroItems = remember(mediaMetadata?.id, mediaMetadata?.title, mediaMetadata?.thumbnailUrl, keepListening, compactGridItems) {
                        val list = mutableListOf<CompactQuickPlayCardItem>()
                        val seen = mutableSetOf<String>()
                        mediaMetadata?.let { meta ->
                            if (seen.add(meta.id)) {
                                list.add(
                                    CompactQuickPlayCardItem(
                                        id = meta.id,
                                        title = meta.title,
                                        subtitle = meta.artists.joinToString { it.name }.ifBlank { null },
                                        thumbnailUrl = meta.thumbnailUrl,
                                        isActive = true,
                                        onClick = { playerConnection.togglePlayPause() },
                                        onLongClick = {}
                                    )
                                )
                            }
                        }
                        compactGridItems.forEach { item ->
                            if (list.size < 6 && seen.add(item.id)) list.add(item)
                        }
                        list
                    }
                    if (heroItems.isNotEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { heroItems.size })
                        LaunchedEffect(mediaMetadata?.id) {
                            if (mediaMetadata != null && pagerState.currentPage != 0) pagerState.animateScrollToPage(0)
                        }
                        val heroShape = RoundedCornerShape(24.dp)
                        val isSoft = LocalSoftTheme.current
                        val heroBorderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f)

                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 0.dp, bottom = 12.dp)
                                .animateItem()
                        ) { page ->
                            val item = heroItems[page]
                            val isItemPlaying = item.isActive && isPlaying
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(216.dp)
                                    .let { mod ->
                                        if (isSoft) {
                                            mod.softNeo(
                                                fill = if (isDark) Color(0xFF1A2242) else Color(0xFF1E293B),
                                                ink = SoftPalette.ink(isDark),
                                                corner = 24.dp,
                                                border = 2.5.dp,
                                                shadow = 4.dp
                                            )
                                        } else {
                                            mod
                                                .clip(heroShape)
                                                .background(
                                                    if (isDark) Color(0xFF15171F) else Color(0xFF1E222B),
                                                    heroShape
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = heroBorderColor,
                                                    shape = heroShape
                                                )
                                        }
                                    }
                                    .combinedClickable(
                                        onClick = { item.onClick() },
                                        onLongClick = { item.onLongClick() }
                                    )
                            ) {
                                // Full-bleed cover art
                                if (!item.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.thumbnailUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        Color(0xFF232736),
                                                        Color(0xFF11131A)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.music_note),
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                }

                                // Smooth dark readability scrim
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to Color.Black.copy(alpha = 0.24f),
                                                    0.42f to Color.Black.copy(alpha = 0.16f),
                                                    0.72f to Color.Black.copy(alpha = 0.60f),
                                                    1.00f to Color.Black.copy(alpha = 0.88f)
                                                )
                                            )
                                        )
                                )

                                // Top status badge + pager indicators
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.TopStart)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.48f), CircleShape)
                                            .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (item.isActive) MaterialTheme.colorScheme.primary
                                                    else Color.White.copy(alpha = 0.72f)
                                                )
                                        )
                                        Text(
                                            text = if (item.isActive) stringResource(R.string.now_playing) else stringResource(R.string.recently_played),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (heroItems.size > 1) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            for (idx in heroItems.indices) {
                                                val isCurrent = idx == pagerState.currentPage
                                                Box(
                                                    modifier = Modifier
                                                        .width(if (isCurrent) 14.dp else 5.dp)
                                                        .height(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isCurrent) Color.White
                                                            else Color.White.copy(alpha = 0.38f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }

                                // Bottom song title, artist & Play FAB
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            color = Color.White,
                                            fontSize = 20.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.4).sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!item.subtitle.isNullOrBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                color = Color.White.copy(alpha = 0.82f),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color.White, CircleShape)
                                            .clickable { item.onClick() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(if (isItemPlaying) R.drawable.pause else R.drawable.play),
                                            contentDescription = stringResource(if (isItemPlaying) R.string.pause else R.string.play),
                                            tint = Color(0xFF0A0C10),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Bento Home Cards:
                //    - Kiri: Kartu Wrapped & Mix besar
                //    - Kanan: Kartu Level (atas) + Kartu Streak (bawah) bertumpuk
                if (false) item(key = "home_streak_card") {
                    var showHomeStreakModal by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        StreakManager.ensureInitialized(context)
                        MusicJourneyManager.ensureInitialized(context)
                    }
                    val streakState by StreakManager.state.collectAsState()
                    val journeyState by MusicJourneyManager.state.collectAsState()
                    val activeTier = StreakTier.fromStreak(streakState.currentStreak)
                    val isSoft = LocalSoftTheme.current
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val cardBgStart = if (isDark) Color(0xFF181A22) else Color(0xFFF6F7FA)
                    val cardBgEnd = if (isDark) Color(0xFF111319) else Color(0xFFECEEF4)
                    val cardBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
                    val bentoFg = if (isSoft) SoftPalette.ink(isDark)
                    else if (isDark) Color.White else Color(0xFF0E1015)
                    val bentoSub = if (isSoft) SoftPalette.ink(isDark).copy(alpha = 0.72f)
                    else if (isDark) Color(0xFF9EA2AE) else Color(0xFF5A6070)
                    val wrappedCardShape = RoundedCornerShape(22.dp)
                    val rightCardShape = RoundedCornerShape(20.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .height(166.dp)
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Kiri: Kartu Wrapped & Mix
                        Box(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                                .let { mod ->
                                    if (isSoft) {
                                        mod.softNeo(
                                            fill = if (isDark) SoftPalette.PastelsDark[0] else SoftPalette.Yellow,
                                            ink = SoftPalette.ink(isDark),
                                            corner = 22.dp,
                                            border = 2.5.dp,
                                            shadow = 4.dp
                                        )
                                    } else {
                                        mod
                                            .clip(wrappedCardShape)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = if (isDark) listOf(Color(0xFF1E2130), Color(0xFF12141C))
                                                    else listOf(Color(0xFFF5F6FB), Color(0xFFE9ECF5))
                                                ),
                                                wrappedCardShape
                                            )
                                            .drawBehind {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            primaryColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                                                            Color.Transparent
                                                        ),
                                                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                                                        radius = size.width * 0.85f
                                                    ),
                                                    radius = size.width * 0.85f,
                                                    center = Offset(size.width * 0.85f, size.height * 0.18f)
                                                )
                                            }
                                            .border(1.dp, cardBorder, wrappedCardShape)
                                    }
                                }
                                .clickable {
                                    if (isWrappedDataReady) navController.navigate("wrapped")
                                    else navController.navigate("mixes")
                                }
                                .padding(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.wrapped_and_mix),
                                    color = bentoSub,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = stringResource(R.string.listen_your_recap),
                                    color = bentoFg,
                                    fontSize = 19.sp,
                                    lineHeight = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.open_wrapped),
                                        color = bentoSub,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSoft) SoftPalette.ink(isDark)
                                                else if (isDark) Color.White else Color(0xFF111318),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.play),
                                            contentDescription = stringResource(R.string.open_wrapped),
                                            tint = if (isSoft) {
                                                if (isDark) Color(0xFF131A33) else Color.White
                                            } else {
                                                if (isDark) Color(0xFF0A0C10) else Color.White
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Kanan: Level (Atas) + Streak (Bawah) bertumpuk
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Atas Kanan: Kartu Level (ketuk ke Profil)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .let { mod ->
                                        if (isSoft) {
                                            mod.softNeo(
                                                fill = if (isDark) SoftPalette.PastelsDark[2] else SoftPalette.SkyBlue,
                                                ink = SoftPalette.ink(isDark),
                                                corner = 20.dp,
                                                border = 2.5.dp,
                                                shadow = 4.dp
                                            )
                                        } else {
                                            mod
                                                .clip(rightCardShape)
                                                .background(
                                                    Brush.verticalGradient(listOf(cardBgStart, cardBgEnd)),
                                                    rightCardShape
                                                )
                                                .border(1.dp, cardBorder, rightCardShape)
                                        }
                                    }
                                    .clickable {
                                        val startDestId = navController.graph.startDestinationId
                                        navController.navigate(Screens.Profile.route) {
                                            popUpTo(startDestId) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LevelEmblemIcon(
                                        level = journeyState.levelSpec.level,
                                        staticResId = journeyState.levelSpec.drawableResId,
                                        contentDescription = "Level ${journeyState.levelSpec.level}",
                                        modifier = Modifier.size(36.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Lv.${journeyState.levelSpec.level}",
                                            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                            color = bentoSub,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = journeyState.levelSpec.title,
                                            color = bentoFg,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isDark) Color.White.copy(alpha = 0.12f)
                                                    else Color.Black.copy(alpha = 0.10f)
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(journeyState.xpProgressFraction.coerceIn(0.06f, 1f))
                                                    .height(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSoft) SoftPalette.ink(isDark)
                                                        else if (isDark) Color.White else Color(0xFF14161C)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            // Bawah Kanan: Kartu Streak (ketuk buka detail Streak)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .let { mod ->
                                        if (isSoft) {
                                            mod.softNeo(
                                                fill = if (isDark) SoftPalette.PastelsDark[5] else SoftPalette.Peach,
                                                ink = SoftPalette.ink(isDark),
                                                corner = 20.dp,
                                                border = 2.5.dp,
                                                shadow = 4.dp
                                            )
                                        } else {
                                            mod
                                                .clip(rightCardShape)
                                                .background(
                                                    Brush.verticalGradient(listOf(cardBgStart, cardBgEnd)),
                                                    rightCardShape
                                                )
                                                .drawBehind {
                                                    drawCircle(
                                                        brush = Brush.radialGradient(
                                                            colors = listOf(
                                                                activeTier.glowColor.copy(
                                                                    alpha = if (streakState.currentStreak > 0) 0.24f else 0.08f
                                                                ),
                                                                Color.Transparent
                                                            ),
                                                            center = Offset(size.height * 0.45f, size.height * 0.5f),
                                                            radius = size.height * 0.95f
                                                        ),
                                                        radius = size.height * 0.95f,
                                                        center = Offset(size.height * 0.45f, size.height * 0.5f)
                                                    )
                                                }
                                                .border(1.dp, cardBorder, rightCardShape)
                                        }
                                    }
                                    .clickable { showHomeStreakModal = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StreakFlameIcon(
                                        flame = activeTier.toVisual(),
                                        size = 34.dp,
                                        animated = true,
                                        animationTriggerToken = streakState.animationTriggerToken
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.streak_label),
                                            color = bentoSub,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = stringResource(R.string.streak_days_count, streakState.currentStreak),
                                            style = MaterialTheme.typography.titleSmall.tabularNumbers(),
                                            color = bentoFg,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showHomeStreakModal) {
                        StreakDetailModalDialog(
                            state = streakState,
                            onDismiss = { showHomeStreakModal = false }
                        )
                    }
                }

                // 4. Filter Chips Row ("Bersantai", "Senang", "Mengisi energi", "Perjalanan") below Streak Card
                item(key = "home_chips_row") {
                    val ytChips = homePage?.chips?.map { it to it.title }.orEmpty()
                    if (ytChips.isNotEmpty()) {
                        ChipsRow(
                            chips = ytChips,
                            currentValue = selectedChip,
                            onValueUpdate = { viewModel.toggleChip(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp)
                                .animateItem()
                        )
                    } else {
                        val moodRelax = stringResource(R.string.mood_relax)
                        val moodHappy = stringResource(R.string.mood_happy)
                        val moodEnergize = stringResource(R.string.mood_energize)
                        val moodCommute = stringResource(R.string.mood_commute)
                        val moodFocus = stringResource(R.string.mood_focus)
                        val defaultMoodChips = remember(moodRelax, moodHappy, moodEnergize, moodCommute, moodFocus) {
                            listOf(
                                "relax" to moodRelax,
                                "happy" to moodHappy,
                                "energize" to moodEnergize,
                                "commute" to moodCommute,
                                "focus" to moodFocus
                            )
                        }
                        ChipsRow(
                            chips = defaultMoodChips,
                            currentValue = fallbackMoodChip,
                            onValueUpdate = { clicked ->
                                fallbackMoodChip = if (fallbackMoodChip == clicked) null else clicked
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp)
                                .animateItem()
                        )
                    }
                }

                // 5. "Lanjutkan mendengarkan" (Keep Listening)
                keepListening?.takeIf { it.isNotEmpty() }?.let { keepListeningList ->
                    item(key = "keep_listening_top_title") {
                        NavigationTitle(
                            title = stringResource(R.string.keep_listening),
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "keep_listening_top_list") {
                        if (homeLayoutMode == HomeLayoutMode.LIST) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            ) {
                                keepListeningList.take(8).forEach { item ->
                                    localListItem(item)
                                }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.animateItem()
                            ) {
                                items(keepListeningList, key = { "top_keep_${it.id}" }) { item ->
                                    FloatingCoverItem(
                                        item = item,
                                        isDark = isDark,
                                        isActive = when (item) {
                                            is Song -> item.id == mediaMetadata?.id
                                            is Album -> item.id == mediaMetadata?.album?.id
                                            else -> false
                                        },
                                        onClick = {
                                            when (item) {
                                                is Song -> if (item.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(YouTubeQueue.radio(item.toMediaMetadata()))
                                                }
                                                is Album -> navController.navigate("album/${item.id}")
                                                is Artist -> navController.navigate("artist/${item.id}")
                                                is Playlist -> {
                                                    val browseId = item.playlist.browseId
                                                    if (item.songCount == 0 && !browseId.isNullOrBlank()) {
                                                        navController.navigate("online_playlist/${browseId.removePrefix("VL")}")
                                                    } else {
                                                        navController.navigate("local_playlist/${item.id}")
                                                    }
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                when (item) {
                                                    is Song -> SongMenu(originalSong = item, navController = navController, onDismiss = menuState::dismiss)
                                                    is Album -> AlbumMenu(originalAlbum = item, navController = navController, onDismiss = menuState::dismiss)
                                                    is Artist -> ArtistMenu(originalArtist = item, coroutineScope = scope, onDismiss = menuState::dismiss)
                                                    is Playlist -> PlaylistMenu(playlist = item, coroutineScope = scope, onDismiss = menuState::dismiss)
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                resumeAudiobook?.let { audiobook ->
                    item(key = "resume_audiobook") {
                        val song = audiobook.song
                        val durationMs = (song.song.duration * 1000L).coerceAtLeast(0L)
                        val resumePositionMs = audiobook.resumePositionMs.coerceIn(0L, durationMs)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .let { mod ->
                                    if (glassApplyHomeCards) mod.liquidGlassFromPrefs() else mod
                                }
                                .combinedClickable(
                                    onClick = {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = context.getString(R.string.audiobooks),
                                                items = listOf(song.toMediaItem()),
                                                startIndex = 0,
                                                position = resumePositionMs,
                                            )
                                        )
                                    }
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (glassApplyHomeCards) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        ) {
                            val contentColor = if (glassApplyHomeCards) {
                                if (isDark) Color.White else Color.Black
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }

                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.library_music),
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.resume_playback),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = contentColor.copy(alpha = 0.8f),
                                        )
                                        Text(
                                            text = song.song.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = contentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.resume_at,
                                                makeTimeString(resumePositionMs),
                                                makeTimeString(durationMs),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = contentColor.copy(alpha = 0.7f),
                                        )
                                    }
                                    Icon(
                                        painter = painterResource(R.drawable.play),
                                        contentDescription = null,
                                        tint = contentColor,
                                    )
                                }
                                if (durationMs > 0L) {
                                    LinearProgressIndicator(
                                        progress = { (resumePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Speed Dial Section
                speedDialItems.takeIf { it.isNotEmpty() }?.let { speedDialItemsList ->
                    item(key = "speed_dial_title") {
                        NavigationTitle(
                            title = stringResource(R.string.speed_dial),
                            modifier = Modifier.animateItem(),
                        )
                    }

                    item(key = "speed_dial_grid") {
                        val itemSize = 160.dp
                        val pinnedSpeedDialIds = remember(pinnedSpeedDialItems) {
                            pinnedSpeedDialItems.map { it.id }.toSet()
                        }
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(2),
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemSize * 2 + 16.dp)
                                .animateItem()
                        ) {
item(key = "speed_dial_shuffle") {
                                  var isLoading by remember { mutableStateOf(false) }
                                  var shuffledPositions by remember { mutableStateOf(listOf(0, 1, 2, 3)) }
                                  var lastLoadedSongId by remember { mutableStateOf<String?>(null) }
                                  var loadingStartedAt by remember { mutableStateOf<Long?>(null) }

                                  val animatedPos0 by animateFloatAsState(
                                      targetValue = shuffledPositions.indexOf(0).toFloat(),
                                      animationSpec = tween(300),
                                      label = "pos0"
                                  )
                                  val animatedPos1 by animateFloatAsState(
                                      targetValue = shuffledPositions.indexOf(1).toFloat(),
                                      animationSpec = tween(300),
                                      label = "pos1"
                                  )
                                  val animatedPos2 by animateFloatAsState(
                                      targetValue = shuffledPositions.indexOf(2).toFloat(),
                                      animationSpec = tween(300),
                                      label = "pos2"
                                  )
                                  val animatedPos3 by animateFloatAsState(
                                      targetValue = shuffledPositions.indexOf(3).toFloat(),
                                      animationSpec = tween(300),
                                      label = "pos3"
                                  )

                                  Box(
                                      modifier = Modifier
                                          .size(itemSize)
                                          .padding(4.dp),
                                  ) {
                                      Card(
                                          modifier = Modifier
                                              .fillMaxSize()
                                              .combinedClickable(
                                                  onClick = {
                                                      val playableItems = speedDialItemsList.filterIsInstance<SongItem>()
                                                      if (playableItems.isNotEmpty()) {
                                                          isLoading = true
                                                          val randomItem = playableItems.random()
                                                          lastLoadedSongId = randomItem.id
                                                          loadingStartedAt = System.currentTimeMillis()
                                                          playerConnection.playQueue(
                                                              YouTubeQueue.radio(randomItem.toMediaMetadata())
                                                          )
                                                      }
                                                  },
                                                  onLongClick = {
                                                      shuffledPositions = shuffledPositions.shuffled()
                                                  }
                                              ),
                                          shape = RoundedCornerShape(16.dp),
                                          colors = CardDefaults.cardColors(
                                              containerColor = MaterialTheme.colorScheme.primaryContainer
                                          ),
                                      ) {
                                          Box(
                                              modifier = Modifier.fillMaxSize(),
                                              contentAlignment = Alignment.Center
                                          ) {
                                               if (isLoading) {
                                                   ContainedLoadingIndicator(
                                                       modifier = Modifier.size(48.dp)
                                                   )
                                               } else {
                                                   Column(
                                                       horizontalAlignment = Alignment.CenterHorizontally,
                                                       verticalArrangement = Arrangement.spacedBy(16.dp)
                                                   ) {
                                                       Row(
                                                           horizontalArrangement = Arrangement.spacedBy(24.dp)
                                                       ) {
                                                           listOf(0, 1).forEach { dot ->
                                                               val animatedPos = when (dot) {
                                                                   0 -> animatedPos0
                                                                   1 -> animatedPos1
                                                                   else -> 0f
                                                               }
                                                               val targetCol = (animatedPos % 2).toInt()
                                                               val xOffset = (targetCol - dot) * 24
                                                               Box(
                                                                   modifier = Modifier
                                                                       .graphicsLayer { translationX = xOffset.toDp().toPx() }
                                                                       .size(14.dp)
                                                                       .background(
                                                                           color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                           shape = CircleShape
                                                                       )
                                                               )
                                                           }
                                                       }
                                                       Row(
                                                           horizontalArrangement = Arrangement.spacedBy(24.dp)
                                                       ) {
                                                           listOf(2, 3).forEach { dot ->
                                                               val animatedPos = when (dot) {
                                                                   2 -> animatedPos2
                                                                   3 -> animatedPos3
                                                                   else -> 0f
                                                               }
                                                               val targetCol = (animatedPos % 2).toInt()
                                                               val xOffset = (targetCol - (dot - 2)) * 24
                                                               Box(
                                                                   modifier = Modifier
                                                                       .graphicsLayer { translationX = xOffset.toDp().toPx() }
                                                                       .size(14.dp)
                                                                       .background(
                                                                           color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                           shape = CircleShape
                                                                       )
                                                               )
                                                           }
                                                       }
                                                   }
                                               }
                                          }
                                      }
                                  }
                                  LaunchedEffect(isLoading, lastLoadedSongId, mediaMetadata?.id) {
                                      if (isLoading && lastLoadedSongId != null && mediaMetadata?.id != null) {
                                          val elapsed = System.currentTimeMillis() - (loadingStartedAt ?: 0L)
                                          if (elapsed < SpeedDialLoadingMinDurationMillis) {
                                              delay(SpeedDialLoadingMinDurationMillis - elapsed)
                                          }
                                          isLoading = false
                                          lastLoadedSongId = null
                                          loadingStartedAt = null
                                      }
                                  }
                              }
                            items(
                                items = speedDialItemsList,
                                key = { it.id }
                            ) { item ->
                                val isPinned = item.id in pinnedSpeedDialIds

                                Box(
                                    modifier = Modifier
                                        .size(itemSize)
                                        .padding(4.dp),
                                ) {
                                    SpeedDialGridItem(
                                        item = item,
                                        isPinned = isPinned,
                                        isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
                                        isPlaying = isPlaying,
                                        modifier = Modifier.fillMaxSize(),
                                        onClick = {
                                            when (item) {
                                                is SongItem -> playerConnection.playQueue(
                                                    YouTubeQueue.radio(item.toMediaMetadata())
                                                )
                                                is AlbumItem -> navController.navigate("album/${item.id}")
                                                is ArtistItem -> navController.navigate("artist/${item.id}")
                                                is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                is PodcastItem -> navController.navigate("online_podcast/${item.id}")
                                                is EpisodeItem -> playerConnection.playQueue(ListQueue(title = item.title, items = listOf(item.toMediaMetadata().toMediaItem())))
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.togglePin(item)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                quickPicks?.takeIf { it.isNotEmpty() }?.let { quickPicks ->
                    item(key = "quick_picks_title") {
                        val quickPicksTitle = stringResource(R.string.quick_picks)
                        NavigationTitle(
                            title = quickPicksTitle,
                            modifier = Modifier.animateItem(),
                            onPlayAllClick = {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = quickPicksTitle,
                                        items = quickPicks.distinctBy { it.id }.map { it.toMediaItem() }
                                    )
                                )
                            }
                        )
                    }

                    if (homeLayoutMode == HomeLayoutMode.LIST) {
                        item(key = "quick_picks_list") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                            ) {
                                quickPicks.distinctBy { it.id }.take(10).forEach { song ->
                                    SongListItem(
                                        song = song,
                                        showInLibraryIcon = true,
                                        isActive = song.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        isSwipeable = false,
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_vert),
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = {
                                                    if (song.id == mediaMetadata?.id) {
                                                        playerConnection.togglePlayPause()
                                                    } else {
                                                        playerConnection.playQueue(
                                                            YouTubeQueue.radio(song.toMediaMetadata())
                                                        )
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "quick_picks_list") {
                            val distinctQuickPicks = remember(quickPicks) { quickPicks.distinctBy { it.id } }
                            LazyHorizontalGrid(
                                state = quickPicksLazyGridState,
                                rows = GridCells.Fixed(4),
                                flingBehavior = rememberSnapFlingBehavior(quickPicksSnapLayoutInfoProvider),
                                contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ListItemHeight * 4)
                            ) {
                                items(
                                    items = distinctQuickPicks,
                                    key = { it.id }
                                ) { song ->
                                    SongListItem(
                                        song = song,
                                        showInLibraryIcon = true,
                                        isActive = song.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        isSwipeable = false,
                                        trailingContent = {
                                            IconButton(
                                                onClick = {
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_vert),
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .width(horizontalLazyGridItemWidth)
                                            .combinedClickable(
                                                onClick = {
                                                    if (song.id == mediaMetadata?.id) {
                                                        playerConnection.togglePlayPause()
                                                    } else {
                                                        playerConnection.playQueue(
                                                            YouTubeQueue.radio(
                                                                song.toMediaMetadata()
                                                            )
                                                        )
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                // From the Community Section
                communityPlaylists?.takeIf { it.isNotEmpty() }?.let { playlists ->
                    item(key = "community_playlists_title") {
                        NavigationTitle(
                            title = stringResource(R.string.from_the_community),
                            modifier = Modifier.animateItem(),
                        )
                    }

                    item(key = "community_playlists_content") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.animateItem(),
                        ) {
                            items(playlists, key = { it.playlist.id }) { item ->
                                CommunityPlaylistCard(
                                    item = item,
                                    onClick = {
                                        navController.navigate("online_playlist/${item.playlist.id.removePrefix("VL")}")
                                    },
                                    onSongClick = { song ->
                                        playerConnection.playQueue(
                                            YouTubeQueue.radio(song.toMediaMetadata()),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                accountPlaylists?.takeIf { it.isNotEmpty() }?.let { accountPlaylists ->
                    item(key = "account_playlists_title") {
                        NavigationTitle(
                            label = stringResource(R.string.your_youtube_playlists),
                            title = accountName,
                            thumbnail = {
                                if (url != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(url)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .diskCacheKey(url)
                                            .crossfade(false)
                                            .build(),
                                        placeholder = painterResource(id = R.drawable.person),
                                        error = painterResource(id = R.drawable.person),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(ListThumbnailSize)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(id = R.drawable.person),
                                        contentDescription = null,
                                        modifier = Modifier.size(ListThumbnailSize)
                                    )
                                }
                            },
                            onClick = {
                                navController.navigate("account")
                            },
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "account_playlists_list") {
                        LazyRow(
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier.animateItem()
                        ) {
                            items(
                                items = accountPlaylists.distinctBy { it.id },
                                key = { it.id },
                            ) { item ->
                                ytGridItem(item)
                            }
                        }
                    }
                }

                forgottenFavorites?.takeIf { it.isNotEmpty() }?.let { forgottenFavorites ->
                    item(key = "forgotten_favorites_title") {
                        val forgottenFavoritesTitle = stringResource(R.string.forgotten_favorites)
                        NavigationTitle(
                            title = forgottenFavoritesTitle,
                            modifier = Modifier.animateItem(),
                            onPlayAllClick = {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = forgottenFavoritesTitle,
                                        items = forgottenFavorites.distinctBy { it.id }.map { it.toMediaItem() }
                                    )
                                )
                            }
                        )
                    }

                    item(key = "forgotten_favorites_list") {
                        // take min in case list size is less than 4
                        val distinctForgotten = remember(forgottenFavorites) { forgottenFavorites.distinctBy { it.id } }
                        val rows = min(4, distinctForgotten.size)
                        LazyHorizontalGrid(
                            state = forgottenFavoritesLazyGridState,
                            rows = GridCells.Fixed(rows),
                            contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            flingBehavior = rememberSnapFlingBehavior(
                                forgottenFavoritesSnapLayoutInfoProvider
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ListItemHeight * rows)
                        ) {
                            items(
                                items = distinctForgotten,
                                key = { it.id }
                            ) { song ->
                                SongListItem(
                                    song = song,
                                    showInLibraryIcon = true,
                                    isActive = song.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    isSwipeable = false,
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.more_vert),
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .width(horizontalLazyGridItemWidth)
                                        .combinedClickable(
                                            onClick = {
                                                if (song.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        YouTubeQueue.radio(
                                                            song.toMediaMetadata()
                                                        )
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                similarRecommendations?.forEachIndexed { index, recommendation ->
                    item(key = "similar_to_title_$index") {
                        NavigationTitle(
                            label = stringResource(R.string.similar_to),
                            title = recommendation.title.title,
                            thumbnail = recommendation.title.thumbnailUrl?.let { thumbnailUrl ->
                                {
                                    val shape =
                                        if (recommendation.title is Artist) CircleShape else RoundedCornerShape(
                                            ThumbnailCornerRadius
                                        )
                                    AsyncImage(
                                        model = thumbnailUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(ListThumbnailSize)
                                            .clip(shape)
                                    )
                                }
                            },
                            onClick = {
                                when (recommendation.title) {
                                    is Song -> recommendation.title.album?.id?.let { navController.navigate("album/$it") }
                                    is Album -> navController.navigate("album/${recommendation.title.id}")
                                    is Artist -> navController.navigate("artist/${recommendation.title.id}")
                                    is Playlist -> {
                                        val browseId = recommendation.title.playlist.browseId
                                        if (recommendation.title.songCount == 0 && !browseId.isNullOrBlank()) {
                                            navController.navigate("online_playlist/${browseId.removePrefix("VL")}")
                                        } else {
                                            navController.navigate("local_playlist/${recommendation.title.id}")
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "similar_to_list_$index") {
                        LazyRow(
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier.animateItem()
                        ) {
                            items(recommendation.items, key = { it.id }) { item ->
                                ytGridItem(item)
                            }
                        }
                    }
                }
            }

            homePage?.sections?.forEachIndexed { index, section ->
                // Check if section contains songs for Play All functionality
                val sectionSongs = section.items.filterIsInstance<SongItem>()
                val hasPlayableSongs = sectionSongs.isNotEmpty()
                // Check if this section contains ONLY songs (like Quick picks, Trending songs)
                val isSongsOnlySection = section.items.isNotEmpty() && 
                    section.items.all { it is SongItem }

                item(key = "home_section_title_$index") {
                    NavigationTitle(
                        title = section.title,
                        label = section.label,
                        thumbnail = section.thumbnail?.let { thumbnailUrl ->
                            {
                                val shape =
                                    if (section.endpoint?.isArtistEndpoint == true) CircleShape else RoundedCornerShape(
                                        ThumbnailCornerRadius
                                    )
                                AsyncImage(
                                    model = thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(ListThumbnailSize)
                                        .clip(shape)
                                )
                            }
                        },
                        onClick = section.endpoint?.let { endpoint ->
                            {
                                when {
                                    endpoint.browseId == "FEmusic_moods_and_genres" -> 
                                        navController.navigate("mood_and_genres")
                                    endpoint.params != null -> 
                                        navController.navigate("youtube_browse/${endpoint.browseId}?params=${endpoint.params}")
                                    else -> 
                                        navController.navigate("browse/${endpoint.browseId}")
                                }
                            }
                        },
                        onPlayAllClick = if (hasPlayableSongs) {
                            {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = section.title,
                                        items = sectionSongs.map { it.toMediaMetadata().toMediaItem() }
                                    )
                                )
                            }
                        } else null,
                        modifier = Modifier.animateItem()
                    )
                }

                if (isSongsOnlySection) {
                    // Render songs as a horizontal scrollable list (like Quick picks in YouTube Music)
                    item(key = "home_section_list_$index") {
                        LazyHorizontalGrid(
                            state = rememberLazyGridState(),
                            rows = GridCells.Fixed(4),
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ListItemHeight * 4)
                                .animateItem()
                        ) {
                            items(
                                items = sectionSongs.distinctBy { it.id },
                                key = { it.id }
                            ) { song ->
                                YouTubeListItem(
                                    item = song,
                                    isActive = song.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    isSwipeable = false,
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    YouTubeSongMenu(
                                                        song = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.more_vert),
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .width(horizontalLazyGridItemWidth)
                                        .combinedClickable(
                                            onClick = {
                                                if (song.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        YouTubeQueue.radio(song.toMediaMetadata())
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    YouTubeSongMenu(
                                                        song = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss
                                                    )
                                                }
                                            }
                                        )
                                )
                            }
                        }
                    }
                } else {
                    // Render mixed content as horizontal grid items (albums, playlists, artists, etc.)
                    item(key = "home_section_list_$index") {
                        LazyRow(
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier.animateItem()
                        ) {
                            items(section.items, key = { it.id }) { item ->
                                ytGridItem(item)
                            }
                        }
                    }
                }
            }

            if (isLoading || homePage?.continuation != null && homePage?.sections?.isNotEmpty() == true) {
                item(key = "loading_shimmer") {
                    ShimmerHost(
                        modifier = Modifier.animateItem()
                    ) {
                        TextPlaceholder(
                            height = 36.dp,
                            modifier = Modifier
                                .padding(12.dp)
                                .width(250.dp),
                        )
                        LazyRow(
                            contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).asPaddingValues(),
                        ) {
                            items(4) {
                                GridItemPlaceHolder()
                            }
                        }
                    }
                }
            }

            if (selectedChip == null) {
                explorePage?.podcasts?.takeIf { it.isNotEmpty() }?.let { podcasts ->
                    item(key = "podcasts_title") {
                        NavigationTitle(
                            title = stringResource(R.string.podcasts),
                            onClick = {
                                navController.navigate("podcasts")
                            },
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "podcasts_list") {
                        LazyRow(
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier.animateItem()
                        ) {
                            items(podcasts.flatMap { it.items }.take(10)) { item ->
                                ytGridItem(item)
                            }
                        }
                    }
                }

                explorePage?.mixes?.takeIf { it.isNotEmpty() }?.let { mixes ->
                    item(key = "mixes_title") {
                        NavigationTitle(
                            title = stringResource(R.string.mixes),
                            onClick = {
                                navController.navigate("mixes")
                            },
                            modifier = Modifier.animateItem()
                        )
                    }

                    item(key = "mixes_list") {
                        LazyRow(
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier.animateItem()
                        ) {
                            items(mixes.flatMap { it.items }.take(10)) { item ->
                                ytGridItem(item)
                            }
                        }
                    }
                }

                explorePage?.moodAndGenres?.let { moodAndGenres ->
                    item(key = "mood_and_genres_title") {
                        NavigationTitle(
                            title = stringResource(R.string.mood_and_genres),
                            onClick = {
                                navController.navigate("mood_and_genres")
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                    item(key = "mood_and_genres_list") {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(4),
                            contentPadding = PaddingValues(6.dp),
                            modifier = Modifier
                                .height((MoodAndGenresButtonHeight + 12.dp) * 4 + 12.dp)
                                .animateItem()
                        ) {
                            items(moodAndGenres, key = { "${it.endpoint.browseId}_${it.title}" }) {
                                MoodAndGenresButton(
                                    title = it.title,
                                    onClick = {
                                        navController.navigate("youtube_browse/${it.endpoint.browseId}?params=${it.endpoint.params}")
                                    },
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .width(180.dp)
                                )
                            }
                        }
                    }
                }

                if (isMoodAndGenresLoading) {
                    item(key = "mood_and_genres_shimmer") {
                        ShimmerHost(
                            modifier = Modifier.animateItem()
                        ) {
                            TextPlaceholder(
                                height = 36.dp,
                                modifier = Modifier
                                    .padding(vertical = 12.dp, horizontal = 12.dp)
                                    .width(250.dp),
                            )

                            repeat(4) {
                                Row {
                                    repeat(2) {
                                        TextPlaceholder(
                                            height = MoodAndGenresButtonHeight,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp)
                                                .width(200.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HideOnScrollFAB(
            visible = allLocalItems.isNotEmpty() || allYtItems.isNotEmpty(),
            lazyListState = lazylistState,
            icon = R.drawable.shuffle,
            onClick = {
                val local = when {
                    allLocalItems.isNotEmpty() && allYtItems.isNotEmpty() -> Random.nextFloat() < 0.5
                    allLocalItems.isNotEmpty() -> true
                    else -> false
                }
                scope.launch(Dispatchers.Main) {
                    if (local) {
                        when (val luckyItem = allLocalItems.random()) {
                            is Song -> playerConnection.playQueue(YouTubeQueue.radio(luckyItem.toMediaMetadata()))
                            is Album -> {
                                val albumWithSongs = withContext(Dispatchers.IO) {
                                    database.albumWithSongs(luckyItem.id).first()
                                }
                                albumWithSongs?.let {
                                    playerConnection.playQueue(LocalAlbumRadio(it))
                                }
                            }
                            is Artist -> {}
                            is Playlist -> {}
                        }
                    } else {
                        when (val luckyItem = allYtItems.random()) {
                            is SongItem -> playerConnection.playQueue(YouTubeQueue.radio(luckyItem.toMediaMetadata()))
                            is AlbumItem -> playerConnection.playQueue(YouTubeAlbumRadio(luckyItem.playlistId))
                            is ArtistItem -> luckyItem.radioEndpoint?.let {
                                playerConnection.playQueue(YouTubeQueue(it))
                            }
                            is PlaylistItem -> luckyItem.playEndpoint?.let {
                                playerConnection.playQueue(YouTubeQueue(it))
                            }
                            is PodcastItem -> luckyItem.playEndpoint?.let {
                                playerConnection.playQueue(YouTubeQueue(it))
                            }
                            is EpisodeItem -> playerConnection.playQueue(YouTubeQueue.radio(luckyItem.toMediaMetadata()))
                        }
                    }
                }
            },
            onRecognitionClick = {
                navController.navigate("recognition")
            }
        )


    }
}

/** Cover album murni melayang (12dp) tanpa card; judul & artis langsung di bawahnya. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingCoverItem(
    item: LocalItem,
    isDark: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val coverSize = 140.dp
    val shape = RoundedCornerShape(12.dp)
    val fg = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val sub = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val title = when (item) {
        is Song -> item.song.title
        is Album -> item.album.title
        is Artist -> item.artist.name
        is Playlist -> item.playlist.name
    }
    val subtitle = when (item) {
        is Song -> item.artists.joinToString { it.name }
        is Album -> item.artists.joinToString { it.name }
        is Artist -> stringResource(R.string.artists)
        is Playlist -> stringResource(R.string.playlists)
    }
    Column(
        modifier = Modifier
            .width(coverSize)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .size(coverSize)
                .clip(shape)
                .background(fg.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            when (item) {
                is Playlist -> PlaylistThumbnail(
                    thumbnails = item.thumbnails,
                    size = coverSize,
                    placeHolder = {
                        Icon(
                            painter = painterResource(R.drawable.queue_music),
                            contentDescription = null,
                            tint = sub,
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    shape = shape
                )
                else -> {
                    val thumbUrl = when (item) {
                        is Song -> item.song.thumbnailUrl
                        is Album -> item.album.thumbnailUrl
                        is Artist -> item.artist.thumbnailUrl
                        is Playlist -> null
                    }
                    if (!thumbUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.music_note),
                            contentDescription = null,
                            tint = sub,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = if (isActive) MaterialTheme.colorScheme.primary else fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = sub,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CommunityPlaylistCard(
    item: CommunityPlaylistItem,
    onClick: () -> Unit,
    onSongClick: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    val dbPlaylist by database.playlistByBrowseId(item.playlist.id).collectAsState(initial = null)
    val isBookmarked = dbPlaylist?.playlist?.bookmarkedAt != null

    val mediaMetadata by playerConnection?.mediaMetadata?.collectAsState(initial = null) ?: remember { mutableStateOf(null) }
    val isCurrentSongPlaying = item.songs.any { it.id == mediaMetadata?.id }
    val isPlaying by playerConnection?.isEffectivelyPlaying?.collectAsState(initial = false) ?: remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .width(320.dp)
            .height(420.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
        ),
        shape = RoundedCornerShape(28.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 2x2 Grid of thumbnails
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(12.dp)),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model = item.songs.getOrNull(0)?.thumbnail?.replace(Regex("w\\d+-h\\d+"), "w120-h120"),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                            )
                            AsyncImage(
                                model = item.songs.getOrNull(1)?.thumbnail?.replace(Regex("w\\d+-h\\d+"), "w120-h120"),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                            )
                        }
                        Row(modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model = item.songs.getOrNull(2)?.thumbnail?.replace(Regex("w\\d+-h\\d+"), "w120-h120"),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                            )
                            AsyncImage(
                                model = item.songs.getOrNull(3)?.thumbnail?.replace(Regex("w\\d+-h\\d+"), "w120-h120"),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                            )
                        }
                    }

                    if (isCurrentSongPlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            PlayingIndicatorBox(
                                isActive = true,
                                playWhenReady = isPlaying,
                                color = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = item.playlist.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.playlist.author?.name ?: "Tidak Diketahui",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.playlist.songCountText ?: "${item.songs.size} lagu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            // Song list
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
            ) {
                item.songs.take(4).forEach { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onSongClick(song) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = song.thumbnail.replace(Regex("w\\d+-h\\d+"), "w60-h60"),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artists.firstOrNull()?.name ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { onSongClick(song) }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.play),
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
        }
    }
}
