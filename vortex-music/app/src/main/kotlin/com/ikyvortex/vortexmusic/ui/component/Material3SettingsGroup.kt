/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.utils.frostedGlassSurface
import com.ikyvortex.vortexmusic.ui.utils.liquidGlassPill
import com.ikyvortex.vortexmusic.ui.utils.obsidianGlassSurface

/**
 * Soft curated tints for iOS-style circular glass icon orbs inside settings groups.
 */
private val SoftSettingsTintsDark = listOf(
    Color(0xFF7DD3FC), // Soft Sky Cyan
    Color(0xFF6EE7B7), // Soft Emerald Mint
    Color(0xFFC4B5FD), // Soft Lavender Violet
    Color(0xFFFCD34D), // Soft Warm Amber
    Color(0xFFF9A8D4), // Soft Rose Pink
    Color(0xFF5EEAD4), // Soft Aqua Teal
)

private val SoftSettingsTintsLight = listOf(
    Color(0xFF0284C7),
    Color(0xFF059669),
    Color(0xFF7C3AED),
    Color(0xFFD97706),
    Color(0xFFDB2777),
    Color(0xFF0D9488),
)

/**
 * iOS Grouped Inset Glass Card settings group styled for Vortex Obsidian Glass.
 * @param title The title of the settings group
 * @param items List of settings items to display inside one unified glass card
 */
@Composable
fun Material3SettingsGroup(
    title: String? = null,
    items: List<Material3SettingsItem>
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cyanAccent = if (isDark) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep
    val groupShape = RoundedCornerShape(22.dp)
    val separatorColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        // iOS inset section header with subtle cyan indicator dot
        title?.let {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 7.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(cyanAccent)
                )
                Text(
                    text = it.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    ),
                    color = if (isDark) VortexObsidianGlass.MutedSlate else Color(0xFF475569)
                )
            }
        }

        // Unified iOS Grouped Inset Glass Card containing all items
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .obsidianGlassSurface(
                    shape = groupShape,
                    isHighlighted = items.any { it.isHighlighted },
                    accentCyan = items.any { it.isHighlighted }
                )
        ) {
            items.forEachIndexed { index, item ->
                val defaultPalette = if (isDark) SoftSettingsTintsDark else SoftSettingsTintsLight
                val resolvedIconTint = item.iconTint ?: defaultPalette[index % defaultPalette.size]

                Material3SettingsItemRow(
                    item = item,
                    resolvedIconTint = resolvedIconTint,
                    isDark = isDark
                )

                if (index < items.lastIndex) {
                    // iOS inset hairline separator aligned with text column
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = if (item.icon != null) 68.dp else 16.dp, end = 16.dp)
                            .height(0.7.dp)
                            .background(separatorColor)
                    )
                }
            }
        }
    }
}

/**
 * Individual settings item row with soft-colored circular glass icon orb.
 */
@Composable
private fun Material3SettingsItemRow(
    item: Material3SettingsItem,
    resolvedIconTint: Color,
    isDark: Boolean,
) {
    val cyanAccent = if (isDark) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (item.isHighlighted) {
                    Modifier.background(cyanAccent.copy(alpha = if (isDark) 0.09f else 0.07f))
                } else Modifier
            )
            .clickable(
                enabled = item.enabled && item.onClick != null,
                onClick = { item.onClick?.invoke() }
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Soft-colored icon inside a circular glass orb
        item.icon?.let { icon ->
            val effectiveTint = if (!item.enabled) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
            } else {
                resolvedIconTint
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        effectiveTint.copy(alpha = if (isDark) 0.16f else 0.13f),
                        CircleShape
                    )
                    .border(
                        width = 0.8.dp,
                        color = effectiveTint.copy(alpha = if (isDark) 0.40f else 0.28f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.showBadge) {
                    BadgedBox(
                        badge = {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        }
                    ) {
                        Icon(
                            painter = icon,
                            contentDescription = null,
                            tint = effectiveTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else {
                    Icon(
                        painter = icon,
                        contentDescription = null,
                        tint = effectiveTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))
        }

        // Title and description
        Column(
            modifier = Modifier.weight(1f)
        ) {
            ProvideTextStyle(
                MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!item.enabled)
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    else
                        MaterialTheme.colorScheme.onSurface
                )
            ) {
                item.title()
            }

            item.description?.let { desc ->
                Spacer(modifier = Modifier.height(2.dp))
                ProvideTextStyle(
                    MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        color = if (!item.enabled)
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    desc()
                }
            }
        }

        // Trailing content or subtle iOS-style navigation chevron
        val trailing = item.trailingContent
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        } else if (item.onClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = if (item.enabled) {
                    if (isDark) VortexObsidianGlass.MutedSlate.copy(alpha = 0.75f)
                    else Color(0xFF64748B)
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                },
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Data class for Material 3 settings item
 */
data class Material3SettingsItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val enabled: Boolean = true,
    val iconTint: Color? = null,
    val onClick: (() -> Unit)? = null
)
