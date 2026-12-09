/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.ikyvortex.vortexmusic.streak.LevelGifManager
import com.ikyvortex.vortexmusic.streak.MusicJourneyManager
import kotlinx.coroutines.delay

@Composable
fun LevelEmblemIcon(
    level: Int,
    staticResId: Int,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val lv = level.coerceIn(1, 10)
    val transition = rememberInfiniteTransition(label = "levelEmblemAnim")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (9000 - lv * 420).coerceAtLeast(3800), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "emblemSpin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblemPulse"
    )

    val palette: List<Color> = when (lv) {
        1 -> listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFF475569)) // Perak Minimalis
        2 -> listOf(Color(0xFFCBD5E1), Color(0xFFF1F5F9), Color(0xFF64748B)) // Platinum Halus
        3 -> listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFF0284C7)) // Safir Biru
        4 -> listOf(Color(0xFF34D399), Color(0xFF2DD4BF), Color(0xFF059669)) // Zamrud
        5 -> listOf(Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFF7C3AED)) // Amethyst
        6 -> listOf(Color(0xFF22D3EE), Color(0xFFFBBF24), Color(0xFF0891B2)) // Cyan-Gold
        7 -> listOf(Color(0xFFFB7185), Color(0xFFF59E0B), Color(0xFFBE123C)) // Ruby-Amber
        8 -> listOf(Color(0xFFFBBF24), Color(0xFFF97316), Color(0xFFB45309)) // Astrolab Emas
        9 -> listOf(Color(0xFFE879F9), Color(0xFF38BDF8), Color(0xFFFDE047)) // Prisma Legenda
        else -> listOf(Color(0xFFFDE047), Color(0xFF38BDF8), Color(0xFFF472B6)) // Ikon Musik Aurora
    }

    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.46f
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val center = Offset(cx, cy)

        // Aura cahaya latar belakang (makin kuat sesuai level)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette[0].copy(alpha = (0.14f + lv * 0.025f) * pulse),
                    palette[1].copy(alpha = 0.05f),
                    Color.Transparent
                ),
                center = center,
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = center
        )

        // Cincin luar presisi
        drawCircle(
            brush = Brush.sweepGradient(colors = palette + palette.first(), center = center),
            radius = r * 0.90f,
            center = center,
            style = Stroke(width = (1.6f + lv * 0.16f).dp.toPx())
        )

        // Cincin orbit berputar (level 3+ mendapat orbit ganda & partikel)
        rotate(degrees = spin, pivot = center) {
            drawArc(
                color = palette[0].copy(alpha = 0.85f),
                startAngle = -35f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.74f, cy - r * 0.74f),
                size = Size(r * 1.48f, r * 1.48f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            if (lv >= 3) {
                drawArc(
                    color = palette[1].copy(alpha = 0.85f),
                    startAngle = 145f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 0.74f, cy - r * 0.74f),
                    size = Size(r * 1.48f, r * 1.48f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            val dotCount = (lv / 2).coerceAtLeast(1)
            for (k in 0 until dotCount) {
                val ang = (2.0 * PI * k / dotCount).toFloat()
                val dx = cx + cos(ang) * r * 0.90f
                val dy = cy + sin(ang) * r * 0.90f
                drawCircle(color = Color.White, radius = (2.0f + lv * 0.12f).dp.toPx(), center = Offset(dx, dy))
            }
        }

        // Orbit berlawanan arah untuk level 5+
        if (lv >= 5) {
            rotate(degrees = -spin * 0.75f, pivot = center) {
                val sides = if (lv >= 9) 8 else if (lv >= 7) 6 else 4
                val poly = Path()
                for (s in 0 until sides) {
                    val a = (2.0 * PI * s / sides - PI / 2.0).toFloat()
                    val px = cx + cos(a) * r * 0.62f
                    val py = cy + sin(a) * r * 0.62f
                    if (s == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
                }
                poly.close()
                drawPath(
                    path = poly,
                    brush = Brush.linearGradient(palette),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Inti permata faset di tengah (tanpa sayap)
        val coreR = r * (0.36f + lv * 0.012f)
        val gem = Path().apply {
            moveTo(cx, cy - coreR)
            lineTo(cx + coreR * 0.86f, cy)
            lineTo(cx, cy + coreR)
            lineTo(cx - coreR * 0.86f, cy)
            close()
        }
        drawPath(
            path = gem,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f), palette[0], palette[2]),
                start = Offset(cx - coreR, cy - coreR),
                end = Offset(cx + coreR, cy + coreR)
            )
        )
        drawPath(
            path = gem,
            color = Color.White.copy(alpha = 0.65f),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Immersive Fullscreen Level-Up Celebration.
 * Plays the transition up_*.gif (e.g. up_6-7.gif), and automatically switches to the
 * continuous loop_*.gif (e.g. loop_7.gif) when the transition duration completes.
 * Dismissable by tapping anywhere on the screen.
 */
@Composable
fun LevelUpCelebrationDialog(
    fromLevel: Int,
    toLevel: Int,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val toSpec = MusicJourneyManager.allLevels.getOrElse(toLevel - 1) { MusicJourneyManager.allLevels.last() }

    val upGifFile = remember(fromLevel, toLevel) {
        LevelGifManager.getUpGifFile(context, fromLevel, toLevel)
    }
    val loopGifFile = remember(toLevel) {
        LevelGifManager.getLoopGifFile(context, toLevel, ignoreEnabled = true)
    }

    var isShowingLoop by remember(fromLevel, toLevel) { mutableStateOf(false) }

    LaunchedEffect(fromLevel, toLevel, upGifFile) {
        if (upGifFile != null) {
            val durationMs = LevelGifManager.getGifDurationMs(upGifFile)
            delay(durationMs)
            isShowingLoop = true
        } else {
            isShowingLoop = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF06070A),
                            Color(0xFF0F111A),
                            Color(0xFF06070A)
                        )
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.6f
                        ),
                        radius = size.minDimension * 0.6f,
                        center = center
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "🎉 SELAMAT! ANDA NAIK LEVEL! 🎉",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Level $fromLevel ➔ Level $toLevel",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF67E8F9),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier.size(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isShowingLoop,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(350)) togetherWith fadeOut(animationSpec = tween(200))
                        },
                        label = "levelUpAnimationTransition"
                    ) { showingLoop ->
                        val currentGif = if (showingLoop) loopGifFile else upGifFile
                        if (currentGif != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(currentGif)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = if (showingLoop) "Animasi Loop Level $toLevel" else "Animasi Kenaikan Level",
                                modifier = Modifier.size(240.dp),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Image(
                                painter = painterResource(toSpec.drawableResId),
                                contentDescription = "Level ${toSpec.level}",
                                modifier = Modifier.size(160.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = "Level $toLevel — ${toSpec.title}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = toSpec.subtitle,
                    fontSize = 14.sp,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "Klik di mana saja untuk menutup",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
