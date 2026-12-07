/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.constants.MiniPlayerSpinArtKey
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import com.ikyvortex.vortexmusic.utils.rememberPreference

@Composable
fun DualVinylLyricsStage(
    artworkModel: Any?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    discDiameter: Dp = 188.dp,
    lyricsContent: @Composable () -> Unit,
) {
    val spinEnabled by rememberPreference(MiniPlayerSpinArtKey, defaultValue = true)
    val logoTheme = LocalAppLogoTheme.current

    var discAngle by remember { mutableFloatStateOf(0f) }
    var orbitAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, spinEnabled) {
        if (isPlaying && spinEnabled) {
            var lastTimeNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastTimeNanos != 0L) {
                        val dtSec = (frameNanos - lastTimeNanos) / 1_000_000_000f
                        discAngle = (discAngle + dtSec * 22f) % 360f
                        orbitAngle = (orbitAngle + dtSec * 48f) % 360f
                    }
                    lastTimeNanos = frameNanos
                }
            }
        }
    }

    val halfDisc = discDiameter / 2f

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        // Piringan CD Kiri (full cover + ring cahaya mengitari piringan)
        SpinningCdDisc(
            artworkModel = artworkModel,
            rotationDegrees = if (spinEnabled) discAngle else 0f,
            orbitDegrees = if (spinEnabled) orbitAngle else 0f,
            accentGlow = logoTheme.primaryColor,
            diameter = discDiameter,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = -halfDisc - 20.dp)
        )

        // Piringan CD Kanan (simetris persis)
        SpinningCdDisc(
            artworkModel = artworkModel,
            rotationDegrees = if (spinEnabled) (discAngle + 180f) % 360f else 0f,
            orbitDegrees = if (spinEnabled) (360f - orbitAngle) % 360f else 0f,
            accentGlow = logoTheme.secondaryColor,
            diameter = discDiameter,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = halfDisc + 20.dp)
        )

        // Area lirik tepat di tengah-tengah antara 2 piringan
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 66.dp),
            contentAlignment = Alignment.Center
        ) {
            lyricsContent()
        }
    }
}

@Composable
private fun SpinningCdDisc(
    artworkModel: Any?,
    rotationDegrees: Float,
    orbitDegrees: Float,
    accentGlow: Color,
    diameter: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(diameter + 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Ring animasi cahaya yang mengitari piringan
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.dp.toPx()
            val pad = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = 1.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.55f),
                        accentGlow.copy(alpha = 0.75f),
                        Color.Transparent
                    )
                ),
                startAngle = orbitDegrees,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        // Piringan CD Full-Cover berputar
        Box(
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape)
                .background(Color(0xFF0D0F14), CircleShape)
                .border(1.2.dp, Color.White.copy(alpha = 0.28f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = rotationDegrees },
                contentAlignment = Alignment.Center
            ) {
                if (artworkModel != null) {
                    AsyncImage(
                        model = artworkModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                // Cincin transparan tengah CD + lubang spindle
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF08090D), CircleShape)
                            .border(1.2.dp, Color.White.copy(alpha = 0.40f), CircleShape)
                    )
                }
            }
        }
    }
}
