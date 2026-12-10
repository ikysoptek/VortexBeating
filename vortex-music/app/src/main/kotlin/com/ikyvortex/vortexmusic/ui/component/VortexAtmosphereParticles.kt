package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarNode(
    val xRatio: Float,
    val yRatio: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float
)

private data class MeteorNode(
    var xRatio: Float,
    var yRatio: Float,
    val speedX: Float,
    val speedY: Float,
    val length: Float,
    val alpha: Float,
    var delaySec: Float
)

private data class SakuraPetal(
    var xRatio: Float,
    var yRatio: Float,
    val size: Float,
    val fallSpeed: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    var angle: Float,
    val rotSpeed: Float,
    val alpha: Float
)

@Composable
fun VortexAtmosphereParticles(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier,
) {
    var frameTimeSec by remember { mutableLongStateOf(0L) }
    val stars = remember {
        List(22) {
            StarNode(
                xRatio = Random.nextFloat(),
                yRatio = Random.nextFloat() * 0.75f,
                radius = 1.0f + Random.nextFloat() * 1.6f,
                phase = Random.nextFloat() * 6.28f,
                speed = 0.8f + Random.nextFloat() * 1.4f
            )
        }
    }
    val meteors = remember {
        List(3) { idx ->
            MeteorNode(
                xRatio = 0.2f + Random.nextFloat() * 0.8f,
                yRatio = -0.1f - idx * 0.25f,
                speedX = -0.22f - Random.nextFloat() * 0.12f,
                speedY = 0.28f + Random.nextFloat() * 0.14f,
                length = 80f + Random.nextFloat() * 70f,
                alpha = 0.45f + Random.nextFloat() * 0.35f,
                delaySec = idx * 2.4f
            )
        }
    }
    val petals = remember {
        List(14) {
            SakuraPetal(
                xRatio = Random.nextFloat(),
                yRatio = Random.nextFloat(),
                size = 7f + Random.nextFloat() * 6f,
                fallSpeed = 0.035f + Random.nextFloat() * 0.03f,
                swayAmp = 0.02f + Random.nextFloat() * 0.025f,
                swayFreq = 1.2f + Random.nextFloat() * 1.0f,
                angle = Random.nextFloat() * 360f,
                rotSpeed = (Random.nextFloat() - 0.5f) * 45f,
                alpha = 0.35f + Random.nextFloat() * 0.35f
            )
        }
    }
    val petalPath = remember { Path() }

    LaunchedEffect(isDarkTheme) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                lastNanos = nanos
                frameTimeSec = nanos / 1_000_000L

                if (isDarkTheme) {
                    meteors.forEach { m ->
                        if (m.delaySec > 0f) {
                            m.delaySec -= dt
                        } else {
                            m.xRatio += m.speedX * dt
                            m.yRatio += m.speedY * dt
                            if (m.yRatio > 1.15f || m.xRatio < -0.2f) {
                                m.xRatio = 0.35f + Random.nextFloat() * 0.75f
                                m.yRatio = -0.1f
                                m.delaySec = 2.0f + Random.nextFloat() * 4.0f
                            }
                        }
                    }
                } else {
                    petals.forEach { p ->
                        p.yRatio += p.fallSpeed * dt
                        p.angle = (p.angle + p.rotSpeed * dt) % 360f
                        if (p.yRatio > 1.08f) {
                            p.yRatio = -0.08f
                            p.xRatio = Random.nextFloat()
                        }
                    }
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = frameTimeSec / 1000f
        val w = size.width
        val h = size.height

        if (isDarkTheme) {
            // Twinkling stars
            stars.forEach { s ->
                val twinkle = 0.25f + 0.55f * ((sin(t * s.speed + s.phase) + 1f) * 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = twinkle * 0.55f),
                    radius = s.radius,
                    center = Offset(s.xRatio * w, s.yRatio * h)
                )
            }
            // Falling meteorites with smooth gradient tail
            meteors.forEach { m ->
                if (m.delaySec <= 0f) {
                    val head = Offset(m.xRatio * w, m.yRatio * h)
                    val tail = Offset(head.x + m.length * 0.72f, head.y - m.length * 0.92f)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = m.alpha),
                                Color(0xFF93C5FD).copy(alpha = m.alpha * 0.35f),
                                Color.Transparent
                            ),
                            start = head,
                            end = tail
                        ),
                        start = head,
                        end = tail,
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = m.alpha),
                        radius = 2.2f,
                        center = head
                    )
                }
            }
        } else {
            // Soft warm sunlight motes + custom vector sakura petals
            petals.forEach { p ->
                val swayX = sin(t * p.swayFreq + p.yRatio * 6f) * p.swayAmp
                val cx = ((p.xRatio + swayX) * w).coerceIn(-30f, w + 30f)
                val cy = p.yRatio * h
                val sz = p.size

                rotate(degrees = p.angle, pivot = Offset(cx, cy)) {
                    petalPath.reset()
                    petalPath.moveTo(cx, cy - sz)
                    petalPath.cubicTo(
                        cx + sz * 0.85f, cy - sz * 0.4f,
                        cx + sz * 0.75f, cy + sz * 0.65f,
                        cx, cy + sz * 0.9f
                    )
                    petalPath.cubicTo(
                        cx - sz * 0.75f, cy + sz * 0.65f,
                        cx - sz * 0.85f, cy - sz * 0.4f,
                        cx, cy - sz
                    )
                    petalPath.close()
                    drawPath(
                        path = petalPath,
                        color = Color(0xFFF9A8D4).copy(alpha = p.alpha)
                    )
                }
            }
        }
    }
}
