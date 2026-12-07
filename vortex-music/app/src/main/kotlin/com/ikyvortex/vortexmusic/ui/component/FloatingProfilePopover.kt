/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.LocalDatabase
import com.ikyvortex.vortexmusic.constants.ProfileLocalAvatarUriV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalHandleV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalNameV2Key
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import com.ikyvortex.vortexmusic.utils.rememberPreference

/**
 * Kartu popover kaca gelap melayang (Floating Glass Card) di bagian atas layar
 * saat Avatar Profil di Top Bar diketuk.
 */
@Composable
fun FloatingProfilePopover(
    visible: Boolean,
    accountImageUrl: String?,
    onDismiss: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogoThemes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoTheme = LocalAppLogoTheme.current
    val database = LocalDatabase.current

    val (localName, _) = rememberPreference(ProfileLocalNameV2Key, defaultValue = "")
    val (localHandle, _) = rememberPreference(ProfileLocalHandleV2Key, defaultValue = "")
    val (localAvatarUri, _) = rememberPreference(ProfileLocalAvatarUriV2Key, defaultValue = "")

    val likedCount by remember(database) {
        database.likedSongsCount()
    }.collectAsState(initial = 0)

    val historyCount by remember(database) {
        database.getUniqueSongCountInRange(0L, Long.MAX_VALUE)
    }.collectAsState(initial = 0)

    val displayName = localName.ifBlank { "Pengguna Vortex" }
    val avatarModel = localAvatarUri.ifBlank { accountImageUrl.orEmpty() }

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim gelap tipis untuk menutup popover saat area luar diketuk
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Floating Glass Card di bagian atas dengan animasi spring halus
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(180)) +
                scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.90f, 0.0f),
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) +
                slideInVertically(
                    initialOffsetY = { -it / 5 },
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
            exit = fadeOut(tween(150)) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.90f, 0.0f),
                    animationSpec = tween(150)
                ) +
                slideOutVertically(
                    targetOffsetY = { -it / 6 },
                    animationSpec = tween(150)
                ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val cardShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(cardShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF141821).copy(alpha = 0.94f),
                                Color(0xFF0A0D13).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                logoTheme.glowColor.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.30f),
                                logoTheme.primaryColor.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        ),
                        shape = cardShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Header: Logo Vortex + Tombol Tutup (X)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    VortexTopBarBrand(
                        logoTheme = logoTheme,
                        compact = true
                    )

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 2. Kartu Profil User (Avatar + Nama + Jumlah Favorit / Riwayat)
                val profileShape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(profileShape)
                        .background(Color.White.copy(alpha = 0.055f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), profileShape)
                        .clickable {
                            onDismiss()
                            onOpenProfile()
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(
                                width = 1.4.dp,
                                brush = logoTheme.logoBrush(),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarModel.isNotBlank()) {
                            AsyncImage(
                                model = avatarModel,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = displayName,
                                tint = Color(0xFFE2E8F0),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp
                            ),
                            color = Color(0xFFF8FAFC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (localHandle.isNotBlank()) {
                            Text(
                                text = if (localHandle.startsWith("@")) localHandle else "@$localHandle",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = logoTheme.primaryColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$likedCount Favorit",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFCBD5E1)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = logoTheme.secondaryColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$historyCount Riwayat",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 3. Tombol Aksi: Pengaturan & Tema Logo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val btnShape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(btnShape)
                            .background(logoTheme.primaryColor.copy(alpha = 0.16f))
                            .border(
                                width = 1.dp,
                                color = logoTheme.primaryColor.copy(alpha = 0.36f),
                                shape = btnShape
                            )
                            .clickable {
                                onDismiss()
                                onOpenSettings()
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan",
                            tint = Color(0xFFF8FAFC),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pengaturan",
                            color = Color(0xFFF8FAFC),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(btnShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(
                                width = 0.9.dp,
                                color = Color.White.copy(alpha = 0.14f),
                                shape = btnShape
                            )
                            .clickable {
                                onDismiss()
                                onOpenLogoThemes()
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(logoTheme.logoBrush())
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Tema Logo",
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
