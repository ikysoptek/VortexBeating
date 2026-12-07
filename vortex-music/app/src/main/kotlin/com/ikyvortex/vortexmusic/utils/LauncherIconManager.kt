package com.ikyvortex.vortexmusic.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme

object LauncherIconManager {
    private fun aliasFor(theme: AppLogoTheme): String = when (theme) {
            AppLogoTheme.MONOCHROME_WHITE -> "com.ikyvortex.vortexmusic.LauncherAlias_MONOCHROME_WHITE"
            AppLogoTheme.ELECTRIC_CYAN -> "com.ikyvortex.vortexmusic.LauncherAlias_ELECTRIC_CYAN"
            AppLogoTheme.NEON_VIOLET -> "com.ikyvortex.vortexmusic.LauncherAlias_NEON_VIOLET"
            AppLogoTheme.CRIMSON_RED -> "com.ikyvortex.vortexmusic.LauncherAlias_CRIMSON_RED"
            AppLogoTheme.AMBER_GOLD -> "com.ikyvortex.vortexmusic.LauncherAlias_AMBER_GOLD"
            AppLogoTheme.EMERALD -> "com.ikyvortex.vortexmusic.LauncherAlias_EMERALD"
            AppLogoTheme.SAKURA_PINK -> "com.ikyvortex.vortexmusic.LauncherAlias_SAKURA_PINK"
            AppLogoTheme.MIDNIGHT_BLUE -> "com.ikyvortex.vortexmusic.LauncherAlias_MIDNIGHT_BLUE"
            AppLogoTheme.SUNSET_ORANGE -> "com.ikyvortex.vortexmusic.LauncherAlias_SUNSET_ORANGE"
            AppLogoTheme.MINT -> "com.ikyvortex.vortexmusic.LauncherAlias_MINT"
            AppLogoTheme.OBSIDIAN_SILVER -> "com.ikyvortex.vortexmusic.LauncherAlias_OBSIDIAN_SILVER"
            AppLogoTheme.AURORA_GRADIENT -> "com.ikyvortex.vortexmusic.LauncherAlias_AURORA_GRADIENT"
            AppLogoTheme.CYBER_LIME -> "com.ikyvortex.vortexmusic.LauncherAlias_CYBER_LIME"
            AppLogoTheme.ROSE_GOLD -> "com.ikyvortex.vortexmusic.LauncherAlias_ROSE_GOLD"
            AppLogoTheme.COBALT_PULSE -> "com.ikyvortex.vortexmusic.LauncherAlias_COBALT_PULSE"
            AppLogoTheme.MAGENTA_FLARE -> "com.ikyvortex.vortexmusic.LauncherAlias_MAGENTA_FLARE"
            AppLogoTheme.TEAL_GLACIER -> "com.ikyvortex.vortexmusic.LauncherAlias_TEAL_GLACIER"
            AppLogoTheme.SOLAR_YELLOW -> "com.ikyvortex.vortexmusic.LauncherAlias_SOLAR_YELLOW"
            AppLogoTheme.LAVENDER_MIST -> "com.ikyvortex.vortexmusic.LauncherAlias_LAVENDER_MIST"
            AppLogoTheme.CORAL_REEF -> "com.ikyvortex.vortexmusic.LauncherAlias_CORAL_REEF"
            AppLogoTheme.ARCTIC_ICE -> "com.ikyvortex.vortexmusic.LauncherAlias_ARCTIC_ICE"
            AppLogoTheme.VELVET_PLUM -> "com.ikyvortex.vortexmusic.LauncherAlias_VELVET_PLUM"
            AppLogoTheme.COPPER_BRONZE -> "com.ikyvortex.vortexmusic.LauncherAlias_COPPER_BRONZE"
            AppLogoTheme.NEON_PEACH -> "com.ikyvortex.vortexmusic.LauncherAlias_NEON_PEACH"
            AppLogoTheme.ROYAL_INDIGO -> "com.ikyvortex.vortexmusic.LauncherAlias_ROYAL_INDIGO"
            AppLogoTheme.JADE_FOREST -> "com.ikyvortex.vortexmusic.LauncherAlias_JADE_FOREST"
            AppLogoTheme.PRISM_SPECTRUM -> "com.ikyvortex.vortexmusic.LauncherAlias_PRISM_SPECTRUM"
            AppLogoTheme.HYPER_TURQUOISE -> "com.ikyvortex.vortexmusic.LauncherAlias_HYPER_TURQUOISE"
    }

    fun applyLauncherIcon(context: Context, selected: AppLogoTheme) {
        try {
            val pm = context.packageManager
            val pkg = context.packageName
            val targetAlias = aliasFor(selected)

            // Nonaktifkan alias bawaan lama jika ada
            listOf(
                "$pkg.MainActivityAlias",
                "$pkg.MainActivityStatic"
            ).forEach { oldName ->
                try {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, oldName),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Exception) {}
            }

            AppLogoTheme.entries.forEach { theme ->
                val cls = aliasFor(theme)
                val state = if (cls == targetAlias) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                try {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, cls),
                        state,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }
}
