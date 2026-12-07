/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.abs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.ikyvortex.innertube.models.AlbumItem
import com.ikyvortex.innertube.models.ArtistItem
import com.ikyvortex.innertube.models.EpisodeItem
import com.ikyvortex.innertube.models.PlaylistItem
import com.ikyvortex.innertube.models.PodcastItem
import com.ikyvortex.innertube.models.SongItem
import com.ikyvortex.innertube.models.WatchEndpoint
import com.ikyvortex.innertube.models.YTItem
import com.ikyvortex.vortexmusic.models.toMediaMetadata
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.ListItemHeight
import com.ikyvortex.vortexmusic.playback.queues.YouTubeQueue
import com.ikyvortex.vortexmusic.ui.component.LocalMenuState
import com.ikyvortex.vortexmusic.ui.component.NavigationTitle
import com.ikyvortex.vortexmusic.ui.component.YouTubeGridItem
import com.ikyvortex.vortexmusic.ui.component.shimmer.ShimmerHost
import com.ikyvortex.vortexmusic.ui.component.shimmer.TextPlaceholder
import com.ikyvortex.vortexmusic.ui.menu.YouTubeAlbumMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubeArtistMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubePlaylistMenu
import com.ikyvortex.vortexmusic.ui.menu.YouTubeSongMenu
import com.ikyvortex.vortexmusic.viewmodels.ChartsViewModel
import com.ikyvortex.vortexmusic.viewmodels.ExploreViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExploreScreen(
    navController: NavController,
    exploreViewModel: ExploreViewModel = hiltViewModel(),
    chartsViewModel: ChartsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val explorePage by exploreViewModel.explorePage.collectAsState()
    val podcastsPage by exploreViewModel.podcastsPage.collectAsState()
    val mixesPage by exploreViewModel.mixesPage.collectAsState()
    val chartsPage by chartsViewModel.chartsPage.collectAsState()
    val isChartsLoading by chartsViewModel.isLoading.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val ytGridItem: @Composable (YTItem) -> Unit = { item ->
        YouTubeGridItem(
            item = item,
            isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
            isPlaying = isPlaying,
            coroutineScope = coroutineScope,
            thumbnailRatio = 1f,
            modifier = Modifier
                .combinedClickable(
                    onClick = {
                        when (item) {
                            is SongItem -> playerConnection.playQueue(
                                YouTubeQueue(
                                    item.endpoint ?: WatchEndpoint(videoId = item.id),
                                    item.toMediaMetadata()
                                )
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
                                    coroutineScope = coroutineScope,
                                    onDismiss = menuState::dismiss
                                )
                                is PodcastItem -> YouTubePlaylistMenu(
                                    playlist = item.asPlaylistItem(),
                                    coroutineScope = coroutineScope,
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .padding(paddingValues),
        ) {
            Spacer(
                Modifier.height(
                    LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding(),
                ),
            )

            if (isChartsLoading || chartsPage == null || explorePage == null) {
                ShimmerHost {
                    TextPlaceholder(
                        height = 36.dp,
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(0.5f),
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val horizontalLazyGridItemWidthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
                        val horizontalLazyGridItemWidth = maxWidth * horizontalLazyGridItemWidthFactor

                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(4),
                            contentPadding = PaddingValues(start = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ListItemHeight * 4),
                        ) {
                            items(4) {
                                Row(
                                    modifier = Modifier
                                        .width(horizontalLazyGridItemWidth)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(ListItemHeight - 16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.onSurface),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(
                                        modifier = Modifier.fillMaxHeight(),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(16.dp)
                                                .width(120.dp)
                                                .background(MaterialTheme.colorScheme.onSurface),
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .height(12.dp)
                                                .width(80.dp)
                                                .background(MaterialTheme.colorScheme.onSurface),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Podcasts section
                    NavigationTitle(
                        title = stringResource(R.string.podcasts),
                        onClick = {
                            navController.navigate("podcasts")
                        },
                    )

                    // Top 100 Charts section
                    NavigationTitle(
                        title = "Top 100 Charts",
                        onClick = {
                            navController.navigate("top_charts")
                        },
                    )
                }
            } else {
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val logoTheme = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current

                // 1. Featured Banner / Carousel Slider dengan HorizontalPager (parallax halus + scale ringan)
                val featuredItems: List<YTItem> = remember(chartsPage, explorePage, mixesPage) {
                    buildList {
                        chartsPage?.sections?.flatMap { it.items }?.take(6)?.let { addAll(it) }
                        explorePage?.newReleaseAlbums?.take(6)?.let { addAll(it) }
                        explorePage?.mixes?.flatMap { it.items }?.take(4)?.let { addAll(it) }
                    }.distinctBy { it.id }.take(8)
                }

                if (featuredItems.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { featuredItems.size })
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val item = featuredItems[page]
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                            val cardScale = 1f - absOffset * 0.055f
                            val cardShape = RoundedCornerShape(26.dp)

                            val subtitleText = when (item) {
                                is SongItem -> item.artists.joinToString { it.name }
                                is AlbumItem -> item.artists?.joinToString { it.name }.orEmpty()
                                is PlaylistItem -> item.author?.name.orEmpty()
                                else -> "Unggulan"
                            }

                            val onPlayItem: () -> Unit = {
                                when (item) {
                                    is SongItem -> playerConnection.playQueue(
                                        YouTubeQueue(
                                            item.endpoint ?: WatchEndpoint(videoId = item.id),
                                            item.toMediaMetadata()
                                        )
                                    )
                                    is AlbumItem -> navController.navigate("album/${item.id}")
                                    is ArtistItem -> navController.navigate("artist/${item.id}")
                                    is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                    is PodcastItem -> navController.navigate("online_podcast/${item.id}")
                                    is EpisodeItem -> playerConnection.playQueue(
                                        YouTubeQueue.radio(item.toMediaMetadata())
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(216.dp)
                                    .graphicsLayer {
                                        scaleX = cardScale
                                        scaleY = cardScale
                                        alpha = 1f - absOffset * 0.22f
                                    }
                                    .clip(cardShape)
                                    .background(if (isDark) Color(0xFF141822) else Color(0xFFE7ECF5))
                                    .border(
                                        width = 1.dp,
                                        color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                        shape = cardShape
                                    )
                                    .clickable(onClick = onPlayItem)
                            ) {
                                // Parallax background cover
                                AsyncImage(
                                    model = item.thumbnail,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.12f
                                            scaleY = 1.12f
                                            translationX = pageOffset * 42f
                                        }
                                )

                                // Smooth dark readability scrim
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Black.copy(alpha = 0.10f),
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Black.copy(alpha = 0.84f)
                                                )
                                            )
                                        )
                                )

                                // Featured badge pill top-left
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "UNGGULAN",
                                        color = logoTheme.secondaryColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                }

                                // Title + artist bottom-left
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 74.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subtitleText.isNotBlank()) {
                                        Text(
                                            text = subtitleText,
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Tombol Play bulat putih solid di pojok kanan bawah kartu
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(14.dp)
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.White, CircleShape)
                                        .clickable(onClick = onPlayItem),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Putar",
                                        tint = Color(0xFF080A0F),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        if (featuredItems.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(featuredItems.size) { idx ->
                                    val active = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .height(5.dp)
                                            .width(if (active) 18.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) logoTheme.primaryColor
                                                else if (isDark) Color.White.copy(alpha = 0.22f)
                                                else Color.Black.copy(alpha = 0.16f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Filter kategori Explore dengan transisi AnimatedContent mulus
                val categories = remember { listOf("Semua", "Rilis Baru", "Mixes", "Podcast") }
                var selectedCategory by remember { mutableStateOf("Semua") }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    items(categories) { cat ->
                        val active = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        if (isDark) Color.White else Color(0xFF0A0C10)
                                    } else {
                                        if (isDark) Color(0xFF141822).copy(alpha = 0.80f) else Color.Black.copy(alpha = 0.06f)
                                    },
                                    CircleShape
                                )
                                .border(
                                    width = 0.85.dp,
                                    color = if (active) Color.Transparent else if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f),
                                    shape = CircleShape
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) {
                                    if (isDark) Color(0xFF0A0C10) else Color.White
                                } else {
                                    if (isDark) Color(0xFFD5DCE8) else Color(0xFF334155)
                                }
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = selectedCategory,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    },
                    label = "exploreCategoryTransition"
                ) { category ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // New Release Albums
                        if (category == "Semua" || category == "Rilis Baru") {
                            explorePage?.newReleaseAlbums?.takeIf { it.isNotEmpty() }?.let { albums ->
                                NavigationTitle(
                                    title = stringResource(R.string.new_release_albums),
                                )
                                LazyRow(
                                    contentPadding = WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                                ) {
                                    items(albums) { album ->
                                        ytGridItem(album)
                                    }
                                }
                            }
                        }

                        // Podcasts section
                        if (category == "Semua" || category == "Podcast") {
                            val podcasts = explorePage?.podcasts?.takeIf { it.isNotEmpty() }
                                ?: podcastsPage?.featured?.takeIf { it.isNotEmpty() }
                            if (podcasts != null) {
                                NavigationTitle(
                                    title = stringResource(R.string.podcasts),
                                    onClick = {
                                        navController.navigate("podcasts")
                                    },
                                )
                                LazyRow(
                                    contentPadding = WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                                ) {
                                    items(podcasts.flatMap { it.items }.take(10)) { item ->
                                        ytGridItem(item)
                                    }
                                }
                            }
                        }

                        // Mixes section
                        if (category == "Semua" || category == "Mixes") {
                            val mixes = explorePage?.mixes?.takeIf { it.isNotEmpty() }
                                ?: mixesPage?.mixes?.takeIf { it.isNotEmpty() }
                            if (mixes != null) {
                                NavigationTitle(
                                    title = stringResource(R.string.mixes),
                                    onClick = {
                                        navController.navigate("mixes")
                                    },
                                )
                                LazyRow(
                                    contentPadding = WindowInsets.systemBars
                                        .only(WindowInsetsSides.Horizontal)
                                        .asPaddingValues(),
                                ) {
                                    items(mixes.flatMap { it.items }.take(10)) { item ->
                                        ytGridItem(item)
                                    }
                                }
                            }
                        }

                        // Top 100 Charts section
                        if (category == "Semua") {
                            NavigationTitle(
                                title = "Top 100 Charts",
                                onClick = {
                                    navController.navigate("top_charts")
                                },
                            )
                        }

                        Spacer(
                            Modifier.height(
                                LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp
                            )
                        )
                    }
                }
            }
        }
    }
}
