/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.ikyvortex.vortexmusic.R

@Immutable
sealed class Screens(
    @StringRes val titleId: Int,
    @DrawableRes val iconIdInactive: Int,
    @DrawableRes val iconIdActive: Int,
    val route: String,
) {
    object Home : Screens(
        titleId = R.string.home,
        iconIdInactive = R.drawable.home_outlined,
        iconIdActive = R.drawable.home_filled,
        route = "home"
    )

    object Search : Screens(
        titleId = R.string.explore,
        iconIdInactive = R.drawable.explore_outlined,
        iconIdActive = R.drawable.search,
        route = "explore"
    )

    object Library : Screens(
        titleId = R.string.filter_library,
        iconIdInactive = R.drawable.library_music_outlined,
        iconIdActive = R.drawable.library_music_filled,
        route = "library"
    )

    object Tools : Screens(
        titleId = R.string.tools_tab,
        iconIdInactive = R.drawable.grid_view,
        iconIdActive = R.drawable.grid_view,
        route = "tools_tab"
    )

    object Profile : Screens(
        titleId = R.string.profile,
        iconIdInactive = R.drawable.ic_profile_outlined,
        iconIdActive = R.drawable.ic_profile_filled,
        route = "profile"
    )

    object StoryHome : Screens(
        titleId = R.string.tab_story_home,
        iconIdInactive = R.drawable.home_outlined,
        iconIdActive = R.drawable.home_filled,
        route = "story_home"
    )

    object StorySchedule : Screens(
        titleId = R.string.tab_story_schedule,
        iconIdInactive = R.drawable.grid_view,
        iconIdActive = R.drawable.grid_view,
        route = "story_schedule"
    )

    object StorySearch : Screens(
        titleId = R.string.tab_story_search,
        iconIdInactive = R.drawable.search,
        iconIdActive = R.drawable.search,
        route = "story_search"
    )

    object StoryLibrary : Screens(
        titleId = R.string.tab_story_library,
        iconIdInactive = R.drawable.favorite_border,
        iconIdActive = R.drawable.favorite,
        route = "story_library"
    )

    companion object {
        val MainScreens = listOf(Home, Search, Library, Tools, Profile)
        val StoryScreens = listOf(StoryHome, StorySchedule, StorySearch, StoryLibrary)
    }
}