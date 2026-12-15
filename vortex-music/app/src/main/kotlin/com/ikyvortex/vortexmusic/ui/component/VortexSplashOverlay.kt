package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ikyvortex.vortexmusic.auth.VortexAuthSfx
import com.ikyvortex.vortexmusic.ui.theme.AppLogoTheme
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VortexSplashOverlay(
    onFinished: () -> Unit,
    logoTheme: AppLogoTheme = LocalAppLogoTheme.current,
    modifier: Modifier = Modifier,
) {
    val easeOutExpo = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val drawProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(18f) }
    val progressBar = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "sonarPulse")
    val sonar1 by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = easeOutExpo),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonar1"
    )
    val sonar2 by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, delayMillis = 600, easing = easeOutExpo),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonar2"
    )

    LaunchedEffect(Unit) {
        VortexAuthSfx.playSplash()
        launch { drawProgress.animateTo(1f, tween(1100, easing = easeOutExpo)) }
        launch { progressBar.animateTo(1f, tween(2100, easing = FastOutSlowInEasing)) }
        delay(420L)
        launch { textAlpha.animateTo(1f, tween(550, easing = easeOutExpo)) }
        launch { textOffsetY.animateTo(0f, tween(550, easing = easeOutExpo)) }
        delay(1750L)
        exitAlpha.animateTo(0f, tween(380, easing = easeOutExpo))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0D1D33), Color(0xFF05070D))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.34f
                    val a1 = (1f - (sonar1 - 0.55f) / 1.2f).coerceIn(0f, 0.75f)
                    val a2 = (1f - (sonar2 - 0.55f) / 1.2f).coerceIn(0f, 0.75f)
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = a1),
                        radius = baseR * sonar1,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF818CF8).copy(alpha = a2),
                        radius = baseR * sonar2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    val ratios = floatArrayOf(0.36f, 0.62f, 0.90f, 0.62f, 0.36f)
                    val barW = 7.dp.toPx()
                    val gap = 4.5.dp.toPx()
                    val totalW = barW * 5f + gap * 4f
                    val startX = center.x - totalW / 2f
                    val maxH = 54.dp.toPx()
                    val brush = Brush.linearGradient(
                        listOf(Color(0xFF38BDF8), Color(0xFFA78BFA))
                    )
                    rotate(degrees = -14f, pivot = center) {
                        ratios.forEachIndexed { i, r ->
                            val segProg = ((drawProgress.value * 1.4f) - i * 0.08f).coerceIn(0f, 1f)
                            val h = maxH * r * segProg
                            if (h > 1f) {
                                drawRoundRect(
                                    brush = brush,
                                    topLeft = Offset(startX + i * (barW + gap), center.y - h / 2f),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                }
            ) {
                Text(
                    text = "VORTEX",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 7.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "M U S I C",
                    color = Color(0xFF38BDF8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 5.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .width(156.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressBar.value)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8)))
                        )
                )
            }
        }
    }
}
