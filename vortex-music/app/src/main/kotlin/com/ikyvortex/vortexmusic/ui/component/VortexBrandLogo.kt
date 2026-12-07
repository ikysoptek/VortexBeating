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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme

/**
 * Ikon vektor geometris modern minimalis Vortex Music:
 * Pusaran "V" membulat yang tajam dan bersih berpadu dengan gelombang suara resonansi di tengah.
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
        val w = size.width
        val h = size.height
        val strokeWidth = (w * 0.135f).coerceAtLeast(2.dp.toPx())
        val waveStroke = (w * 0.085f).coerceAtLeast(1.5.dp.toPx())

        val mainBrush = Brush.linearGradient(
            colors = listOf(animatedPrimary, animatedSecondary),
            start = Offset(w * 0.12f, h * 0.12f),
            end = Offset(w * 0.88f, h * 0.88f)
        )

        val secondaryBrush = Brush.linearGradient(
            colors = listOf(animatedSecondary.copy(alpha = 0.92f), animatedPrimary.copy(alpha = 0.72f)),
            start = Offset(w * 0.85f, h * 0.15f),
            end = Offset(w * 0.25f, h * 0.85f)
        )

        // Sayap kiri pusaran V (melengkung dinamis ke titik bawah)
        val leftBlade = Path().apply {
            moveTo(w * 0.16f, h * 0.24f)
            cubicTo(
                w * 0.24f, h * 0.24f,
                w * 0.34f, h * 0.56f,
                w * 0.50f, h * 0.82f
            )
        }
        drawPath(
            path = leftBlade,
            brush = mainBrush,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Sayap kanan pusaran V (menyapu naik dengan lekuk lembut)
        val rightBlade = Path().apply {
            moveTo(w * 0.50f, h * 0.82f)
            cubicTo(
                w * 0.65f, h * 0.56f,
                w * 0.74f, h * 0.26f,
                w * 0.85f, h * 0.20f
            )
        }
        drawPath(
            path = rightBlade,
            brush = secondaryBrush,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Gelombang suara akustik (3 batang/busur resonansi di rongga atas V)
        val centerX = w * 0.50f
        drawLine(
            brush = mainBrush,
            start = Offset(centerX, h * 0.22f),
            end = Offset(centerX, h * 0.50f),
            strokeWidth = waveStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = animatedSecondary.copy(alpha = 0.82f),
            start = Offset(centerX - w * 0.115f, h * 0.29f),
            end = Offset(centerX - w * 0.115f, h * 0.44f),
            strokeWidth = waveStroke * 0.88f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = animatedPrimary.copy(alpha = 0.82f),
            start = Offset(centerX + w * 0.115f, h * 0.27f),
            end = Offset(centerX + w * 0.115f, h * 0.43f),
            strokeWidth = waveStroke * 0.88f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Bingkai kotak kaca membulat tipis (rounded square glass) untuk logo Vortex Music.
 */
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
                    colors = if (isDarkSurface) {
                        listOf(
                            Color(0xFF181D26).copy(alpha = 0.86f),
                            Color(0xFF0C0F15).copy(alpha = 0.92f)
                        )
                    } else {
                        listOf(
                            Color(0xFF141821).copy(alpha = 0.92f),
                            Color(0xFF0B0E14).copy(alpha = 0.96f)
                        )
                    }
                )
            )
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedGlow.copy(alpha = 0.24f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        animatedPrimary.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        VortexLogoMark(
            logoTheme = logoTheme,
            modifier = Modifier.size(badgeSize * 0.62f)
        )
    }
}

/**
 * Branding pojok kiri atas Top Bar & Header Popover:
 * Kotak kaca rounded 12.dp + ikon vektor Vortex + teks "VORTEX" & "Music".
 */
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
                    letterSpacing = 2.2.sp,
                    lineHeight = 16.sp
                ),
                color = titleColor,
                maxLines = 1
            )
            Text(
                text = "Music",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    lineHeight = 12.sp
                ),
                color = animatedSubColor,
                maxLines = 1
            )
        }
    }
}
