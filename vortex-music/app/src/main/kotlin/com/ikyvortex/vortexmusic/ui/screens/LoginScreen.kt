package com.ikyvortex.vortexmusic.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.navigation.NavController
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.auth.GoogleAuthManager
import com.ikyvortex.vortexmusic.auth.VortexAuthSfx
import com.ikyvortex.vortexmusic.ui.component.VortexSplashOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

val VortexLoggedInKey = booleanPreferencesKey("vortexSupabaseLoggedIn")

private enum class MascotMood { IDLE, EMAIL, PASSWORD, PEEK, THINKING, SUCCESS, FAIL }

private data class ConfettiPiece(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val size: Float,
    var rot: Float,
    val vRot: Float
)

@Composable
fun LoginScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var mood by remember { mutableStateOf(MascotMood.IDLE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var sfxEnabled by remember { mutableStateOf(VortexAuthSfx.enabled) }
    var showPostLoginSplash by remember { mutableStateOf(false) }
    var pendingProfile by remember { mutableStateOf<GoogleAuthManager.Profile?>(null) }

    val shakeOffset = remember { Animatable(0f) }

    val speechText = when (mood) {
        MascotMood.IDLE -> "Halo! Yuk masuk~"
        MascotMood.EMAIL -> "Hmm, aku baca ya..."
        MascotMood.PASSWORD -> "Aku nggak ngintip kok!"
        MascotMood.PEEK -> "Eh, ngintip dikit 👀"
        MascotMood.THINKING -> "Sebentar, aku cek..."
        MascotMood.SUCCESS -> "Yeay! Selamat datang! 🎉"
        MascotMood.FAIL -> "Yah, password salah 😢"
    }

    val eyeTargetX = when (mood) {
        MascotMood.EMAIL -> (-5f + (email.length.coerceAtMost(24) / 24f) * 10f)
        MascotMood.PEEK -> 3f
        MascotMood.THINKING -> 2f
        else -> 0f
    }
    val eyeTargetY = when (mood) {
        MascotMood.EMAIL, MascotMood.PEEK -> 4f
        MascotMood.THINKING -> -4.5f
        else -> 0f
    }

    val animEyeX by animateFloatAsState(eyeTargetX, spring(0.7f, 360f), label = "eyeX")
    val animEyeY by animateFloatAsState(eyeTargetY, spring(0.7f, 360f), label = "eyeY")

    val leftHandTarget = when (mood) {
        MascotMood.PASSWORD, MascotMood.PEEK -> Offset(34f, -54f)
        MascotMood.SUCCESS -> Offset(-14f, -46f)
        MascotMood.FAIL -> Offset(6f, -8f)
        else -> Offset.Zero
    }
    val rightHandTarget = when (mood) {
        MascotMood.PASSWORD -> Offset(-34f, -54f)
        MascotMood.PEEK -> Offset(-24f, -22f)
        MascotMood.SUCCESS -> Offset(14f, -46f)
        MascotMood.FAIL -> Offset(-6f, -8f)
        else -> Offset.Zero
    }
    val animLeftHand by animateOffsetAsState(leftHandTarget, spring(0.72f, 340f), label = "lHand")
    val animRightHand by animateOffsetAsState(rightHandTarget, spring(0.72f, 340f), label = "rHand")

    val spotlightAlpha by animateFloatAsState(
        targetValue = if (passwordVisible) 1f else 0f,
        animationSpec = tween(260),
        label = "spotlightAlpha"
    )

    val confettiList = remember { mutableStateListOf<ConfettiPiece>() }
    LaunchedEffect(mood) {
        if (mood == MascotMood.SUCCESS) {
            val palette = listOf(
                Color(0xFF7C6CF0), Color(0xFFEC4899), Color(0xFFFACC15),
                Color(0xFF10B981), Color(0xFF38BDF8), Color(0xFFFF5E3A)
            )
            confettiList.clear()
            repeat(55) { i ->
                confettiList.add(
                    ConfettiPiece(
                        x = 0.5f + (Random.nextFloat() - 0.5f) * 0.25f,
                        y = 0.28f,
                        vx = (Random.nextFloat() - 0.5f) * 0.025f,
                        vy = -0.015f - Random.nextFloat() * 0.02f,
                        color = palette[i % palette.size],
                        size = 14f + Random.nextFloat() * 10f,
                        rot = Random.nextFloat() * 360f,
                        vRot = (Random.nextFloat() - 0.5f) * 14f
                    )
                )
            }
            while (confettiList.isNotEmpty()) {
                delay(16L)
                val iter = confettiList.listIterator()
                while (iter.hasNext()) {
                    val p = iter.next()
                    p.x += p.vx
                    p.vy += 0.0008f
                    p.y += p.vy
                    p.rot += p.vRot
                    if (p.y > 1.05f) iter.remove()
                }
            }
        }
    }

    fun triggerFail(msg: String) {
        errorMessage = msg
        mood = MascotMood.FAIL
        VortexAuthSfx.playFail()
        scope.launch {
            for (dx in listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)) {
                shakeOffset.animateTo(dx, tween(45))
            }
        }
    }

    fun submitLogin() {
        if (isLoading) return
        errorMessage = null
        mood = MascotMood.THINKING
        isLoading = true
        VortexAuthSfx.playLoading()
        scope.launch {
            delay(650L)
            val result = GoogleAuthManager.validateManualGoogleLogin(email, password)
            result.onSuccess { profile ->
                mood = MascotMood.SUCCESS
                VortexAuthSfx.playSuccess()
                delay(900L)
                pendingProfile = profile
                isLoading = false
                showPostLoginSplash = true
            }.onFailure { err ->
                isLoading = false
                triggerFail(err.message ?: "Login gagal, periksa kembali data kamu.")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF131122))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "VORTEX MUSIC",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            sfxEnabled = !sfxEnabled
                            VortexAuthSfx.enabled = sfxEnabled
                            if (sfxEnabled) VortexAuthSfx.playClick()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (sfxEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "SFX",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (sfxEnabled) "SFX" else "MUTE",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp),
                    color = Color(0xFF231F3D),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 6.dp)
                ) {
                    Text(
                        text = speechText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Canvas(modifier = Modifier.size(210.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.60f
                    val purpleMain = Color(0xFF7C6CF0)
                    val purpleDark = Color(0xFF5B4BC4)

                    drawCircle(purpleDark, radius = 20.dp.toPx(), center = Offset(cx - 52.dp.toPx(), cy - 50.dp.toPx()))
                    drawCircle(Color(0xFFFBCFE8).copy(alpha = 0.65f), radius = 10.dp.toPx(), center = Offset(cx - 52.dp.toPx(), cy - 50.dp.toPx()))
                    drawCircle(purpleDark, radius = 20.dp.toPx(), center = Offset(cx + 52.dp.toPx(), cy - 50.dp.toPx()))
                    drawCircle(Color(0xFFFBCFE8).copy(alpha = 0.65f), radius = 10.dp.toPx(), center = Offset(cx + 52.dp.toPx(), cy - 50.dp.toPx()))

                    drawCircle(
                        brush = Brush.linearGradient(listOf(Color(0xFFA29BFE), purpleMain)),
                        radius = 66.dp.toPx(),
                        center = Offset(cx, cy)
                    )

                    drawOval(
                        color = Color(0xFFFB7185).copy(alpha = 0.50f),
                        topLeft = Offset(cx - 48.dp.toPx(), cy - 4.dp.toPx()),
                        size = Size(20.dp.toPx(), 12.dp.toPx())
                    )
                    drawOval(
                        color = Color(0xFFFB7185).copy(alpha = 0.50f),
                        topLeft = Offset(cx + 28.dp.toPx(), cy - 4.dp.toPx()),
                        size = Size(20.dp.toPx(), 12.dp.toPx())
                    )

                    drawOval(
                        color = Color(0xFFEDE9FE),
                        topLeft = Offset(cx - 18.dp.toPx(), cy - 6.dp.toPx()),
                        size = Size(36.dp.toPx(), 26.dp.toPx())
                    )
                    drawOval(
                        color = Color(0xFF312E81),
                        topLeft = Offset(cx - 5.5.dp.toPx(), cy - 2.dp.toPx()),
                        size = Size(11.dp.toPx(), 7.5.dp.toPx())
                    )

                    if (mood == MascotMood.SUCCESS) {
                        val lEye = Path().apply {
                            moveTo(cx - 34.dp.toPx(), cy - 16.dp.toPx())
                            quadraticTo(cx - 24.dp.toPx(), cy - 28.dp.toPx(), cx - 14.dp.toPx(), cy - 16.dp.toPx())
                        }
                        val rEye = Path().apply {
                            moveTo(cx + 14.dp.toPx(), cy - 16.dp.toPx())
                            quadraticTo(cx + 24.dp.toPx(), cy - 28.dp.toPx(), cx + 34.dp.toPx(), cy - 16.dp.toPx())
                        }
                        drawPath(lEye, Color(0xFF1E1B4B), style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(rEye, Color(0xFF1E1B4B), style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
                    } else {
                        val pxOff = animEyeX.dp.toPx()
                        val pyOff = animEyeY.dp.toPx()
                        drawCircle(Color.White, radius = 13.dp.toPx(), center = Offset(cx - 24.dp.toPx(), cy - 18.dp.toPx()))
                        drawCircle(Color(0xFF1E1B4B), radius = 6.8.dp.toPx(), center = Offset(cx - 24.dp.toPx() + pxOff, cy - 18.dp.toPx() + pyOff))
                        drawCircle(Color.White, radius = 2.4.dp.toPx(), center = Offset(cx - 26.dp.toPx() + pxOff, cy - 20.dp.toPx() + pyOff))

                        drawCircle(Color.White, radius = 13.dp.toPx(), center = Offset(cx + 24.dp.toPx(), cy - 18.dp.toPx()))
                        drawCircle(Color(0xFF1E1B4B), radius = 6.8.dp.toPx(), center = Offset(cx + 24.dp.toPx() + pxOff, cy - 18.dp.toPx() + pyOff))
                        drawCircle(Color.White, radius = 2.4.dp.toPx(), center = Offset(cx + 22.dp.toPx() + pxOff, cy - 20.dp.toPx() + pyOff))
                    }

                    if (mood == MascotMood.FAIL) {
                        drawLine(Color(0xFF1E1B4B), Offset(cx - 36.dp.toPx(), cy - 32.dp.toPx()), Offset(cx - 16.dp.toPx(), cy - 38.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFF1E1B4B), Offset(cx + 36.dp.toPx(), cy - 32.dp.toPx()), Offset(cx + 16.dp.toPx(), cy - 38.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                        drawCircle(Color(0xFF38BDF8), radius = 4.dp.toPx(), center = Offset(cx - 28.dp.toPx(), cy - 2.dp.toPx()))
                        drawCircle(Color(0xFF38BDF8), radius = 4.dp.toPx(), center = Offset(cx + 28.dp.toPx(), cy - 2.dp.toPx()))
                    }

                    val mouth = Path().apply {
                        moveTo(cx - 8.dp.toPx(), cy + 9.dp.toPx())
                        if (mood == MascotMood.FAIL) {
                            quadraticTo(cx, cy + 3.dp.toPx(), cx + 8.dp.toPx(), cy + 9.dp.toPx())
                        } else {
                            quadraticTo(cx, cy + 16.dp.toPx(), cx + 8.dp.toPx(), cy + 9.dp.toPx())
                        }
                    }
                    drawPath(mouth, Color(0xFF1E1B4B), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

                    drawRoundRect(
                        color = purpleDark,
                        topLeft = Offset(cx - 72.dp.toPx() + animLeftHand.x.dp.toPx(), cy + 20.dp.toPx() + animLeftHand.y.dp.toPx()),
                        size = Size(30.dp.toPx(), 38.dp.toPx()),
                        cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx())
                    )
                    drawRoundRect(
                        color = purpleDark,
                        topLeft = Offset(cx + 42.dp.toPx() + animRightHand.x.dp.toPx(), cy + 20.dp.toPx() + animRightHand.y.dp.toPx()),
                        size = Size(30.dp.toPx(), 38.dp.toPx()),
                        cornerRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx())
                    )
                }
            }

            Column(
                modifier = Modifier
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF1E1B34))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "Halo! Masuk dulu yuk",
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Ketik email Google aktif & password kamu.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        errorMessage = null
                        mood = MascotMood.EMAIL
                        VortexAuthSfx.playType()
                    },
                    label = { Text("Email Google Aktif") },
                    placeholder = { Text("nama@gmail.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused && email.isNotEmpty()) mood = MascotMood.EMAIL }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    if (spotlightAlpha > 0.01f) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val eyeCenterX = size.width - 24.dp.toPx()
                            val eyeCenterY = size.height / 2f + 4.dp.toPx()
                            val beamPath = Path().apply {
                                moveTo(eyeCenterX, eyeCenterY)
                                lineTo(10.dp.toPx(), 8.dp.toPx())
                                lineTo(10.dp.toPx(), size.height - 4.dp.toPx())
                                close()
                            }
                            drawPath(
                                path = beamPath,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFFACC15).copy(alpha = 0.16f * spotlightAlpha),
                                        Color(0xFFFDE047).copy(alpha = 0.56f * spotlightAlpha)
                                    ),
                                    startX = 10.dp.toPx(),
                                    endX = eyeCenterX
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                            mood = if (passwordVisible) MascotMood.PEEK else MascotMood.PASSWORD
                            VortexAuthSfx.playType()
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = {
                                passwordVisible = !passwordVisible
                                VortexAuthSfx.playClick()
                                mood = if (passwordVisible) MascotMood.PEEK else MascotMood.PASSWORD
                            }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Intip password",
                                    tint = if (passwordVisible) Color(0xFFFACC15) else Color(0xFF94A3B8)
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    mood = if (passwordVisible) MascotMood.PEEK else MascotMood.PASSWORD
                                }
                            }
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFF87171),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { submitLogin() },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C6CF0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (isLoading) "Dicek Vortex •••" else "Masuk",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (confettiList.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                confettiList.forEach { p ->
                    val px = p.x * size.width
                    val py = p.y * size.height
                    rotate(p.rot, pivot = Offset(px, py)) {
                        drawRect(
                            color = p.color,
                            topLeft = Offset(px - p.size / 2f, py - p.size / 4f),
                            size = Size(p.size, p.size / 2f)
                        )
                    }
                }
            }
        }

        if (showPostLoginSplash) {
            VortexSplashOverlay(
                onFinished = {
                    val prof = pendingProfile
                    showPostLoginSplash = false
                    if (prof != null) {
                        scope.launch {
                            GoogleAuthManager.saveSession(context.applicationContext, prof)
                            if (navController.previousBackStackEntry != null) {
                                navController.navigateUp()
                            }
                        }
                    }
                }
            )
        }
    }
}
