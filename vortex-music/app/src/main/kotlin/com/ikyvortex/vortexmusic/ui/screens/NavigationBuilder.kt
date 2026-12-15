/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens

import com.ikyvortex.vortexmusic.ui.screens.settings.vx.*
import android.app.Activity
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.ikyvortex.vortexmusic.constants.DarkModeKey
import com.ikyvortex.vortexmusic.constants.PureBlackKey
import com.ikyvortex.vortexmusic.poster.PosterScreen
import com.ikyvortex.vortexmusic.ui.screens.artist.ArtistAlbumsScreen
import com.ikyvortex.vortexmusic.ui.screens.artist.ArtistItemsScreen
import com.ikyvortex.vortexmusic.ui.screens.artist.ArtistScreen
import com.ikyvortex.vortexmusic.ui.screens.artist.ArtistSongsScreen
import com.ikyvortex.vortexmusic.ui.screens.equalizer.EqScreen
import com.ikyvortex.vortexmusic.ui.screens.library.LibraryScreen
import com.ikyvortex.vortexmusic.ui.screens.playlist.AutoPlaylistScreen
import com.ikyvortex.vortexmusic.ui.screens.playlist.CachePlaylistScreen
import com.ikyvortex.vortexmusic.ui.screens.playlist.LocalPlaylistScreen
import com.ikyvortex.vortexmusic.ui.screens.playlist.OnlinePlaylistScreen
import com.ikyvortex.vortexmusic.ui.screens.playlist.TopPlaylistScreen
import com.ikyvortex.vortexmusic.ui.screens.ExploreScreen
import com.ikyvortex.vortexmusic.ui.screens.search.OnlineSearchResult
import com.ikyvortex.vortexmusic.ui.screens.search.SearchScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.AboutScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.AppearanceSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.BackupAndRestore
import com.ikyvortex.vortexmusic.ui.screens.settings.ContentSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.DarkMode
import com.ikyvortex.vortexmusic.ui.screens.settings.PlayerSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.AlarmSettingsScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.PrivacySettings
import com.ikyvortex.vortexmusic.ui.screens.settings.RomanizationSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.SettingsScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.StorageSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.ThemeScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.LogoThemeScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.UpdaterScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.AiSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.integrations.DiscordSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.integrations.IntegrationScreen
import com.ikyvortex.vortexmusic.ui.screens.settings.integrations.LastFMSettings
import com.ikyvortex.vortexmusic.ui.screens.settings.integrations.ListenTogetherSettings
import com.ikyvortex.vortexmusic.ui.screens.recognition.RecognitionScreen
import com.ikyvortex.vortexmusic.ui.screens.recognition.RecognitionHistoryScreen
import com.ikyvortex.vortexmusic.ui.screens.story.StoryDetailScreen
import com.ikyvortex.vortexmusic.ui.screens.story.StoryExploreScreen
import com.ikyvortex.vortexmusic.ui.screens.story.StoryHomeScreen
import com.ikyvortex.vortexmusic.ui.screens.story.StoryLibraryScreen
import com.ikyvortex.vortexmusic.ui.screens.story.StorySearchScreen
import com.ikyvortex.vortexmusic.ui.screens.story.StoryViewerScreen
import com.ikyvortex.vortexmusic.ui.screens.wrapped.WrappedScreen
import java.net.URLDecoder
import com.ikyvortex.vortexmusic.utils.rememberEnumPreference
import com.ikyvortex.vortexmusic.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    latestVersionName: String,
    activity: Activity,
    snackbarHostState: SnackbarHostState
) {
    composable(Screens.Home.route) {
        HomeScreen(navController = navController, snackbarHostState = snackbarHostState)
    }

    composable("search_input") {
        val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = true)
        val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.ON)
        val isSystemInDarkTheme = isSystemInDarkTheme()
        val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        }
        val pureBlack = remember(pureBlackEnabled, useDarkTheme) {
            pureBlackEnabled && useDarkTheme
        }
        SearchScreen(
            navController = navController,
            pureBlack = pureBlack
        )
    }

    composable(Screens.Library.route) {
        com.ikyvortex.vortexmusic.ui.screens.library.LibraryScreen(navController = navController)
    }

    composable(Screens.Tools.route) {
        com.ikyvortex.vortexmusic.tools.ToolsHubScreen(navController, asTab = true)
    }

    composable(Screens.Profile.route) {
        ProfileScreen(navController)
    }

    composable("listen_together") {
        ListenTogetherScreen(navController)
    }

    composable("history") {
        HistoryScreen(navController)
    }

    composable("new_releases") {
        NewReleasesScreen(navController, snackbarHostState)
    }

    composable("stats") {
        StatsScreen(navController)
    }

    composable("poster") {
        PosterScreen(navController)
    }

    composable("vmc_ai") {
        com.ikyvortex.vortexmusic.tools.VmcAiChatScreen(navController)
    }

    composable("tools") {
        com.ikyvortex.vortexmusic.tools.ToolsHubScreen(navController)
    }

    composable("tools/{toolId}") { entry ->
        com.ikyvortex.vortexmusic.tools.ToolDetailScreen(navController, entry.arguments?.getString("toolId").orEmpty())
    }

    composable("motion_poster") {
        com.ikyvortex.vortexmusic.tools.MotionPosterScreen(navController)
    }

    composable("code_video") {
        com.ikyvortex.vortexmusic.tools.MotionPosterScreen(navController, codeOnly = true)
    }
    composable("motion_studio") {
        com.ikyvortex.vortexmusic.tools.MotionPosterScreen(navController, cinemaOnly = true)
    }

    composable("mood_and_genres") {
        MoodAndGenresScreen(navController, scrollBehavior)
    }

    composable("podcasts") {
        PodcastsScreen(navController, scrollBehavior)
    }

    composable("mixes") {
        MixesScreen(navController, scrollBehavior)
    }

    composable("top_charts") {
        TopChartsScreen(navController, scrollBehavior)
    }

    composable("account") {
        AccountScreen(navController, scrollBehavior)
    }

    composable("new_release") {
        NewReleaseScreen(navController, scrollBehavior)
    }

    composable("charts_screen") {
        ChartsScreen(navController)
    }

    composable("explore") {
        ExploreScreen(navController)
    }

    composable(
        route = "browse/{browseId}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
            }
        )
    ) {
        BrowseScreen(
            navController,
            scrollBehavior,
            it.arguments?.getString("browseId")
        )
    }

    composable(
        route = "search/{query}",
        arguments = listOf(
            navArgument("query") {
                type = NavType.StringType
            },
        ),
        enterTransition = {
            fadeIn(tween(250))
        },
        exitTransition = {
            if (targetState.destination.route?.startsWith("search/") == true) {
                fadeOut(tween(200))
            } else {
                fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            if (initialState.destination.route?.startsWith("search/") == true) {
                fadeIn(tween(250))
            } else {
                fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            fadeOut(tween(200))
        },
    ) {
        OnlineSearchResult(navController)
    }

    composable(
        route = "album/{albumId}",
        arguments = listOf(
            navArgument("albumId") {
                type = NavType.StringType
            },
        ),
    ) {
        AlbumScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}/songs",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}/albums",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            }
        )
    ) {
        ArtistAlbumsScreen(navController, scrollBehavior)
    }

    composable(
        route = "artist/{artistId}/items?browseId={browseId}?params={params}",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        ArtistItemsScreen(navController, scrollBehavior)
    }

    composable(
        route = "online_playlist/{playlistId}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "online_podcast/{playlistId}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "local_playlist/{playlistId}",
        arguments = listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        LocalPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "auto_playlist/{playlist}",
        arguments = listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
    ) {
        AutoPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "cache_playlist/{playlist}",
        arguments = listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "top_playlist/{top}",
        arguments = listOf(
            navArgument("top") {
                type = NavType.StringType
            },
        ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }

    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        YouTubeBrowseScreen(navController)
    }

    composable("settings") {
        SettingsScreen(navController, scrollBehavior, latestVersionName)
    }

    composable("settings/appearance") {
        AppearanceSettings(navController, scrollBehavior, activity, snackbarHostState)
    }

    composable("settings/appearance/theme") {
        ThemeScreen(navController)
    }
    composable("settings/appearance/fonts/store") {
        com.ikyvortex.vortexmusic.ui.screens.settings.fonts.FontStoreScreen(navController)
    }
    composable("settings/appearance/fonts/downloaded") {
        com.ikyvortex.vortexmusic.ui.screens.settings.fonts.DownloadedFontsScreen(navController)
    }
    composable("settings/appearance/fonts/licenses") {
        com.ikyvortex.vortexmusic.ui.screens.settings.fonts.FontLicensesScreen(navController)
    }
    composable("settings/logo_theme") {
        LogoThemeScreen(navController)
    }

    composable("settings/content") {
        ContentSettings(navController, scrollBehavior)
    }

    composable("settings/content/romanization") {
        RomanizationSettings(navController, scrollBehavior)
    }

    composable("settings/ai") {
        AiSettings(navController, scrollBehavior)
    }
    
    composable("settings/player") {
        PlayerSettings(navController, scrollBehavior)
    }

    composable("settings/alarm") {
        AlarmSettingsScreen(navController, scrollBehavior)
    }

    composable("settings/display") { DisplayScreen(navController) }
    composable("settings/performance") { PerformanceScreen(navController) }
    composable("settings/data") { DataHubScreen(navController) }
    composable("settings/lyrics_style") { LyricsStyleScreen(navController) }
    composable("settings/island") { IslandSettingsScreen(navController) }
    composable("settings/storage") {
        StorageSettings(navController, scrollBehavior)
    }

    composable("settings/privacy") {
        PrivacySettings(navController, scrollBehavior)
    }

    composable("settings/backup_restore") {
        BackupAndRestore(navController, scrollBehavior)
    }

    composable("settings/integrations") {
        IntegrationScreen(navController, scrollBehavior)
    }

    composable("settings/integrations/discord") {
        DiscordSettings(navController, scrollBehavior)
    }

    composable("settings/integrations/lastfm") {
        LastFMSettings(navController, scrollBehavior)
    }

    composable(route = "settings/integrations/listen_together") {
        ListenTogetherSettings(navController, scrollBehavior)
    }


    composable("settings/updater") {
        UpdaterScreen(navController, scrollBehavior)
    }

    composable("settings/about") {
        AboutScreen(navController, scrollBehavior)
    }

    composable("login") {
        LoginScreen(navController)
    }

    composable("wrapped") {
        WrappedScreen(navController)
    }

    dialog("equalizer") {
        EqScreen()
    }

    composable("recognition") {
        RecognitionScreen(navController)
    }

    composable("recognition_history") {
        RecognitionHistoryScreen(navController)
    }

    composable("settings/island") { IslandSettingsScreen(navController) }

    // Mode Baca (Komik & Cerita) Routes
    composable(Screens.StoryHome.route) {
        StoryHomeScreen(navController)
    }

    composable(Screens.StorySchedule.route) {
        StoryExploreScreen(navController = navController, initialTab = null)
    }

    composable(
        route = "story_schedule?tab={tab}",
        arguments = listOf(
            navArgument("tab") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        StoryExploreScreen(
            navController = navController,
            initialTab = backStackEntry.arguments?.getString("tab"),
        )
    }

    composable(Screens.StorySearch.route) {
        StorySearchScreen(navController)
    }

    composable(Screens.StoryLibrary.route) {
        StoryLibraryScreen(navController)
    }

    composable(
        route = "story_detail/{titleNo}?type={type}&server={server}&url={url}",
        arguments = listOf(
            navArgument("titleNo") { type = NavType.LongType },
            navArgument("type") {
                type = NavType.StringType
                defaultValue = "WEBTOON"
            },
            navArgument("server") {
                type = NavType.StringType
                defaultValue = "SERVER_1"
            },
            navArgument("url") {
                type = NavType.StringType
                defaultValue = ""
            },
        )
    ) { backStackEntry ->
        val tNo = backStackEntry.arguments?.getLong("titleNo") ?: 0L
        val typeRaw = backStackEntry.arguments?.getString("type") ?: "WEBTOON"
        val serverRaw = backStackEntry.arguments?.getString("server") ?: "SERVER_1"
        val encUrl = backStackEntry.arguments?.getString("url").orEmpty()
        val decUrl = runCatching { URLDecoder.decode(encUrl, "UTF-8") }.getOrDefault(encUrl)
        StoryDetailScreen(
            titleNo = tNo,
            typeRaw = typeRaw,
            serverRaw = serverRaw,
            urlHint = decUrl,
            navController = navController,
        )
    }

    composable(
        route = "story_viewer/{titleNo}/{episodeNo}?type={type}&server={server}&viewerUrl={viewerUrl}&posterUrl={posterUrl}",
        enterTransition = { fadeIn(tween(170)) },
        exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(150)) },
        popExitTransition = { fadeOut(tween(140)) },
        arguments = listOf(
            navArgument("titleNo") { type = NavType.LongType },
            navArgument("episodeNo") { type = NavType.IntType },
            navArgument("type") {
                type = NavType.StringType
                defaultValue = "WEBTOON"
            },
            navArgument("server") {
                type = NavType.StringType
                defaultValue = "SERVER_1"
            },
            navArgument("viewerUrl") {
                type = NavType.StringType
                defaultValue = ""
            },
            navArgument("posterUrl") {
                type = NavType.StringType
                defaultValue = ""
            },
        )
    ) { backStackEntry ->
        val tNo = backStackEntry.arguments?.getLong("titleNo") ?: 0L
        val epNo = backStackEntry.arguments?.getInt("episodeNo") ?: 1
        val typeRaw = backStackEntry.arguments?.getString("type") ?: "WEBTOON"
        val serverRaw = backStackEntry.arguments?.getString("server") ?: "SERVER_1"
        val encViewer = backStackEntry.arguments?.getString("viewerUrl").orEmpty()
        val encPoster = backStackEntry.arguments?.getString("posterUrl").orEmpty()
        val decViewer = runCatching { URLDecoder.decode(encViewer, "UTF-8") }.getOrDefault(encViewer)
        val decPoster = runCatching { URLDecoder.decode(encPoster, "UTF-8") }.getOrDefault(encPoster)
        StoryViewerScreen(
            titleNo = tNo,
            episodeNo = epNo,
            typeRaw = typeRaw,
            serverRaw = serverRaw,
            viewerUrl = decViewer,
            posterUrl = decPoster,
            navController = navController,
        )
    }
}
