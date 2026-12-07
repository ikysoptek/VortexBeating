package com.ikyvortex.vortexmusic.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color

enum class LauncherIconStyle(
    val displayName: String,
    val bgStart: Color,
    val bgEnd: Color,
    val fgPrimary: Color,
    val fgSecondary: Color,
    val isOutline: Boolean,
) {
    MONOCHROME("1. Monochrome", Color(0xFF08080A), Color(0xFF08080A), Color(0xFFFFFFFF), Color(0xFFE2E8F0), false),
    GLASSMORPHISM("2. Glassmorphism", Color(0xFF6366F1), Color(0xFFA855F7), Color(0xFFE0E7FF), Color(0xFFC4B5FD), false),
    CYBERPUNK("3. Cyberpunk", Color(0xFF0F0728), Color(0xFF1E1B4B), Color(0xFF00F0FF), Color(0xFFFF00E5), true),
    CLAY_3D("4. 3D Clay", Color(0xFFFB923C), Color(0xFF60A5FA), Color(0xFFF8FAFC), Color(0xFFFED7AA), false),
    NEON_GLOW("5. Neon & Glow", Color(0xFF05070A), Color(0xFF091218), Color(0xFF34D399), Color(0xFF22D3EE), true),
    VINTAGE_RETRO("6. Vintage / Retro", Color(0xFFF3E5AB), Color(0xFFD4A373), Color(0xFF5C2C16), Color(0xFF8B4513), false),
    CHROME_METALLIC("7. Chrome / Metallic", Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFFF8FAFC), Color(0xFF94A3B8), false),
    PLAYFUL_2D("8. Playful 2D", Color(0xFFFACC15), Color(0xFFFDE047), Color(0xFFEF4444), Color(0xFF3B82F6), false),
    NEUMORPHISM("9. Neumorphism", Color(0xFF4B5563), Color(0xFF374151), Color(0xFF6B7280), Color(0xFF9CA3AF), false),
    GOLDEN_LUXURY("10. Golden / Luxury", Color(0xFF0A0908), Color(0xFF1C1917), Color(0xFFFDE047), Color(0xFFD97706), false),
    CORPORATE_BLUE("11. Corporate Blue", Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF93C5FD), Color(0xFFFFFFFF), false),
    MATERIAL_DESIGN("12. Material Design", Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFFE0F2FE), false),
    EXECUTIVE_SILVER("13. Executive Silver", Color(0xFF111827), Color(0xFF1F2937), Color(0xFFF3F4F6), Color(0xFF9CA3AF), false),
    SLATE_GOLD("14. Slate & Gold", Color(0xFF334155), Color(0xFF1E293B), Color(0xFFD4AF37), Color(0xFFFDE68A), true),
    FLAT_NAVY_CREAM("15. Flat Navy & Cream", Color(0xFF172554), Color(0xFF1E3A8A), Color(0xFFFEF3C7), Color(0xFFFDE68A), false),
}

object LauncherIconManager {
    private const val PREFS_NAME = "vortex_launcher_icon_prefs"
    private const val KEY_STYLE = "selected_launcher_style"

    private fun aliasFor(style: LauncherIconStyle): String = when (style) {
            LauncherIconStyle.MONOCHROME -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_MONOCHROME"
            LauncherIconStyle.GLASSMORPHISM -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_GLASSMORPHISM"
            LauncherIconStyle.CYBERPUNK -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_CYBERPUNK"
            LauncherIconStyle.CLAY_3D -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_CLAY_3D"
            LauncherIconStyle.NEON_GLOW -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_NEON_GLOW"
            LauncherIconStyle.VINTAGE_RETRO -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_VINTAGE_RETRO"
            LauncherIconStyle.CHROME_METALLIC -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_CHROME_METALLIC"
            LauncherIconStyle.PLAYFUL_2D -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_PLAYFUL_2D"
            LauncherIconStyle.NEUMORPHISM -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_NEUMORPHISM"
            LauncherIconStyle.GOLDEN_LUXURY -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_GOLDEN_LUXURY"
            LauncherIconStyle.CORPORATE_BLUE -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_CORPORATE_BLUE"
            LauncherIconStyle.MATERIAL_DESIGN -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_MATERIAL_DESIGN"
            LauncherIconStyle.EXECUTIVE_SILVER -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_EXECUTIVE_SILVER"
            LauncherIconStyle.SLATE_GOLD -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_SLATE_GOLD"
            LauncherIconStyle.FLAT_NAVY_CREAM -> "com.ikyvortex.vortexmusic.LauncherStyleAlias_FLAT_NAVY_CREAM"
    }

    fun getCurrentStyle(context: Context): LauncherIconStyle {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STYLE, LauncherIconStyle.MONOCHROME.name)
        return LauncherIconStyle.entries.firstOrNull { it.name == saved } ?: LauncherIconStyle.MONOCHROME
    }

    fun applyLauncherStyle(context: Context, selected: LauncherIconStyle) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STYLE, selected.name)
            .apply()

        try {
            val pm = context.packageManager
            val pkg = context.packageName
            val targetAlias = aliasFor(selected)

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

            LauncherIconStyle.entries.forEach { style ->
                val cls = aliasFor(style)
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
