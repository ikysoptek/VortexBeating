package com.ikyvortex.vortexmusic.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.lyrics.LyricsUtils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mode Ambient layar penuh: jam minimalis dengan pergeseran halus anti burn-in, info lagu,
 * dan lirik berjalan tersinkronisasi. Ketuk layar untuk memunculkan/menyembunyikan kontrol.
 */
@Composable
fun AmbientModeOverlay(
    songTitle: String,
    artistName: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnailUrl: String? = null,
) {
    val pc = LocalPlayerConnection.current
    val view = LocalView.current
    val density = LocalDensity.current

    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }

    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, d MMMM", Locale("id", "ID"))
        while (true) {
            val now = Date()
            timeText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            delay(1000)
        }
    }

    // Anti burn-in: seluruh konten bergeser pelan dalam radius kecil.
    val shiftX = remember { Animatable(0f) }
    val shiftY = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val spots = listOf(-12f to -10f, 10f to 8f, -8f to 12f, 12f to -6f, 0f to 0f)
        var i = 0
        while (true) {
            val (x, y) = spots[i % spots.size]
            shiftX.animateTo(x, tween(24000, easing = LinearEasing))
            shiftY.animateTo(y, tween(1000))
            i++
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(controlsVisible) {
        if (controlsVisible) {
            delay(6000)
            controlsVisible = false
        }
    }

    val lyricsEntity = pc?.currentLyrics?.collectAsState(initial = null)?.value
    val lines = remember(lyricsEntity) {
        val raw = lyricsEntity?.lyrics?.trim()
        if (!raw.isNullOrEmpty() && raw.startsWith("[")) {
            LyricsUtils.parseLyrics(raw).filter { it.text.isNotBlank() && !it.isBackground }
        } else emptyList()
    }
    var pos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(pc) {
        while (true) {
            pos = pc?.player?.currentPosition ?: 0L
            delay(150)
        }
    }
    val idx = if (lines.isEmpty()) -1 else LyricsUtils.findCurrentLineIndex(lines, pos)
    val isPlaying = pc?.isPlaying?.collectAsState()?.value ?: false

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050507))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
    ) {
        if (thumbnailUrl != null) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(60.dp)
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050507).copy(alpha = 0.55f), Color(0xFF050507).copy(alpha = 0.80f), Color(0xFF050507).copy(alpha = 0.95f))
                )
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .offset(x = shiftX.value.dp, y = shiftY.value.dp)
                .padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = timeText,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 76.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp
            )
            Text(
                text = dateText,
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (lines.isEmpty() || idx < 0) {
                    Text(
                        text = if (lines.isEmpty()) "Lirik tidak tersedia" else "\u266A",
                        color = Color.White.copy(alpha = 0.40f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Crossfade(targetState = idx, animationSpec = tween(420), label = "ambientLyric") { i ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = lines.getOrNull(i - 1)?.text.orEmpty(),
                                color = Color.White.copy(alpha = 0.28f),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lines.getOrNull(i)?.text.orEmpty(),
                                color = Color.White,
                                fontSize = 30.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = lines.getOrNull(i + 1)?.text.orEmpty(),
                                color = Color.White.copy(alpha = 0.34f),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Info lagu aktif
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .vortexGlass(RoundedCornerShape(26.dp), tintAlpha = 0.40f)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (thumbnailUrl != null) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = songTitle,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artistName,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AnimatedVisibility(visible = controlsVisible, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { pc?.player?.let { p -> if (p.isPlaying) p.pause() else p.play() } },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                            contentDescription = null,
                            tint = Color(0xFF080A0F),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .vortexGlass(CircleShape, tintAlpha = 0.5f)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = "Keluar dari mode ambient",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
