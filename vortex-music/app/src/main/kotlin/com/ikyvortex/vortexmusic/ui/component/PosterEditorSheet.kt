package com.ikyvortex.vortexmusic.ui.component

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

enum class PosterRatio(val label: String, val ratio: Float) {
    STORY_9_16("9:16 Story", 9f / 16f),
    PIN_2_3("2:3 Pin", 2f / 3f),
    CAM_3_4("3:4 Kamera", 3f / 4f),
    FEED_4_5("4:5 Feed", 4f / 5f),
    SQUARE_1_1("1:1 Persegi", 1f),
    LAND_4_3("4:3 Mendatar", 4f / 3f),
    FILM_3_2("3:2 Film", 3f / 2f),
    VIDEO_16_9("16:9 Video", 16f / 9f),
    LINK_1_91("1.91:1 Tautan", 1.91f)
}

enum class PosterStyle(val label: String, val colors: List<Color>) {
    OBSIDIAN("Obsidian", listOf(Color(0xFF151821), Color(0xFF050507))),
    AURORA("Aurora", listOf(Color(0xFF0F2933), Color(0xFF070B12))),
    CRIMSON("Crimson", listOf(Color(0xFF331118), Color(0xFF0A0507))),
    MIDNIGHT("Midnight", listOf(Color(0xFF141B38), Color(0xFF06070D))),
    AMBER("Amber", listOf(Color(0xFF2E1E12), Color(0xFF0A0806))),
    SILVER("Silver", listOf(Color(0xFF2B2F3A), Color(0xFF0D0F14)))
}

private enum class PosterTab(val label: String) {
    LATAR("Latar"),
    SUSUN("Susun"),
    KACA("Kaca"),
    CAHAYA("Cahaya"),
    FILM("Film"),
    TEKS("Teks"),
    STIKER("Stiker"),
    LAGU("Lagu")
}

@Composable
fun PosterEditorSheet(
    title: String,
    artist: String,
    thumbnailUrl: String?,
    onSave: () -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedRatio by remember { mutableStateOf(PosterRatio.STORY_9_16) }
    var selectedStyle by remember { mutableStateOf(PosterStyle.OBSIDIAN) }
    var selectedTab by remember { mutableStateOf(PosterTab.LATAR) }
    var showRatioMenu by remember { mutableStateOf(false) }

    var layoutMode by remember { mutableIntStateOf(0) } // 0: Tengah, 1: Polaroid, 2: Minimalis
    var glassOpacity by remember { mutableFloatStateOf(0.14f) }
    var lightIntensity by remember { mutableFloatStateOf(0.35f) }
    var filmVignette by remember { mutableFloatStateOf(0.40f) }
    var showWatermark by remember { mutableStateOf(true) }
    var showArtist by remember { mutableStateOf(true) }
    var stickerIndex by remember { mutableIntStateOf(1) } // 0: Tidak ada, 1: VORTEX, 2: HI-RES, 3: VINYL

    val stickerLabels = listOf("Tanpa", "VORTEX", "HI-RES 24-BIT", "NOW PLAYING")
    val layoutLabels = listOf("Editorial", "Polaroid", "Minimalis")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF7050507))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top bar: Tutup | Rasio Dropdown | Simpan
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }

            Box {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { showRatioMenu = true }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedRatio.label} ▾",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                DropdownMenu(
                    expanded = showRatioMenu,
                    onDismissRequest = { showRatioMenu = false },
                    modifier = Modifier
                        .background(Color(0xFF14161D))
                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    PosterRatio.entries.forEach { ratio ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = ratio.label,
                                    color = if (ratio == selectedRatio) Color(0xFF38BDF8) else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = if (ratio == selectedRatio) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                selectedRatio = ratio
                                showRatioMenu = false
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        Toast.makeText(context, "Poster disimpan (${selectedRatio.label})", Toast.LENGTH_SHORT).show()
                        onSave()
                        onDismiss()
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Simpan", color = Color(0xFF050507), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Preview Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(selectedRatio.ratio, matchHeightConstraintsFirst = selectedRatio.ratio < 1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(selectedStyle.colors))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
            ) {
                // Efek Cahaya & Film Vignette
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (lightIntensity > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = lightIntensity * 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.28f),
                                radius = size.maxDimension * 0.65f
                            )
                        )
                    }
                    if (filmVignette > 0.01f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = filmVignette * 0.75f)
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.maxDimension * 0.72f
                            )
                        )
                    }
                }

                // Konten Kartu Kaca
                val cardBg = if (layoutMode == 1) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = glassOpacity)
                val titleCol = if (layoutMode == 1) Color(0xFF0A0B0E) else Color.White
                val subCol = if (layoutMode == 1) Color(0xFF475569) else Color.White.copy(alpha = 0.72f)

                Column(
                    modifier = Modifier
                        .align(if (layoutMode == 2) Alignment.BottomCenter else Alignment.Center)
                        .padding(18.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(cardBg)
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (stickerIndex > 0) {
                        Text(
                            text = stickerLabels[stickerIndex],
                            color = if (layoutMode == 1) Color(0xFF0F172A) else Color(0xFF38BDF8),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (selectedRatio.ratio > 1.2f) 76.dp else 132.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = title.ifBlank { "Vortex Music" },
                        color = titleCol,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    if (showArtist && artist.isNotBlank()) {
                        Text(
                            text = artist,
                            color = subCol,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (showWatermark) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "VORTEX MUSIC",
                            color = subCol.copy(alpha = 0.55f),
                            fontSize = 8.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Panel Kontrol Aktif (Liquid Glass)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            when (selectedTab) {
                PosterTab.LATAR -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PosterStyle.entries.forEach { style ->
                            val active = style == selectedStyle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(style.colors))
                                    .border(
                                        width = if (active) 1.5.dp else 0.8.dp,
                                        color = if (active) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedStyle = style }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(style.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                PosterTab.SUSUN -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        layoutLabels.forEachIndexed { idx, label ->
                            val active = layoutMode == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                                    .clickable { layoutMode = idx }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                PosterTab.KACA -> {
                    Column {
                        Text("Intensitas Kaca (${(glassOpacity * 100).toInt()}%)", color = Color.White, fontSize = 12.sp)
                        Slider(
                            value = glassOpacity,
                            onValueChange = { glassOpacity = it },
                            valueRange = 0f..0.45f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF38BDF8))
                        )
                    }
                }
                PosterTab.CAHAYA -> {
                    Column {
                        Text("Sorotan Cahaya (${(lightIntensity * 100).toInt()}%)", color = Color.White, fontSize = 12.sp)
                        Slider(
                            value = lightIntensity,
                            onValueChange = { lightIntensity = it },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF38BDF8))
                        )
                    }
                }
                PosterTab.FILM -> {
                    Column {
                        Text("Vignette Film (${(filmVignette * 100).toInt()}%)", color = Color.White, fontSize = 12.sp)
                        Slider(
                            value = filmVignette,
                            onValueChange = { filmVignette = it },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF38BDF8))
                        )
                    }
                }
                PosterTab.TEKS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tampilkan Watermark Vortex", color = Color.White, fontSize = 13.sp)
                        Switch(
                            checked = showWatermark,
                            onCheckedChange = { showWatermark = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF38BDF8))
                        )
                    }
                }
                PosterTab.STIKER -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stickerLabels.forEachIndexed { idx, label ->
                            val active = stickerIndex == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) Color.White else Color.White.copy(alpha = 0.08f))
                                    .clickable { stickerIndex = idx }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(label, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                PosterTab.LAGU -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Tampilkan Nama Artis", color = Color.White, fontSize = 13.sp)
                        Switch(
                            checked = showArtist,
                            onCheckedChange = { showArtist = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF38BDF8))
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Bar Bawah (8 Tab Referensi)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PosterTab.entries.forEach { tab ->
                val active = tab == selectedTab
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) Color.White else Color.White.copy(alpha = 0.07f))
                        .border(0.8.dp, Color.White.copy(alpha = if (active) 0f else 0.12f), CircleShape)
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tab.label,
                        color = if (active) Color(0xFF050507) else Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
