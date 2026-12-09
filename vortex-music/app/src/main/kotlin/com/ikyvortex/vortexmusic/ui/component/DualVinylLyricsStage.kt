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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.constants.MiniPlayerSpinArtKey
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DualVinylLyricsStage(
    artworkModel: Any?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    discDiameter: Dp = 176.dp,
    lyricsContent: @Composable () -> Unit,
) {
    val spinEnabled by rememberPreference(MiniPlayerSpinArtKey, defaultValue = true)

    var discAngle by remember { mutableFloatStateOf(0f) }
    var pulsePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, spinEnabled) {
        if (isPlaying && spinEnabled) {
            var lastTimeNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastTimeNanos != 0L) {
                        val dtSec = (frameNanos - lastTimeNanos) / 1_000_000_000f
                        discAngle = (discAngle + dtSec * 20f) % 360f
                        pulsePhase = (pulsePhase + dtSec * 5.2f) % (2f * PI.toFloat())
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
        // Piringan CD Kiri + Ring Equalizer Radial
        SpinningCdWithSpectrum(
            artworkModel = artworkModel,
            rotationDegrees = if (spinEnabled) discAngle else 0f,
            pulsePhase = pulsePhase,
            isPlaying = isPlaying,
            diameter = discDiameter,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = -halfDisc - 36.dp)
        )

        // Piringan CD Kanan + Ring Equalizer Radial (Simetris)
        SpinningCdWithSpectrum(
            artworkModel = artworkModel,
            rotationDegrees = if (spinEnabled) (discAngle + 180f) % 360f else 0f,
            pulsePhase = pulsePhase + 1.4f,
            isPlaying = isPlaying,
            diameter = discDiameter,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = halfDisc + 36.dp)
        )

        // Teks lirik terkunci pas di tengah-tengah antara 2 piringan (anti-nabrak)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 72.dp),
            contentAlignment = Alignment.Center
        ) {
            lyricsContent()
        }
    }
}

@Composable
private fun SpinningCdWithSpectrum(
    artworkModel: Any?,
    rotationDegrees: Float,
    pulsePhase: Float,
    isPlaying: Boolean,
    diameter: Dp,
    modifier: Modifier = Modifier,
) {
    val totalSize = diameter + 44.dp
    Box(
        modifier = modifier.size(totalSize),
        contentAlignment = Alignment.Center
    ) {
        // Ring Equalizer / Spectrum garis radial mengitari piringan CD (persis referensi)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseRadius = (diameter.toPx() / 2f) + 4.dp.toPx()
            val barCount = 72
            val strokeW = 1.6.dp.toPx()
            for (i in 0 until barCount) {
                val angleRad = (i * (360f / barCount)) * (PI.toFloat() / 180f)
                val wave1 = sin(pulsePhase + i * 0.45f)
                val wave2 = cos(pulsePhase * 1.3f - i * 0.25f)
                val amp = if (isPlaying) {
                    (0.35f + 0.65f * ((wave1 * wave2 + 1f) * 0.5f))
                } else {
                    0.22f
                }
                val barLen = (4.dp.toPx() + 14.dp.toPx() * amp)
                val startX = cx + cos(angleRad) * baseRadius
                val startY = cy + sin(angleRad) * baseRadius
                val endX = cx + cos(angleRad) * (baseRadius + barLen)
                val endY = cy + sin(angleRad) * (baseRadius + barLen)
                drawLine(
                    color = Color.White.copy(alpha = if (isPlaying) 0.45f + 0.35f * amp else 0.22f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }

        // Piringan CD Full-Cover berputar
        Box(
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape)
                .background(Color(0xFF0D0F14), CircleShape)
                .border(1.2.dp, Color.White.copy(alpha = 0.32f), CircleShape),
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
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.40f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF08090D), CircleShape)
                            .border(1.2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                }
            }
        }
    }
}
