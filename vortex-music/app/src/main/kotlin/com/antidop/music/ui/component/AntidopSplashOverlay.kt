package com.antidop.music.ui.component

import androidx.compose.ui.draw.clip
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box as LayoutBox
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antidop.music.R
import com.antidop.music.ui.theme.AppLogoTheme
import com.antidop.music.ui.theme.LocalAppLogoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Putar backsound pembuka sekali; lewati bila audio lain sedang aktif; auto-release. */
private fun playIntroSound(context: Context): MediaPlayer? {
    return try {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (am.isMusicActive) return null
        val mp = MediaPlayer.create(
            context,
            R.raw.antidop_intro_swell,
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
            am.generateAudioSessionId()
        ) ?: return null
        mp.setVolume(0.6f, 0.6f)
        mp.setOnCompletionListener { it.release() }
        mp.setOnErrorListener { player, _, _ -> player.release(); true }
        mp.start()
        mp
    } catch (_: Exception) {
        null
    }
}

@Composable
fun AntidopSplashOverlay(
    onFinished: () -> Unit,
    logoTheme: AppLogoTheme = LocalAppLogoTheme.current,
    modifier: Modifier = Modifier,
) {
    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.78f) }
    val spin = remember { Animatable(-200f) }
    val glow = remember { Animatable(0f) }
    val sweep = remember { Animatable(-0.4f) }
    val ring = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(14f) }
    val exit = remember { Animatable(0f) }

    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            try { player?.release() } catch (_: Exception) {}
            player = null
        }
    }

    LaunchedEffect(Unit) {
        launch {
            val mp = withContext(Dispatchers.IO) { playIntroSound(context) }
            player = mp
        }
        launch { logoAlpha.animateTo(1f, tween(520, easing = easeOutExpo)) }
        launch { logoScale.animateTo(1f, tween(900, easing = easeOutExpo)) }
        launch { spin.animateTo(360f, tween(1500, easing = easeOutExpo)) }
        launch { glow.animateTo(1f, tween(900, easing = easeOutExpo)) }
        launch { ring.animateTo(1f, tween(1100, easing = easeOutExpo)) }
        launch {
            delay(380L)
            sweep.animateTo(1.4f, tween(900, easing = easeOutExpo))
        }
        delay(300L)
        launch { textAlpha.animateTo(1f, tween(520, easing = easeOutExpo)) }
        launch { textOffsetY.animateTo(0f, tween(560, easing = easeOutExpo)) }

        delay(1250L)
        // Transisi masuk ke Beranda: logo sedikit membesar lalu memudar
        exit.animateTo(1f, tween(380, easing = easeOutExpo))
        onFinished()
    }

    LayoutBox(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .background(Color(0xFF050507)),
        contentAlignment = Alignment.Center
    ) {
        // Latar atmosferik: glow cyan halus + cincin gelombang
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f - 20.dp.toPx())
            val g = glow.value
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6FE7FF).copy(alpha = 0.20f * g), Color(0xFF8E7CFF).copy(alpha = 0.07f * g), Color.Transparent),
                    center = c,
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = c
            )
            val r = ring.value
            if (r > 0f && r < 1f) {
                drawCircle(
                    color = Color(0xFF9BEFFF).copy(alpha = (1f - r) * 0.35f),
                    radius = 40.dp.toPx() + r * size.minDimension * 0.5f,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                val e = exit.value
                scaleX = 1f + 0.10f * e
                scaleY = 1f + 0.10f * e
            }
        ) {
            LayoutBox(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(168.dp)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.antidop.music.R.drawable.antidop_emblem),
                    contentDescription = "Antidop Musik",
                    modifier = Modifier.fillMaxSize()
                )
                // Kilau kaca: pita cahaya diagonal, dipotong mengikuti bentuk lingkaran logo
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(androidx.compose.foundation.shape.CircleShape)
                ) {
                    val x = size.width * sweep.value
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color(0xFFBFF6FF).copy(alpha = 0.30f), Color.Transparent),
                            start = Offset(x - size.width * 0.25f, 0f),
                            end = Offset(x + size.width * 0.25f, size.height)
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Text(
                    text = "ANTIDOP",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 7.sp
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "MUSIK",
                    color = Color.White.copy(alpha = 0.50f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 5.sp
                )
            }
        }
    }
}
