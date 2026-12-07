/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme

/**
 * Emblem sayap modern simetris Vortex Music (HD vector path, tanpa huruf V).
 */
@Composable
fun VortexLogoMark(
    logoTheme: AppLogoTheme = LocalAppLogoTheme.current,
    modifier: Modifier = Modifier,
) {
    val animatedPrimary by animateColorAsState(
        targetValue = logoTheme.primaryColor,
        animationSpec = tween(320),
        label = "vortexLogoPrimary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = logoTheme.secondaryColor,
        animationSpec = tween(320),
        label = "vortexLogoSecondary"
    )

    Canvas(modifier = modifier) {
        val sx = size.width / 100f
        val sy = size.height / 100f

        val mainBrush = Brush.linearGradient(
            colors = listOf(animatedPrimary, animatedSecondary),
            start = Offset(size.width * 0.1f, size.height * 0.15f),
            end = Offset(size.width * 0.9f, size.height * 0.85f)
        )
        val crestBrush = Brush.linearGradient(
            colors = listOf(animatedSecondary, animatedPrimary),
            start = Offset(size.width * 0.5f, size.height * 0.4f),
            end = Offset(size.width * 0.5f, size.height * 0.6f)
        )

        val wingsPath = Path().apply {
            moveTo(50f * sx, 54f * sy)
            cubicTo(45f * sx, 44f * sy, 31f * sx, 30f * sy, 12f * sx, 16f * sy)
            lineTo(35f * sx, 37f * sy)
            lineTo(17f * sx, 30f * sy)
            lineTo(34f * sx, 43f * sy)
            lineTo(21f * sx, 41f * sy)
            lineTo(36f * sx, 49f * sy)
            lineTo(27f * sx, 51f * sy)
            lineTo(41f * sx, 56f * sy)
            cubicTo(44f * sx, 58f * sy, 46f * sx, 61f * sy, 48f * sx, 65f * sy)
            lineTo(37f * sx, 85f * sy)
            lineTo(41f * sx, 85f * sy)
            lineTo(50f * sx, 69f * sy)
            lineTo(59f * sx, 85f * sy)
            lineTo(63f * sx, 85f * sy)
            lineTo(52f * sx, 65f * sy)
            cubicTo(54f * sx, 61f * sy, 56f * sx, 58f * sy, 59f * sx, 56f * sy)
            lineTo(73f * sx, 51f * sy)
            lineTo(64f * sx, 49f * sy)
            lineTo(79f * sx, 41f * sy)
            lineTo(66f * sx, 43f * sy)
            lineTo(83f * sx, 30f * sy)
            lineTo(65f * sx, 37f * sy)
            lineTo(88f * sx, 16f * sy)
            cubicTo(69f * sx, 30f * sy, 55f * sx, 44f * sy, 50f * sx, 54f * sy)
            close()
        }
        drawPath(path = wingsPath, brush = mainBrush)

        val centerCrest = Path().apply {
            moveTo(42f * sx, 46f * sy)
            cubicTo(45f * sx, 42f * sy, 48f * sx, 43f * sy, 50f * sx, 47f * sy)
            cubicTo(52f * sx, 43f * sy, 55f * sx, 42f * sy, 58f * sx, 46f * sy)
            cubicTo(56f * sx, 51f * sy, 53f * sx, 54f * sy, 50f * sx, 56f * sy)
            cubicTo(47f * sx, 54f * sy, 44f * sx, 51f * sy, 42f * sx, 46f * sy)
            close()
        }
        drawPath(path = centerCrest, brush = crestBrush)
    }
}

@Composable
fun VortexGlassLogoBadge(
    logoTheme: AppLogoTheme = LocalAppLogoTheme.current,
    badgeSize: Dp = 36.dp,
    cornerRadius: Dp = 12.dp,
    isDarkSurface: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val animatedGlow by animateColorAsState(
        targetValue = logoTheme.glowColor,
        animationSpec = tween(320),
        label = "vortexBadgeGlow"
    )
    val animatedPrimary by animateColorAsState(
        targetValue = logoTheme.primaryColor,
        animationSpec = tween(320),
        label = "vortexBadgePrimary"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF14161C).copy(alpha = 0.92f),
                        Color(0xFF08080A).copy(alpha = 0.98f)
                    )
                )
            )
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedGlow.copy(alpha = 0.22f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        animatedPrimary.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        VortexLogoMark(
            logoTheme = logoTheme,
            modifier = Modifier.size(badgeSize * 0.72f)
        )
    }
}

@Composable
fun VortexTopBarBrand(
    logoTheme: AppLogoTheme = LocalAppLogoTheme.current,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val titleColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0A0C10)
    val animatedSubColor by animateColorAsState(
        targetValue = if (isDark) {
            logoTheme.secondaryColor.copy(alpha = 0.88f)
        } else {
            if (logoTheme == AppLogoTheme.MONOCHROME_WHITE) Color(0xFF475569) else logoTheme.primaryColor
        },
        animationSpec = tween(320),
        label = "vortexBrandSubColor"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        VortexGlassLogoBadge(
            logoTheme = logoTheme,
            badgeSize = if (compact) 32.dp else 36.dp,
            cornerRadius = 12.dp,
            isDarkSurface = isDark
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 1.dp)
        ) {
            Text(
                text = "VORTEX",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (compact) 14.sp else 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.6.sp,
                    lineHeight = 16.sp
                ),
                color = titleColor,
                maxLines = 1
            )
            Text(
                text = "Music",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                    lineHeight = 12.sp
                ),
                color = animatedSubColor,
                maxLines = 1
            )
        }
    }
}
