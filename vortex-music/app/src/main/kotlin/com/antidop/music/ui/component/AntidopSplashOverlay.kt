package com.antidop.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antidop.music.auth.AntidopAuthSfx
import com.antidop.music.ui.theme.AppLogoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AntidopSplashOverlay(
    logoTheme: AppLogoTheme,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val drawProgress = remember { Animatable(0f) }
    val sonar1 = remember { Animatable(0f) }
    val sonar2 = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val barProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        AntidopAuthSfx.playSplash()
        launch {
            drawProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
        launch {
            sonar1.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
        }
        launch {
            delay(320)
            sonar2.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
        }
        launch {
            delay(380)
            textAlpha.animateTo(1f, tween(520))
        }
        launch {
            barProgress.animateTo(1f, tween(1550, easing = LinearEasing))
        }
        delay(1750)
        launch { exitScale.animateTo(1.08f, tween(340, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(340))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .scale(exitScale.value)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0D1D33), Color(0xFF05070D)),
                    radius = 1050f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(168.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val baseR = size.minDimension * 0.34f

                    // 2 Cincin Sonar Memancar
                    if (sonar1.value > 0f) {
                        drawCircle(
                            color = Color(0xFF38BDF8).copy(alpha = (1f - sonar1.value) * 0.55f),
                            radius = baseR * (0.75f + sonar1.value * 1.15f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.5f)
                        )
                    }
                    if (sonar2.value > 0f) {
                        drawCircle(
                            color = Color(0xFF818CF8).copy(alpha = (1f - sonar2.value) * 0.45f),
                            radius = baseR * (0.75f + sonar2.value * 1.15f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5f)
                        )
                    }

                    // Cahaya neon lembut di belakang emblem
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.28f * drawProgress.value),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = baseR * 1.4f
                        ),
                        radius = baseR * 1.4f,
                        center = Offset(cx, cy)
                    )

                    // Cincin luar tergambar (sweep arc)
                    drawArc(
                        brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8))),
                        startAngle = -90f,
                        sweepAngle = 360f * drawProgress.value,
                        useCenter = false,
                        topLeft = Offset(cx - baseR, cy - baseR),
                        size = Size(baseR * 2f, baseR * 2f),
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )

                    // Path Monogram Huruf "A" tergambar bertahap
                    val fullA = Path().apply {
                        moveTo(cx, cy - baseR * 0.62f)
                        lineTo(cx + baseR * 0.54f, cy + baseR * 0.54f)
                        lineTo(cx + baseR * 0.28f, cy + baseR * 0.54f)
                        lineTo(cx, cy - baseR * 0.08f)
                        lineTo(cx - baseR * 0.28f, cy + baseR * 0.54f)
                        lineTo(cx - baseR * 0.54f, cy + baseR * 0.54f)
                        close()
                    }
                    val partialA = Path()
                    val pm = PathMeasure()
                    pm.setPath(fullA, false)
                    pm.getSegment(0f, pm.length * drawProgress.value, partialA, true)

                    if (drawProgress.value > 0.65f) {
                        val fillAlpha = ((drawProgress.value - 0.65f) / 0.35f).coerceIn(0f, 1f)
                        drawPath(fullA, Color(0xFF38BDF8).copy(alpha = 0.16f * fillAlpha))
                    }
                    drawPath(
                        path = partialA,
                        color = Color.White,
                        style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Garis palang cyan di tengah huruf A
                    if (drawProgress.value > 0.5f) {
                        val barA = ((drawProgress.value - 0.5f) / 0.5f).coerceIn(0f, 1f)
                        val w = baseR * 0.44f * barA
                        drawRoundRect(
                            color = Color(0xFF38BDF8),
                            topLeft = Offset(cx - w / 2f, cy + baseR * 0.16f),
                            size = Size(w, 8f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "ANTIDOP",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 7.sp,
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "M U S I K",
                color = Color(0xFF38BDF8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
                modifier = Modifier.alpha(textAlpha.value)
            )

            Spacer(Modifier.height(26.dp))

            // Progress bar neon tipis
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .width((148f * barProgress.value).dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8))))
                )
            }
        }
    }
}
