package com.antidop.music.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AuthLoginScreen(
    onBack: () -> Unit = {},
    onSuccess: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isRegisterMode by remember { mutableStateOf(false) }
    var lampOn by remember { mutableStateOf(false) }
    var cordPullPx by remember { mutableFloatStateOf(0f) }

    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var sparkError by remember { mutableStateOf(false) }
    var plugConnected by remember { mutableStateOf(false) }

    val cordAnim by animateFloatAsState(
        targetValue = cordPullPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cord"
    )
    val lightAlpha by animateFloatAsState(
        targetValue = if (lampOn) 1f else 0f,
        animationSpec = tween(420),
        label = "lampGlow"
    )
    val beamAlpha by animateFloatAsState(
        targetValue = if (showPassword) 0.34f else 0f,
        animationSpec = tween(260),
        label = "flashlight"
    )
    val formProgress = ((identifier.length.coerceAtMost(12) / 12f) * 0.5f) +
        ((password.length.coerceAtMost(8) / 8f) * 0.5f)
    val plugSlide by animateFloatAsState(
        targetValue = when {
            plugConnected -> 1f
            sparkError -> 0.12f
            else -> (0.18f + formProgress * 0.62f).coerceAtMost(0.82f)
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "plugSlide"
    )

    val bgColor = if (!isRegisterMode && lampOn) Color(0xFF0E131B) else Color(0xFF07090D)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Switcher Masuk (Lamp V5) vs Daftar (Kabel Listrik)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF141A24))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(50))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModePillTab(
                    label = "Masuk",
                    icon = Icons.Rounded.Lightbulb,
                    selected = !isRegisterMode,
                    accent = Color(0xFFFACC15),
                    onClick = { isRegisterMode = false; errorMsg = null }
                )
                Spacer(Modifier.width(4.dp))
                ModePillTab(
                    label = "Daftar",
                    icon = Icons.Rounded.Bolt,
                    selected = isRegisterMode,
                    accent = Color(0xFF38BDF8),
                    onClick = { isRegisterMode = true; lampOn = true; errorMsg = null }
                )
            }

            Spacer(Modifier.height(14.dp))

            if (!isRegisterMode) {
                // === PANGGUNG LAMP LOGIN V5 (TARIK TALI LAMPU) ===
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (cordPullPx > 28f) {
                                        lampOn = !lampOn
                                    }
                                    cordPullPx = 0f
                                },
                                onDragCancel = { cordPullPx = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    cordPullPx = (cordPullPx + dragAmount).coerceIn(0f, 88f)
                                }
                            )
                        }
                        .clickable { lampOn = !lampOn },
                    contentAlignment = Alignment.TopCenter
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        // Sorotan cahaya kerucut saat lampu menyala
                        if (lightAlpha > 0.01f) {
                            val cone = Path().apply {
                                moveTo(cx - 46f, 118f)
                                lineTo(cx + 46f, 118f)
                                lineTo(cx + 210f, size.height)
                                lineTo(cx - 210f, size.height)
                                close()
                            }
                            drawPath(
                                path = cone,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFDE047).copy(alpha = 0.42f * lightAlpha),
                                        Color(0xFF38BDF8).copy(alpha = 0.14f * lightAlpha),
                                        Color.Transparent
                                    ),
                                    startY = 110f,
                                    endY = size.height
                                )
                            )
                        }
                        // Tiang & alas lampu berdiri
                        drawLine(
                            color = Color(0xFF64748B),
                            start = Offset(cx, 120f),
                            end = Offset(cx, size.height - 16f),
                            strokeWidth = 9f,
                            cap = StrokeCap.Round
                        )
                        drawRoundRect(
                            color = Color(0xFF334155),
                            topLeft = Offset(cx - 54f, size.height - 20f),
                            size = Size(108f, 14f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        // Kap lampu
                        val shadePath = Path().apply {
                            moveTo(cx - 42f, 40f)
                            lineTo(cx + 42f, 40f)
                            lineTo(cx + 68f, 122f)
                            lineTo(cx - 68f, 122f)
                            close()
                        }
                        drawPath(
                            path = shadePath,
                            color = if (lampOn) Color(0xFFFEF08A) else Color(0xFF334155)
                        )
                        drawPath(
                            path = shadePath,
                            color = if (lampOn) Color(0xFFFACC15) else Color(0xFF475569),
                            style = Stroke(width = 3f)
                        )
                        // Tali tarik lampu (pull-cord)
                        val cordEndY = 186f + cordAnim
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(cx + 28f, 122f),
                            end = Offset(cx + 28f, cordEndY),
                            strokeWidth = 3.5f
                        )
                        drawCircle(
                            color = if (lampOn) Color(0xFFFACC15) else Color(0xFF38BDF8),
                            radius = 10f,
                            center = Offset(cx + 28f, cordEndY + 8f)
                        )
                    }

                    if (!lampOn) {
                        Text(
                            text = "Tarik tali atau ketuk lampu untuk Masuk",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 26.dp)
                        )
                    }
                }
            } else {
                // === PANGGUNG DAFTAR: COLOKAN & STOPKONTAK (KABEL LISTRIK) ===
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(185.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height * 0.52f
                        val socketX = size.width * 0.78f
                        val plugX = size.width * (0.14f + plugSlide * 0.52f)

                        // Kabel listrik dari kiri ke steker
                        val cableColor = when {
                            sparkError -> Color(0xFFEF4444)
                            plugConnected -> Color(0xFF22C55E)
                            else -> Color(0xFF38BDF8)
                        }
                        drawLine(
                            color = cableColor.copy(alpha = 0.85f),
                            start = Offset(0f, cy),
                            end = Offset(plugX, cy),
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                        // Badan steker
                        drawRoundRect(
                            color = Color(0xFF1E293B),
                            topLeft = Offset(plugX, cy - 26f),
                            size = Size(54f, 52f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRoundRect(
                            color = cableColor,
                            topLeft = Offset(plugX, cy - 26f),
                            size = Size(54f, 52f),
                            cornerRadius = CornerRadius(14f, 14f),
                            style = Stroke(width = 3f)
                        )
                        // Pin steker
                        drawLine(Color(0xFFE2E8F0), Offset(plugX + 54f, cy - 11f), Offset(plugX + 76f, cy - 11f), 6f, StrokeCap.Round)
                        drawLine(Color(0xFFE2E8F0), Offset(plugX + 54f, cy + 11f), Offset(plugX + 76f, cy + 11f), 6f, StrokeCap.Round)

                        // Stopkontak di kanan
                        drawRoundRect(
                            color = Color(0xFF111827),
                            topLeft = Offset(socketX, cy - 42f),
                            size = Size(64f, 84f),
                            cornerRadius = CornerRadius(18f, 18f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.16f),
                            topLeft = Offset(socketX, cy - 42f),
                            size = Size(64f, 84f),
                            cornerRadius = CornerRadius(18f, 18f),
                            style = Stroke(width = 2.5f)
                        )
                        // Lubang stopkontak & LED status
                        drawCircle(Color(0xFF020617), 7f, Offset(socketX + 26f, cy - 11f))
                        drawCircle(Color(0xFF020617), 7f, Offset(socketX + 26f, cy + 11f))
                        drawCircle(
                            color = when {
                                sparkError -> Color(0xFFEF4444)
                                plugConnected -> Color(0xFF22C55E)
                                else -> Color(0xFFFACC15)
                            },
                            radius = 6f,
                            center = Offset(socketX + 46f, cy - 26f)
                        )
                    }
                    Text(
                        text = "Tegangan Form: ${(formProgress * 100).roundToInt()}%",
                        color = Color(0xFF38BDF8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )
                }
            }

            // === FORM GLASSMORPHISM (MUNCUL SAAT LAMPU NYALA ATAU MODE DAFTAR) ===
            AnimatedVisibility(
                visible = lampOn || isRegisterMode,
                enter = fadeIn(tween(350)) + slideInVertically(initialOffsetY = { it / 5 }),
                exit = fadeOut(tween(220))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF111827).copy(alpha = 0.78f))
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color(0xFF38BDF8).copy(alpha = 0.18f)
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        )
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRegisterMode) "Daftar Akun Antidop" else "Masuk ke Antidop Musik",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isRegisterMode)
                            "Buat nama/email & password, langsung aktif otomatis."
                        else
                            "Lampu menyala — silakan masuk dengan akunmu.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it; errorMsg = null; sparkError = false },
                        label = { Text("Nama / Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color(0xFF38BDF8),
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        )
                    )

                    Spacer(Modifier.height(12.dp))

                    // Kolom Password dengan Efek Sorotan Senter Kuning saat Intip Password
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (beamAlpha > 0.01f) {
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            ) {
                                val beam = Path().apply {
                                    moveTo(size.width - 36f, size.height / 2f)
                                    lineTo(0f, 0f)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                drawPath(
                                    path = beam,
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFFDE047).copy(alpha = beamAlpha * 0.45f),
                                            Color(0xFFFACC15).copy(alpha = beamAlpha)
                                        )
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; errorMsg = null; sparkError = false },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = "Intip password",
                                        tint = if (showPassword) Color(0xFFFACC15) else Color(0xFF94A3B8)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (showPassword) Color(0xFFFACC15) else Color(0xFF38BDF8),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                focusedTextColor = if (showPassword) Color(0xFFFEF08A) else Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = if (showPassword) Color(0xFFFACC15) else Color(0xFF38BDF8),
                                unfocusedLabelColor = Color(0xFF94A3B8)
                            )
                        )
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = errorMsg!!,
                            color = Color(0xFFF87171),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val idClean = identifier.trim()
                            if (idClean.isEmpty() || password.length < 4) {
                                errorMsg = "Isi nama/email dan password minimal 4 karakter."
                                sparkError = true
                                AntidopAuthSfx.playError()
                                return@Button
                            }
                            isLoading = true
                            errorMsg = null
                            sparkError = false
                            scope.launch {
                                val res = AntidopAuthManager.authenticate(context, idClean, password)
                                isLoading = false
                                when (res) {
                                    is AuthResult.Success -> {
                                        plugConnected = true
                                        delay(350)
                                        onSuccess()
                                    }
                                    is AuthResult.Failure -> {
                                        sparkError = true
                                        AntidopAuthSfx.playError()
                                        errorMsg = res.message
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRegisterMode) Color(0xFF38BDF8) else Color(0xFFFACC15),
                            contentColor = Color(0xFF07090D)
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF07090D),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = if (isRegisterMode) "Daftar & Sambungkan" else "Masuk Sekarang",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePillTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent.copy(alpha = 0.2f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else Color(0xFF94A3B8),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFF94A3B8),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
