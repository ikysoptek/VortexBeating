/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.SleepTimerDefaultDurationKey
import com.ikyvortex.vortexmusic.constants.SleepTimerFadeOutDurationKey
import com.ikyvortex.vortexmusic.constants.SleepTimerFadeOutEnabledKey
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import com.ikyvortex.vortexmusic.utils.makeTimeString
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * Modal "Waktu tidur" bergaya gelap membulat dengan dial angka lingkaran besar di tengah
 * yang bisa digeser ke atas/bawah untuk mengatur +/- 5 menit, plus tombol "Batal" & "Atur" (putih solid).
 */
@Composable
fun SleepTimerDialog(
    onDismiss: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current
    val sleepTimer = playerConnection?.service?.sleepTimer
    val haptic = LocalHapticFeedback.current
    val logoTheme = LocalAppLogoTheme.current

    val (defaultMinutes, onDefaultMinutesChange) = rememberPreference(
        SleepTimerDefaultDurationKey,
        defaultValue = 30f
    )
    val (fadeOutEnabled, onFadeOutEnabledChange) = rememberPreference(
        SleepTimerFadeOutEnabledKey,
        defaultValue = true
    )
    val (fadeOutDurationSec, _) = rememberPreference(
        SleepTimerFadeOutDurationKey,
        defaultValue = 30f
    )

    var selectedMinutes by remember(defaultMinutes) {
        val snapped = ((defaultMinutes / 5f).roundToInt() * 5).coerceIn(5, 120)
        mutableIntStateOf(snapped)
    }

    val isTimerActive = sleepTimer?.isActive == true
    val pauseWhenSongEnd = sleepTimer?.pauseWhenSongEnd == true
    val triggerTime = sleepTimer?.triggerTime ?: -1L
    var timeLeftMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isTimerActive, pauseWhenSongEnd, triggerTime) {
        if (isTimerActive && sleepTimer != null) {
            while (isActive && sleepTimer.isActive) {
                timeLeftMs = if (sleepTimer.pauseWhenSongEnd) {
                    val dur = playerConnection.player.duration
                    val pos = playerConnection.player.currentPosition
                    if (dur != C.TIME_UNSET && dur > 0L) (dur - pos).coerceAtLeast(0L) else 0L
                } else {
                    (sleepTimer.triggerTime - System.currentTimeMillis()).coerceAtLeast(0L)
                }
                delay(250L)
            }
        } else {
            timeLeftMs = 0L
        }
    }

    val dialProgress by animateFloatAsState(
        targetValue = (selectedMinutes / 120f).coerceIn(0.04f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "sleepDialProgress"
    )

    fun adjustMinutes(delta: Int) {
        val next = (selectedMinutes + delta).coerceIn(5, 120)
        if (next != selectedMinutes) {
            selectedMinutes = next
            onDefaultMinutesChange(next.toFloat())
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val dialogShape = RoundedCornerShape(30.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 380.dp)
                .clip(dialogShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF151822), Color(0xFF0B0D13))
                    ),
                    dialogShape
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            logoTheme.primaryColor.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = dialogShape
                )
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Waktu tidur",
                    color = Color(0xFFF8FAFC),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = "Geser dial ke atas atau bawah (±5 menit)",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Active Timer Banner (jika timer sedang berjalan)
            AnimatedVisibility(
                visible = isTimerActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(logoTheme.primaryColor.copy(alpha = 0.14f))
                        .border(0.9.dp, logoTheme.primaryColor.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (pauseWhenSongEnd) stringResource(R.string.end_of_song) else makeTimeString(timeLeftMs),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Timer aktif",
                            color = logoTheme.secondaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFE11D48).copy(alpha = 0.22f))
                            .border(0.8.dp, Color(0xFFFB7185).copy(alpha = 0.45f), CircleShape)
                            .clickable {
                                sleepTimer?.clear()
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("sleep_timer_cancel_button")
                    ) {
                        Text(
                            text = "Matikan",
                            color = Color(0xFFFDA4AF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Large Circular Draggable Dial (+/- 5 menit)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Tombol -5 menit
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f), CircleShape)
                        .border(0.9.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { adjustMinutes(-5) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Kurangi 5 menit",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Dial Angka Lingkaran Besar yang Bisa Digeser Atas/Bawah
                var dragAccumY by remember { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .size(184.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0E111A), CircleShape)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { dragAccumY = 0f },
                                onDragEnd = { dragAccumY = 0f },
                                onDragCancel = { dragAccumY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumY += dragAmount
                                    val stepPx = 28f
                                    while (dragAccumY <= -stepPx) {
                                        adjustMinutes(5)
                                        dragAccumY += stepPx
                                    }
                                    while (dragAccumY >= stepPx) {
                                        adjustMinutes(-5)
                                        dragAccumY -= stepPx
                                    }
                                }
                            )
                        }
                        .testTag("sleep_timer_duration_slider"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val strokePx = 6.dp.toPx()
                        val inset = strokePx / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

                        // Track ring
                        drawArc(
                            color = Color.White.copy(alpha = 0.10f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Active progress ring
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    logoTheme.primaryColor,
                                    logoTheme.secondaryColor,
                                    logoTheme.primaryColor
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = dialProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = selectedMinutes.toString(),
                            color = Color.White,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.5).sp
                        )
                        Text(
                            text = "menit",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Tombol +5 menit
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f), CircleShape)
                        .border(0.9.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { adjustMinutes(5) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah 5 menit",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Quick Option: Akhir Lagu + Fade-Out Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.07f), CircleShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable {
                            sleepTimer?.start(
                                minute = -1,
                                fadeOut = fadeOutEnabled,
                                fadeDurationSec = fadeOutDurationSec.roundToInt()
                            )
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("sleep_timer_end_of_song_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.end_of_song),
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Pudar lembut",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = fadeOutEnabled,
                        onCheckedChange = { enabled ->
                            onFadeOutEnabledChange(enabled)
                            sleepTimer?.updateFadeSettings(enabled, fadeOutDurationSec.roundToInt())
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF0A0C10),
                            checkedTrackColor = Color.White
                        ),
                        modifier = Modifier.testTag("sleep_timer_fade_switch")
                    )
                }
            }

            // Tombol "Batal" (kaca gelap) & "Atur" (putih solid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                        .border(0.9.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Batal",
                        color = Color(0xFFE2E8F0),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(Color.White, CircleShape)
                        .clickable {
                            sleepTimer?.start(
                                minute = selectedMinutes,
                                fadeOut = fadeOutEnabled,
                                fadeDurationSec = fadeOutDurationSec.roundToInt()
                            )
                            onDismiss()
                        }
                        .testTag("sleep_timer_start_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Atur",
                        color = Color(0xFF080A0F),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
