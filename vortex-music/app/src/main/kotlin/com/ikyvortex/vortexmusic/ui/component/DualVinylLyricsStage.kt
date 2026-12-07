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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.constants.MiniPlayerSpinArtKey
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import com.ikyvortex.vortexmusic.utils.rememberPreference

/**
 * Layar Lirik dengan efek khusus 2 Piringan Musik / Vinyl melingkar yang separuhnya mengintip
 * dari tepi kiri & kanan layar, berisi cover lagu yang BERPUTAR HALUS terus-menerus saat diputar
 * (berhenti halus tepat di sudut terakhir saat pause, mengikuti toggle "Cover berputar").
 */
@Composable
fun DualVinylLyricsStage(
    artworkModel: Any?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    discDiameter: Dp = 196.dp,
    lyricsContent: @Composable () -> Unit,
) {
    val spinEnabled by rememberPreference(MiniPlayerSpinArtKey, defaultValue = true)
    val logoTheme = LocalAppLogoTheme.current

    var discAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, spinEnabled) {
        if (isPlaying && spinEnabled) {
            var lastTimeNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastTimeNanos != 0L) {
                        val dtSec = (frameNanos - lastTimeNanos) / 1_000_000_000f
                        discAngle = (discAngle + dtSec * 24f) % 360f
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
        // Piringan Vinyl Kiri (separuh mengintip dari tepi kiri layar)
        SpinningVinylDisc(
            artworkModel = artworkModel,
            rotationDegrees = if (spinEnabled) discAngle else 0f,
            accentGlow = logoTheme.primaryColor,
            diameter = discDiameter,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = -halfDisc - 14.dp)
        )

        // Piringan Vinyl Kanan (separuh mengintip dari tepi kanan layar)
        SpinningVinylDisc(
            artworkModel = artworkModel,
            rotationDegrees = if (spinEnabled) (discAngle + 180f) % 360f else 0f,
            accentGlow = logoTheme.secondaryColor,
            diameter = discDiameter,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = halfDisc + 14.dp)
        )

        // Teks lirik tersinkronisasi rapi di tengah di antara kedua piringan
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 56.dp),
            contentAlignment = Alignment.Center
        ) {
            lyricsContent()
        }
    }
}

@Composable
private fun SpinningVinylDisc(
    artworkModel: Any?,
    rotationDegrees: Float,
    accentGlow: Color,
    diameter: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(diameter)
            .clip(CircleShape)
            .background(Color(0xFF0A0B0F), CircleShape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        accentGlow.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Bagian berputar: alur vinyl + cover lagu bulat di tengah
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotationDegrees },
            contentAlignment = Alignment.Center
        ) {
            // Alur piringan hitam (vinyl grooves)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                val grooveRatios = floatArrayOf(0.95f, 0.89f, 0.83f, 0.77f, 0.71f)
                grooveRatios.forEachIndexed { idx, ratio ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 2 == 0) 0.08f else 0.04f),
                        radius = maxR * ratio,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            // Cover album melingkar di tengah piringan
            if (artworkModel != null) {
                AsyncImage(
                    model = artworkModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(diameter * 0.64f)
                        .clip(CircleShape)
                        .border(1.2.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(diameter * 0.64f)
                        .clip(CircleShape)
                        .background(accentGlow.copy(alpha = 0.22f), CircleShape)
                )
            }

            // Lubang tengah piringan (spindle hole)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF08090D), CircleShape)
                    .border(1.4.dp, Color.White.copy(alpha = 0.30f), CircleShape)
            )
        }

        // Kilau cahaya statis diagonal di atas piringan (tidak ikut berputar agar terasa realistis)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.White.copy(alpha = 0.06f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
        }
    }
}
