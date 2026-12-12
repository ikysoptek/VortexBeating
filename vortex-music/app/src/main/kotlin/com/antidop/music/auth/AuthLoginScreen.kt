/**
 * Antidop Musik Project (C) 2026
 */

package com.antidop.music.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class MascotState { IDLE, WATCHING, HIDING, THINKING, HAPPY, SAD }

@Composable
fun AuthLoginScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var idFocused by remember { mutableStateOf(false) }
    var pwFocused by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf<MascotState?>(null) } // HAPPY / SAD sementara
    var message by remember { mutableStateOf<String?>(null) }
    val shake = remember { Animatable(0f) }

    val mascotState = when {
        loading -> MascotState.THINKING
        outcome != null -> outcome!!
        pwFocused -> MascotState.HIDING
        idFocused -> MascotState.WATCHING
        else -> MascotState.IDLE
    }
    val gaze = if (identifier.isEmpty()) 0f else ((identifier.length / 18f).coerceIn(0f, 1f) * 2f - 1f)

    fun submit() {
        if (loading) return
        loading = true
        outcome = null
        message = null
        scope.launch {
            val started = System.currentTimeMillis()
            val result = AntidopAuthManager.authenticate(context, identifier, password)
            // Biar animasi "berpikir" sempat terlihat
            val wait = 900L - (System.currentTimeMillis() - started)
            if (wait > 0) delay(wait)
            loading = false
            when (result) {
                is AuthResult.Success -> {
                    outcome = MascotState.HAPPY
                    message = if (result.registered) "Akun dibuat! Selamat datang, ${result.name} 🎉"
                    else "Selamat datang kembali, ${result.name}! 🎉"
                    delay(1900)
                    navController.popBackStack()
                }
                is AuthResult.Failure -> {
                    outcome = MascotState.SAD
                    message = result.message
                    repeat(3) {
                        shake.animateTo(16f, tween(45))
                        shake.animateTo(-16f, tween(45))
                    }
                    shake.animateTo(0f, spring(Spring.DampingRatioMediumBouncy))
                    delay(1800)
                    if (outcome == MascotState.SAD) outcome = null
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali") }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LoginMascot(state = mascotState, gaze = gaze, peek = showPassword, modifier = Modifier.size(220.dp))
            Spacer(Modifier.height(8.dp))
            Text("Masuk ke Antidop Musik", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Belum punya akun? Isi saja, otomatis terdaftar.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
            )

            Column(Modifier.offset { IntOffset(shake.value.toInt(), 0) }) {
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it; if (outcome == MascotState.SAD) outcome = null },
                    label = { Text("Nama / Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { idFocused = it.isFocused },
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; if (outcome == MascotState.SAD) outcome = null },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Lihat password",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { pwFocused = it.isFocused },
                )
            }

            message?.let {
                Text(
                    it,
                    color = if (outcome == MascotState.HAPPY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { submit() },
                enabled = !loading && identifier.isNotBlank() && password.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(if (loading) "Memeriksa…" else "Masuk / Daftar", fontWeight = FontWeight.Bold) }
        }
    }
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

@Composable
fun LoginMascot(state: MascotState, gaze: Float, peek: Boolean, modifier: Modifier = Modifier) {
    val body = MaterialTheme.colorScheme.primaryContainer
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    val accent = MaterialTheme.colorScheme.primary

    val gazeAnim by animateFloatAsState(gaze, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium), label = "gaze")
    val handsUp by animateFloatAsState(
        if (state == MascotState.HIDING) 1f else 0f,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "hands",
    )
    val peekAnim by animateFloatAsState(
        if (peek && state == MascotState.HIDING) 1f else 0f,
        spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium), label = "peek",
    )
    val jump = remember { Animatable(0f) }
    val clock = remember { mutableFloatStateOf(0f) }
    val happyStart = remember { mutableFloatStateOf(-1f) }

    LaunchedEffect(Unit) {
        while (isActive) {
            androidx.compose.runtime.withFrameNanos { clock.floatValue = it / 1_000_000_000f }
        }
    }
    LaunchedEffect(state) {
        if (state == MascotState.HAPPY) {
            happyStart.floatValue = clock.floatValue
            repeat(3) {
                jump.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                jump.animateTo(0f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium))
            }
        } else {
            happyStart.floatValue = -1f
            jump.snapTo(0f)
        }
    }

    Canvas(modifier) {
        val t = clock.floatValue
        val w = size.width
        val r = w * 0.30f
        val cx = w / 2f
        val cy = size.height * 0.56f - jump.value * r * 0.55f
        val tilt = if (state == MascotState.THINKING) sin(t * 2f) * 4f else 0f

        // Konfeti (di belakang tubuh)
        if (happyStart.floatValue >= 0f) drawConfetti(t - happyStart.floatValue, w, size.height, accent)

        rotate(tilt, Offset(cx, cy)) {
            // bayangan
            drawOval(Color.Black.copy(alpha = 0.12f), Offset(cx - r * 0.8f, size.height * 0.56f + r * 0.95f), Size(r * 1.6f, r * 0.22f))
            // telinga
            drawCircle(body, r * 0.26f, Offset(cx - r * 0.72f, cy - r * 0.78f))
            drawCircle(body, r * 0.26f, Offset(cx + r * 0.72f, cy - r * 0.78f))
            drawCircle(ink.copy(alpha = 0.18f), r * 0.14f, Offset(cx - r * 0.72f, cy - r * 0.78f))
            drawCircle(ink.copy(alpha = 0.18f), r * 0.14f, Offset(cx + r * 0.72f, cy - r * 0.78f))
            // tubuh
            drawCircle(body, r, Offset(cx, cy))
            // pipi
            drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.55f), r * 0.14f, Offset(cx - r * 0.66f, cy + r * 0.28f))
            drawCircle(Color(0xFFFF8FA3).copy(alpha = 0.55f), r * 0.14f, Offset(cx + r * 0.66f, cy + r * 0.28f))

            val eyeY = cy - r * 0.12f
            val eyeDx = r * 0.38f
            val blink = (t % 4.2f) < 0.12f && state != MascotState.HAPPY && state != MascotState.SAD
            for (side in listOf(-1f, 1f)) {
                val ex = cx + side * eyeDx
                when {
                    state == MascotState.HAPPY -> {
                        // mata ^ ^
                        drawArc(ink, 200f, 140f, false, Offset(ex - r * 0.16f, eyeY - r * 0.08f), Size(r * 0.32f, r * 0.30f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
                    }
                    blink -> drawLine(ink, Offset(ex - r * 0.14f, eyeY), Offset(ex + r * 0.14f, eyeY), r * 0.07f, StrokeCap.Round)
                    else -> {
                        drawCircle(Color.White, r * 0.21f, Offset(ex, eyeY))
                        val px: Float
                        val py: Float
                        when (state) {
                            MascotState.THINKING -> { px = r * 0.08f; py = -r * 0.10f }
                            MascotState.SAD -> { px = 0f; py = r * 0.07f }
                            MascotState.WATCHING -> { px = gazeAnim * r * 0.10f; py = r * 0.05f }
                            else -> { px = gazeAnim * r * 0.05f; py = 0f }
                        }
                        drawCircle(ink, r * 0.10f, Offset(ex + px, eyeY + py))
                        drawCircle(Color.White, r * 0.035f, Offset(ex + px + r * 0.035f, eyeY + py - r * 0.035f))
                    }
                }
                if (state == MascotState.SAD) {
                    // alis sedih
                    drawLine(ink, Offset(ex - side * r * 0.16f, eyeY - r * 0.30f), Offset(ex + side * r * 0.14f, eyeY - r * 0.22f), r * 0.06f, StrokeCap.Round)
                    // air mata
                    val phase = ((t * 1.3f) + (if (side < 0) 0f else 0.5f)) % 1f
                    drawCircle(Color(0xFF5AB8FF), r * 0.055f, Offset(ex + side * r * 0.08f, eyeY + r * 0.24f + phase * r * 0.75f), alpha = 1f - phase)
                }
            }

            // mulut
            val my = cy + r * 0.38f
            when (state) {
                MascotState.HAPPY -> drawArc(ink, 0f, 180f, true, Offset(cx - r * 0.24f, my - r * 0.14f), Size(r * 0.48f, r * 0.42f))
                MascotState.SAD -> drawArc(ink, 200f, 140f, false, Offset(cx - r * 0.2f, my), Size(r * 0.4f, r * 0.26f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
                MascotState.THINKING -> drawLine(ink, Offset(cx - r * 0.08f, my + r * 0.05f), Offset(cx + r * 0.16f, my), r * 0.06f, StrokeCap.Round)
                MascotState.HIDING -> drawCircle(ink, r * 0.05f, Offset(cx, my + r * 0.02f))
                else -> drawArc(ink, 20f, 140f, false, Offset(cx - r * 0.18f, my - r * 0.16f), Size(r * 0.36f, r * 0.28f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
            }

            // tangan
            val handR = r * 0.2f
            for (side in listOf(-1f, 1f)) {
                val restX = cx + side * r * 1.0f
                val restY = cy + r * 0.62f
                val coverX = cx + side * eyeDx * 0.9f
                val coverY = eyeY
                val isPeekHand = side > 0f
                val pk = if (isPeekHand) peekAnim else 0f
                val hx = lerp(restX, coverX, handsUp) + side * pk * r * 0.30f
                val hy = lerp(restY, coverY, handsUp) + pk * r * 0.30f
                // lambaian saat bahagia
                val wave = if (state == MascotState.HAPPY) sin(t * 14f + side) * r * 0.1f else 0f
                val hyy = if (state == MascotState.HAPPY) restY - r * 0.9f + wave else hy
                drawCircle(body, handR, Offset(hx, hyy))
                drawCircle(ink.copy(alpha = 0.22f), handR, Offset(hx, hyy), style = Stroke(r * 0.03f))
            }
        }

        // gelembung berpikir
        if (state == MascotState.THINKING) {
            val bx = cx + r * 1.0f
            val by = cy - r * 1.15f
            drawCircle(ink.copy(alpha = 0.25f), r * 0.07f, Offset(bx - r * 0.35f, by + r * 0.35f))
            drawCircle(ink.copy(alpha = 0.25f), r * 0.11f, Offset(bx - r * 0.18f, by + r * 0.18f))
            drawOval(ink.copy(alpha = 0.16f), Offset(bx - r * 0.1f, by - r * 0.12f), Size(r * 0.8f, r * 0.42f))
            for (i in 0..2) {
                val a = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 5f - i * 0.9f))
                drawCircle(ink.copy(alpha = a), r * 0.045f, Offset(bx + r * (0.08f + i * 0.2f), by + r * 0.09f))
            }
        }
    }
}

private fun DrawScope.drawConfetti(tau: Float, w: Float, h: Float, accent: Color) {
    if (tau < 0f || tau > 2.6f) return
    val palette = listOf(accent, Color(0xFFFF5D8F), Color(0xFFFFC857), Color(0xFF4CC9F0), Color(0xFF80ED99))
    val ox = w / 2f
    val oy = h * 0.42f
    for (i in 0 until 48) {
        val ang = (i * 137.5f % 360f) * (PI.toFloat() / 180f)
        val speed = w * (0.35f + (i * 53 % 40) / 100f)
        val x = ox + cos(ang) * speed * tau
        val y = oy + sin(ang) * speed * tau * 0.8f - w * 0.35f * tau + w * 0.55f * tau * tau
        val life = 1f - (tau / 2.6f)
        val rot = tau * (4f + i % 5)
        val sz = w * 0.022f * (1f + (i % 3) * 0.4f)
        val c = palette[i % palette.size].copy(alpha = life.coerceIn(0f, 1f))
        rotate(rot * 40f, Offset(x, y)) {
            drawRect(c, Offset(x - sz, y - sz * 0.5f), Size(sz * 2f, sz))
        }
    }
}
