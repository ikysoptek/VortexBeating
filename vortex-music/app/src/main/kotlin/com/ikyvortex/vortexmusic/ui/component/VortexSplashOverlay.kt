/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash / Opening Animation Overlay saat aplikasi dibuka:
 * - Latar hitam pekat (#08080A) dengan kilau cahaya diagonal tipis
 * - Ikon logo vektor baru Vortex Music di dalam kotak kaca membulat
 * - Teks "VORTEX" (bold, letter-spacing elegan) & subteks "Music"
 * - Animasi spring scale + fade-in berurutan lalu transisi mulus ke Beranda
 */
@Composable
fun VortexSplashOverlay(
    onFinished: () -> Unit,
    logoTheme: AppLogoTheme = LocalAppLogoTheme.current,
    modifier: Modifier = Modifier,
) {
    val logoScale = remember { Animatable(0.66f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(18f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val subtitleOffsetY = remember { Animatable(14f) }
    val sheenProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    val splashContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        launch {
            try {
                val mp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    android.media.MediaPlayer.create(splashContext, com.ikyvortex.vortexmusic.R.raw.vortex_splash_sound)
                }
                delay(120L)
                mp?.setOnCompletionListener { it.release() }
                mp?.start()
            } catch (_: Exception) {}
        }
        // 1. Kilau diagonal tipis menyapu latar belakang secara halus
        launch {
            sheenProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }

        // 2. Logo masuk dengan spring scale + fade-in
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 360, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.64f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // 3. Teks "VORTEX" muncul berurutan
        delay(210L)
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 380, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        }
        launch {
            titleOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f)
            )
        }

        // 4. Subteks "Music" muncul berurutan
        delay(160L)
        launch {
            subtitleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 340, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
        }
        launch {
            subtitleOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
            )
        }

        // 5. Tahan sejenak lalu transisi mulus keluar ke Beranda
        delay(680L)
        val fadeJob = launch {
            exitAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 360, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
        val scaleJob = launch {
            exitScale.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 360, easing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
        fadeJob.join()
        scaleJob.join()
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(Color(0xFF08080A)),
        contentAlignment = Alignment.Center
    ) {
        // Kilau cahaya diagonal tipis + ambient glow lembut
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p = sheenProgress.value

            // Ambient soft radial glow di belakang logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        logoTheme.glowColor.copy(alpha = 0.16f * logoAlpha.value),
                        logoTheme.primaryColor.copy(alpha = 0.05f * logoAlpha.value),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.46f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.5f, h * 0.46f)
            )

            // Berkas cahaya diagonal tipis #1 (utama)
            val sweepOffset = (p - 0.35f) * (w * 0.9f)
            val beamWidth = w * 0.22f
            val diagonalPath = Path().apply {
                moveTo(w * 0.18f + sweepOffset, 0f)
                lineTo(w * 0.18f + beamWidth + sweepOffset, 0f)
                lineTo(-w * 0.12f + beamWidth + sweepOffset, h)
                lineTo(-w * 0.12f + sweepOffset, h)
                close()
            }
            drawPath(
                path = diagonalPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.055f),
                        logoTheme.primaryColor.copy(alpha = 0.065f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.1f + sweepOffset, h * 0.2f),
                    end = Offset(w * 0.38f + sweepOffset, h * 0.6f)
                )
            )

            // Garis kilau diagonal sangat tipis (specular hairline)
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f),
                        logoTheme.secondaryColor.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.72f, 0f),
                    end = Offset(w * 0.16f, h)
                ),
                start = Offset(w * 0.72f, 0f),
                end = Offset(w * 0.16f, h),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        // Konten tengah: kotak kaca logo + "VORTEX" + "Music"
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VortexGlassLogoBadge(
                logoTheme = logoTheme,
                badgeSize = 92.dp,
                cornerRadius = 26.dp,
                isDarkSurface = true,
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "VORTEX",
                color = Color(0xFFF8FAFC),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 7.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Music",
                color = logoTheme.secondaryColor.copy(alpha = 0.88f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 4.5.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitleAlpha.value
                    translationY = subtitleOffsetY.value
                }
            )
        }
    }
}
