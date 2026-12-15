package com.ikyvortex.vortexmusic.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun formatAmbientTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

@Composable
fun AmbientModeOverlay(
    songTitle: String,
    artistName: String,
    thumbnailUrl: String?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val playerConnection = LocalPlayerConnection.current

    var isLandscape by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1L) }

    val isPlaying by (playerConnection?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) })
    val currentSong by (playerConnection?.currentSong?.collectAsState(initial = null) ?: remember { mutableStateOf(null) })
    val isLiked = currentSong?.song?.liked == true

    DisposableEffect(isLandscape) {
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = prevOrientation
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            val pl = playerConnection?.player
            if (pl != null) {
                positionMs = pl.currentPosition.coerceAtLeast(0L)
                durationMs = pl.duration.coerceAtLeast(1L)
            }
            delay(500L)
        }
    }

    val timeStr = remember(nowMs) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs)) }
    val dateStr = remember(nowMs) { SimpleDateFormat("EEEE, d MMM", Locale("id", "ID")).format(Date(nowMs)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050507))
        ) {
            if (!thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(48.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xCC050507), Color(0xB3090A10), Color(0xE6050507))
                        )
                    )
            )

            AnimatedContent(
                targetState = isLandscape,
                modifier = Modifier.fillMaxSize(),
                label = "AmbientOrientation"
            ) { landscape ->
                if (!landscape) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.close),
                                    contentDescription = "Tutup Mode Ambient",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    .clickable { isLandscape = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "↺",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 60.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Text(timeStr, color = Color.White, fontSize = 68.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                                Text(dateStr, color = Color.White.copy(alpha = 0.68f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(28.dp))
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = thumbnailUrl,
                                        contentDescription = songTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.10f))
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(songTitle.ifBlank { "Vortex Music" }, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(artistName.ifBlank { "Sedang diputar" }, color = Color.White.copy(alpha = 0.68f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (isLiked) Color(0xFFFF4D67).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                                            .clickable { playerConnection?.toggleLike() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(if (isLiked) R.drawable.favorite else R.drawable.favorite_border),
                                            contentDescription = "Sukai",
                                            tint = if (isLiked) Color(0xFFFF4D67) else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                val frac = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                Slider(
                                    value = frac,
                                    onValueChange = { v ->
                                        val target = (v * durationMs).toLong()
                                        positionMs = target
                                        playerConnection?.player?.seekTo(target)
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color(0xFF38BDF8),
                                        inactiveTrackColor = Color.White.copy(alpha = 0.20f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(formatAmbientTime(positionMs), color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                    Text(formatAmbientTime(durationMs), color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).clickable { playerConnection?.seekToPrevious() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(painterResource(R.drawable.skip_previous), "Sebelumnya", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                    Box(
                                        modifier = Modifier.size(62.dp).clip(CircleShape).background(Color.White).clickable {
                                            val pl = playerConnection?.player
                                            if (pl != null) { if (pl.isPlaying) pl.pause() else pl.play() }
                                        },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(painterResource(if (isPlaying) R.drawable.pause else R.drawable.play), null, tint = Color(0xFF050507), modifier = Modifier.size(28.dp))
                                    }
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)).clickable { playerConnection?.seekToNext() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(painterResource(R.drawable.skip_next), "Berikutnya", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // LANDSCAPE LAYOUT: Left (~32% width) = Clock & Bottom-Left Controls | Right (~68% width) = 2-Col Glass Card
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.32f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.Start
                        ) {
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                Text(
                                    text = timeStr,
                                    color = Color.White,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-1.5).sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dateStr,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .clickable { onDismiss() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = "Tutup Mode Ambient",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .clickable { isLandscape = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "↻",
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(0.68f)
                                .fillMaxHeight(0.90f)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(28.dp))
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = thumbnailUrl,
                                contentDescription = songTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxHeight(0.86f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = songTitle.ifBlank { "Vortex Music" },
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = artistName.ifBlank { "Sedang diputar" },
                                        color = Color.White.copy(alpha = 0.70f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = "♪  ${songTitle.ifBlank { "Vortex Music" }}",
                                    color = Color(0xFF7DD3FC),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Column {
                                    val frac = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                    Slider(
                                        value = frac,
                                        onValueChange = { v ->
                                            val target = (v * durationMs).toLong()
                                            positionMs = target
                                            playerConnection?.player?.seekTo(target)
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = Color.White,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(formatAmbientTime(positionMs), color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                        Text(formatAmbientTime(durationMs), color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.12f))
                                                .clickable { playerConnection?.seekToPrevious() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(painterResource(R.drawable.skip_previous), "Sebelumnya", tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                                .clickable {
                                                    val pl = playerConnection?.player
                                                    if (pl != null) {
                                                        if (pl.isPlaying) pl.pause() else pl.play()
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(painterResource(if (isPlaying) R.drawable.pause else R.drawable.play), null, tint = Color(0xFF050507), modifier = Modifier.size(25.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.12f))
                                                .clickable { playerConnection?.seekToNext() },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(painterResource(R.drawable.skip_next), "Berikutnya", tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
