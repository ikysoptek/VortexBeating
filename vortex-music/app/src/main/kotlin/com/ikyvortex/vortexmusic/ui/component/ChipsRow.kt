/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.ui.screens.OptionStats
import com.ikyvortex.vortexmusic.ui.theme.LocalAppVisualStyle
import com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass

@Composable
fun <E> ChipsRow(
    chips: List<Pair<E, String>>,
    currentValue: E,
    onValueUpdate: (E) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isEditorial = LocalAppVisualStyle.current == "EDITORIAL" && !LocalSoftTheme.current
    val chipShape = if (isEditorial) RoundedCornerShape(10.dp) else CircleShape

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
    ) {
        Spacer(Modifier.width(16.dp))

        chips.forEach { (value, label) ->
            val isSelected = currentValue == value
            val bg = when {
                isEditorial && isSelected && isDark -> Color(0xFFF5F2EB)
                isEditorial && isSelected && !isDark -> Color(0xFF111111)
                isEditorial && isDark -> Color(0xFF15161A)
                isEditorial -> Color(0xFFECEEF3)
                isSelected && isDark -> VortexObsidianGlass.CyanNeon.copy(alpha = 0.18f)
                isSelected && !isDark -> VortexObsidianGlass.CyanNeon.copy(alpha = 0.16f)
                isDark -> VortexObsidianGlass.ObsidianSurface.copy(alpha = VortexObsidianGlass.ObsidianSurfaceAlpha)
                else -> Color.White.copy(alpha = 0.72f)
            }
            val textColor = when {
                isEditorial && isSelected && isDark -> Color(0xFF08080A)
                isEditorial && isSelected && !isDark -> Color(0xFFFBF9F5)
                isSelected && isDark -> Color(0xFFE0F2FE)
                isSelected && !isDark -> VortexObsidianGlass.CyanNeonDeep
                isDark -> Color(0xFFCBD5E1)
                else -> Color(0xFF1E293B)
            }
            val borderBrush = Brush.verticalGradient(
                colors = when {
                    isSelected -> listOf(
                        VortexObsidianGlass.CyanNeonBright.copy(alpha = if (isDark) 0.72f else 0.65f),
                        VortexObsidianGlass.CyanNeon.copy(alpha = if (isDark) 0.34f else 0.30f)
                    )
                    isDark -> listOf(
                        VortexObsidianGlass.SilverSpecular.copy(alpha = 0.30f),
                        VortexObsidianGlass.CyanNeon.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.05f)
                    )
                    else -> listOf(
                        Color.Black.copy(alpha = 0.12f),
                        Color.Black.copy(alpha = 0.05f)
                    )
                }
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .clip(chipShape)
                    .background(bg, chipShape)
                    .border(0.8.dp, borderBrush, chipShape)
                    .clickable { onValueUpdate(value) }
                    .padding(horizontal = 15.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    letterSpacing = (-0.1).sp,
                    color = textColor,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }

            Spacer(Modifier.width(8.dp))
        }

        Spacer(Modifier.width(8.dp))
    }
}

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@Composable
fun <Int> ChoiceChipsRow(
    chips: List<Pair<Int, String>>,
    options: List<Pair<OptionStats, String>>,
    selectedOption: OptionStats,
    onSelectionChange: (OptionStats) -> Unit,
    currentValue: Int,
    onValueUpdate: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val chipShape = CircleShape
    var expandIconDegree by remember { mutableFloatStateOf(0f) }
    val rotationAnimation by animateFloatAsState(
        targetValue = expandIconDegree,
        animationSpec = tween(durationMillis = 400),
        label = "",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
    ) {
        var expanded by remember { mutableStateOf(false) }

        Column {
            val activeBg = VortexObsidianGlass.CyanNeon.copy(alpha = if (isDark) 0.20f else 0.16f)
            val activeFg = if (isDark) Color(0xFFE0F2FE) else VortexObsidianGlass.CyanNeonDeep
            val activeBorder = VortexObsidianGlass.CyanNeon.copy(alpha = 0.60f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .clip(chipShape)
                    .background(activeBg, chipShape)
                    .border(0.8.dp, activeBorder, chipShape)
                    .clickable {
                        expanded = !expanded
                        expandIconDegree -= 180
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = when (selectedOption) {
                        OptionStats.WEEKS -> stringResource(id = R.string.weeks)
                        OptionStats.MONTHS -> stringResource(id = R.string.months)
                        OptionStats.YEARS -> stringResource(id = R.string.years)
                        OptionStats.CONTINUOUS -> stringResource(id = R.string.continuous)
                    },
                    color = activeFg,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.expand_more),
                    contentDescription = null,
                    tint = activeFg,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer(rotationZ = rotationAnimation),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandIn() + fadeIn(),
                exit = shrinkOut() + fadeOut(),
            ) {
                DropdownMenu(
                    modifier = Modifier.padding(start = 12.dp),
                    expanded = expanded,
                    onDismissRequest = {
                        expanded = false
                        expandIconDegree -= 180
                    },
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = option.second) },
                            onClick = {
                                onSelectionChange(option.first)
                                expandIconDegree -= 180
                                expanded = false
                            },
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = selectedOption,
            transitionSpec = { slideInHorizontally() + fadeIn() togetherWith slideOutHorizontally() + fadeOut() },
            label = "",
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
            ) {
                chips.forEach { (value, label) ->
                    val isSelected = currentValue == value
                    val bg = when {
                        isSelected && isDark -> VortexObsidianGlass.CyanNeon.copy(alpha = 0.18f)
                        isSelected && !isDark -> VortexObsidianGlass.CyanNeon.copy(alpha = 0.15f)
                        isDark -> VortexObsidianGlass.ObsidianSurface.copy(alpha = VortexObsidianGlass.ObsidianSurfaceAlpha)
                        else -> Color.White.copy(alpha = 0.72f)
                    }
                    val textColor = when {
                        isSelected && isDark -> Color(0xFFE0F2FE)
                        isSelected && !isDark -> VortexObsidianGlass.CyanNeonDeep
                        isDark -> Color(0xFFCBD5E1)
                        else -> Color(0xFF1E293B)
                    }
                    val chipBorder = if (isSelected) {
                        VortexObsidianGlass.CyanNeon.copy(alpha = 0.65f)
                    } else if (isDark) {
                        VortexObsidianGlass.SilverSpecular.copy(alpha = 0.22f)
                    } else {
                        Color.Black.copy(alpha = 0.10f)
                    }
                    Spacer(Modifier.width(8.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .clip(chipShape)
                            .background(bg, chipShape)
                            .border(0.8.dp, chipBorder, chipShape)
                            .clickable { onValueUpdate(value) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
