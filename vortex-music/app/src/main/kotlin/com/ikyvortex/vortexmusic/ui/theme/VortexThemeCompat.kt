package com.ikyvortex.vortexmusic.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ikyvortex.vortexmusic.constants.LogoColorMode

data class ExtendedThemeColors(
    val logoColor: Color = Color(0xFF38BDF8),
    val customIconUri: String = "",
    val iconStyleDrawableRes: Int? = null,
    val accentColor: Color = Color(0xFF38BDF8),
    val cardBg: Color = Color(0xFF111318),
    val textPrimary: Color = Color.White,
    val textSecondary: Color = Color(0xFF94A3B8),
)

val LocalExtendedThemeColors = staticCompositionLocalOf { ExtendedThemeColors() }

object VortexThemeRuntimeState {
    @Volatile var activeIconDrawableRes: Int? = null
    @Volatile var logoColorMode: LogoColorMode = LogoColorMode.FOLLOW_THEME
    @Volatile var customLogoColor: Color = Color(0xFF38BDF8)
    @Volatile var customIconUri: String = ""
}
