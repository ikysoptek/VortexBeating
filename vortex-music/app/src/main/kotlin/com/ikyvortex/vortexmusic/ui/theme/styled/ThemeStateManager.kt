/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 *
 * State management and DataStore migration for Vortex Music 14 Styled Themes.
 */

package com.ikyvortex.vortexmusic.ui.theme.styled

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.ikyvortex.vortexmusic.constants.AppVisualStyle
import com.ikyvortex.vortexmusic.constants.AppVisualStyleKey
import com.ikyvortex.vortexmusic.constants.SelectedThemeColorKey
import com.ikyvortex.vortexmusic.constants.DarkModeKey
import com.ikyvortex.vortexmusic.constants.DynamicThemeKey
import com.ikyvortex.vortexmusic.constants.PureBlackKey
import com.ikyvortex.vortexmusic.constants.SoftLightModeKey
import com.ikyvortex.vortexmusic.constants.StyledThemeAnnouncementShownKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectBeatReactKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectEnabledKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectIntensityKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectLowBatteryThresholdKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectMusicOnlyKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectPauseBatteryKey
import com.ikyvortex.vortexmusic.constants.StyledThemeEffectSpeedKey
import com.ikyvortex.vortexmusic.constants.StyledThemeIdKey
import com.ikyvortex.vortexmusic.constants.StyledThemeMigrationDoneKey
import com.ikyvortex.vortexmusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

object ThemeStateManager {
    suspend fun ensureMigrated(context: Context): Boolean = withContext(Dispatchers.IO) {
        val prefs = context.dataStore.data.first()
        if (prefs[StyledThemeMigrationDoneKey] == true) {
            val savedId = prefs[StyledThemeIdKey]
            if (savedId != null && !ThemeCatalog.isKnownThemeId(savedId)) {
                context.dataStore.edit { p ->
                    p[StyledThemeIdKey] = ThemeCatalog.DEFAULT_THEME_ID
                }
            }
            return@withContext prefs[StyledThemeAnnouncementShownKey] == false
        }

        val hasLegacyThemePrefs = hasAnyLegacyThemePreference(prefs)
        context.dataStore.edit { p ->
            if (p[StyledThemeMigrationDoneKey] == true) return@edit
            if (hasLegacyThemePrefs) {
                p[StyledThemeIdKey] = ThemeCatalog.LEGACY_THEME_ID
                p[StyledThemeEffectEnabledKey] = false
                p[StyledThemeAnnouncementShownKey] = false
            } else {
                p[StyledThemeIdKey] = ThemeCatalog.DEFAULT_THEME_ID
                p[StyledThemeEffectEnabledKey] = false
                p[StyledThemeAnnouncementShownKey] = true
            }
            p[StyledThemeMigrationDoneKey] = true
        }

        hasLegacyThemePrefs
    }

    internal fun hasAnyLegacyThemePreference(prefs: Preferences): Boolean {
        return prefs.contains(SelectedThemeColorKey) || prefs.contains(DarkModeKey) || prefs.contains(DynamicThemeKey)
    }

    suspend fun markAnnouncementShown(context: Context) = withContext(Dispatchers.IO) {
        context.dataStore.edit { prefs ->
            prefs[StyledThemeAnnouncementShownKey] = true
        }
    }

    suspend fun selectTheme(context: Context, themeId: String) = withContext(Dispatchers.IO) {
        val resolved = ThemeCatalog.findById(themeId)
        context.dataStore.edit { prefs ->
            prefs[StyledThemeIdKey] = resolved.id
            prefs[StyledThemeMigrationDoneKey] = true
        }
    }

    suspend fun resetThemeAndEffectsToDefault(context: Context) = withContext(Dispatchers.IO) {
        context.dataStore.edit { prefs ->
            prefs[StyledThemeIdKey] = ThemeCatalog.DEFAULT_THEME_ID
            prefs[StyledThemeEffectEnabledKey] = false
            prefs[StyledThemeEffectIntensityKey] = EffectIntensity.MEDIUM.name
            prefs[StyledThemeEffectSpeedKey] = EffectSpeed.NORMAL.name
            prefs[StyledThemeEffectMusicOnlyKey] = false
            prefs[StyledThemeEffectPauseBatteryKey] = true
            prefs[StyledThemeEffectBeatReactKey] = false
            prefs[StyledThemeEffectLowBatteryThresholdKey] = 20
            prefs[StyledThemeMigrationDoneKey] = true
            prefs[StyledThemeAnnouncementShownKey] = true
            prefs[AppVisualStyleKey] = AppVisualStyle.LIQUID_GLASS.name
            prefs[PureBlackKey] = false
            prefs[SoftLightModeKey] = true
        }
    }
}
