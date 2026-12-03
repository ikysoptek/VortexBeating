/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.navigation.NavController
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.auth.GoogleAuthManager
import com.ikyvortex.vortexmusic.ui.component.IconButton
import com.ikyvortex.vortexmusic.ui.utils.backToMain
import com.ikyvortex.vortexmusic.utils.rememberPreference

val VortexLoggedInKey = booleanPreferencesKey("vortexSupabaseLoggedIn")

private const val DEV_WHATSAPP_NUMBER = "6285835356933"

// Palet Warna Notebook Neo-Brutalist
private val PaperBg = Color(0xFFF3F6FB)
private val PaperLine = Color(0xFFDCE4F0)
private val PaperMarginLine = Color(0xFFE7A9BE)
private val CardYellow = Color(0xFFFFF2AD)
private val NeoNavy = Color(0xFF1D2948)
private val NeoTealStart = Color(0xFF1A7C8C)
private val NeoTealEnd = Color(0xFF2896A6)
private val NeoBadgeTeal = Color(0xFF1E8494)
private val NeoHighlighter = Color(0xFFA7E3D8)
private val NeoMintBtn = Color(0xFFD8F5E5)
private val NeoMutedText = Color(0xFF5A6782)

private fun Modifier.neoBox(
    fillColor: Color,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 3.dp,
): Modifier = this.drawBehind {
    val radius = cornerRadius.toPx()
    val offset = shadowOffset.toPx()
    val stroke = borderWidth.toPx()
    drawRoundRect(
        color = NeoNavy,
        topLeft = Offset(offset, offset),
        size = size,
        cornerRadius = CornerRadius(radius, radius)
    )
    drawRoundRect(
        color = fillColor,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(radius, radius)
    )
    drawRoundRect(
        color = NeoNavy,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = stroke)
    )
}

private fun Modifier.neoGradientBox(
    brush: Brush,
    cornerRadius: Dp = 12.dp,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
): Modifier = this.drawBehind {
    val radius = cornerRadius.toPx()
    val offset = shadowOffset.toPx()
    val stroke = borderWidth.toPx()
    drawRoundRect(
        color = NeoNavy,
        topLeft = Offset(offset, offset),
        size = size,
        cornerRadius = CornerRadius(radius, radius)
    )
    drawRoundRect(
        brush = brush,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(radius, radius)
    )
    drawRoundRect(
        color = NeoNavy,
        topLeft = Offset.Zero,
        size = size,
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = stroke)
    )
}

@Composable
fun LoginScreen(
    navController: NavController,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun handleGoogleSignIn() {
        isLoading = true
        isError = false
        statusMessage = "Membuka halaman login Google…"
        val opened = GoogleAuthManager.startLogin(context)
        isLoading = false
        if (!opened) {
            isError = true
            statusMessage = "Tidak ada browser untuk membuka login Google."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperBg)
    ) {
        // Latar Kertas Buku Bergaris + Garis Margin Kiri
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineSpacing = 28.dp.toPx()
            var y = lineSpacing
            while (y < size.height) {
                drawLine(
                    color = PaperLine,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
                y += lineSpacing
            }
            val marginX = 24.dp.toPx()
            drawLine(
                color = PaperMarginLine,
                start = Offset(marginX, 0f),
                end = Offset(marginX, size.height),
                strokeWidth = 1.5.dp.toPx()
            )
            // Aksen kelopak pastel kecil
            drawCircle(
                color = Color(0xFFF6C2D0),
                radius = 7.dp.toPx(),
                center = Offset(size.width * 0.88f, size.height * 0.09f)
            )
            drawCircle(
                color = Color(0xFFFCE28B),
                radius = 8.dp.toPx(),
                center = Offset(marginX, size.height * 0.84f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (navController.previousBackStackEntry != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                            tint = NeoNavy
                        )
                    }
                }
            }

            // Kartu Kuning + Logo Bulat di Atasnya
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                // Logo Bulat Overlapping di Atas Kartu
                Box(
                    modifier = Modifier
                        .zIndex(2f)
                        .size(86.dp)
                        .drawBehind {
                            val offset = 3.dp.toPx()
                            drawCircle(
                                color = NeoNavy,
                                radius = size.minDimension / 2f,
                                center = Offset(center.x + offset, center.y + offset)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = size.minDimension / 2f,
                                center = center
                            )
                            drawCircle(
                                color = NeoNavy,
                                radius = size.minDimension / 2f,
                                center = center,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                        .padding(5.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.vortex_icon),
                        contentDescription = "Vortex Music",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                // Kartu Kuning Utama
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 43.dp)
                        .drawBehind {
                            val radius = 16.dp.toPx()
                            drawRoundRect(
                                color = Color(0x221D2948),
                                topLeft = Offset(0f, 5.dp.toPx()),
                                size = size,
                                cornerRadius = CornerRadius(radius, radius)
                            )
                            drawRoundRect(
                                color = CardYellow,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(radius, radius)
                            )
                        }
                        .padding(top = 56.dp, start = 20.dp, end = 20.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Badge Garis Putus-Putus
                    Box(
                        modifier = Modifier
                            .drawBehind {
                                val radius = 8.dp.toPx()
                                drawRoundRect(
                                    color = Color(0xFFFAF6C8),
                                    cornerRadius = CornerRadius(radius, radius)
                                )
                                drawRoundRect(
                                    color = NeoNavy.copy(alpha = 0.65f),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                                    )
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "LOGIN · MASUK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = NeoNavy
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Judul VORTEX MUSIC dengan Highlighter
                    Box(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .padding(bottom = 2.dp)
                                .background(NeoHighlighter, RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "VORTEX MUSIC",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = NeoNavy
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "STREAMING MUSIK · VORTEX",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp,
                        color = NeoMutedText
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = "Masuk dengan akun Google kamu. Nama, email, dan foto profil terisi otomatis — tanpa menunggu persetujuan.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = NeoMutedText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Kotak Pesan Status / Error
                    statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isError) Color(0xFFFFE4E6) else Color(0xFFDCFCE7)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = msg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isError) Color(0xFFBE123C) else Color(0xFF166534),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Tombol "Masuk dengan Google"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .neoBox(fillColor = Color.White)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isLoading) { handleGoogleSignIn() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = NeoTealStart
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF1F5F9)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "G",
                                        color = Color(0xFF4285F4),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 17.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Masuk dengan Google",
                                    color = NeoNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Footer Kontak Developer
            Text(
                text = "Butuh bantuan? Hubungi developer",
                fontSize = 13.sp,
                color = NeoMutedText,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .neoBox(fillColor = NeoMintBtn, cornerRadius = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { uriHandler.openUri("https://wa.me/$DEV_WHATSAPP_NUMBER") }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.whatsapp),
                        contentDescription = null,
                        tint = NeoNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "+$DEV_WHATSAPP_NUMBER",
                        color = NeoNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
