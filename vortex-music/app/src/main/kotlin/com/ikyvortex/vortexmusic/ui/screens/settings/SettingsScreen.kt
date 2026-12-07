/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ikyvortex.innertube.YouTube
import com.ikyvortex.innertube.utils.parseCookieString
import com.ikyvortex.vortexmusic.BuildConfig
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.AccountChannelHandleKey
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.constants.AccountNameKey
import com.ikyvortex.vortexmusic.constants.AppLanguageKey
import com.ikyvortex.vortexmusic.constants.DataSyncIdKey
import com.ikyvortex.vortexmusic.constants.InnerTubeCookieKey
import com.ikyvortex.vortexmusic.constants.LockscreenLyricsEnabledKey
import com.ikyvortex.vortexmusic.constants.NewReleaseNotificationsEnabledKey
import com.ikyvortex.vortexmusic.constants.UseLoginForBrowse
import com.ikyvortex.vortexmusic.constants.VisitorDataKey
import com.ikyvortex.vortexmusic.constants.YtmSyncKey
import com.ikyvortex.vortexmusic.notifications.NewReleaseNotificationScheduler
import com.ikyvortex.vortexmusic.service.LockscreenLyricsBridge
import com.ikyvortex.vortexmusic.ui.component.AppLanguageDialog
import com.ikyvortex.vortexmusic.ui.component.IconButton
import com.ikyvortex.vortexmusic.ui.component.InfoLabel
import com.ikyvortex.vortexmusic.ui.component.Material3SettingsGroup
import com.ikyvortex.vortexmusic.ui.component.Material3SettingsItem
import com.ikyvortex.vortexmusic.ui.component.TextFieldDialog
import com.ikyvortex.vortexmusic.ui.theme.VortexObsidianGlass
import com.ikyvortex.vortexmusic.ui.utils.backToMain
import com.ikyvortex.vortexmusic.ui.utils.liquidGlassPill
import com.ikyvortex.vortexmusic.ui.utils.obsidianGlassSurface
import com.ikyvortex.vortexmusic.utils.AppLanguage
import com.ikyvortex.vortexmusic.utils.AppLanguageManager
import com.ikyvortex.vortexmusic.utils.rememberPreference
import com.ikyvortex.vortexmusic.viewmodels.AccountSettingsViewModel
import com.ikyvortex.vortexmusic.viewmodels.HomeViewModel

enum class SettingsTab(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
) {
    ALL(R.string.settings_tab_all, R.drawable.list),
    GENERAL(R.string.settings_section_general, R.drawable.tune),
    APPEARANCE(R.string.settings_section_ui, R.drawable.palette),
    PLAYER_CONTENT(R.string.settings_section_player_content, R.drawable.play),
    PRIVACY_STORAGE(R.string.settings_section_privacy_data, R.drawable.security),
    SYSTEM(R.string.settings_section_system, R.drawable.info),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    latestVersionName: String,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val isAndroid12OrLater = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val (accountNamePref, onAccountNameChange) = rememberPreference(AccountNameKey, "")
    val (accountEmail, onAccountEmailChange) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, onAccountChannelHandleChange) = rememberPreference(AccountChannelHandleKey, "")
    val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")
    val (visitorData, onVisitorDataChange) = rememberPreference(VisitorDataKey, "")
    val (dataSyncId, onDataSyncIdChange) = rememberPreference(DataSyncIdKey, "")

    val isLoggedIn = remember(innerTubeCookie, accountEmail) {
        accountEmail.isNotBlank() || "SAPISID" in parseCookieString(innerTubeCookie)
    }
    val (useLoginForBrowse, onUseLoginForBrowseChange) = rememberPreference(UseLoginForBrowse, true)
    val (ytmSync, onYtmSyncChange) = rememberPreference(YtmSyncKey, true)
    val (newReleaseNotifications, onNewReleaseNotificationsChange) = rememberPreference(NewReleaseNotificationsEnabledKey, true)

    val homeViewModel: HomeViewModel = hiltViewModel()
    val accountSettingsViewModel: AccountSettingsViewModel = hiltViewModel()
    val accountName by homeViewModel.accountName.collectAsState()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()

    var showTokenEditor by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(SettingsTab.ALL) }
    val contentScrollState = rememberScrollState()

    LaunchedEffect(selectedTab) {
        contentScrollState.scrollTo(0)
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(R.string.action_logout)) },
            text = { Text(stringResource(R.string.logout_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onAccountEmailChange("")
                        onAccountNameChange("")
                        onAccountChannelHandleChange("")
                        accountSettingsViewModel.logoutAndClearSyncedContent(context, onInnerTubeCookieChange)
                    }
                ) {
                    Text(stringResource(R.string.action_logout), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showTokenEditor) {
        val text = """
            ***INNERTUBE COOKIE*** =$innerTubeCookie
            ***VISITOR DATA*** =$visitorData
            ***DATASYNC ID*** =$dataSyncId
            ***ACCOUNT NAME*** =$accountNamePref
            ***ACCOUNT EMAIL*** =$accountEmail
            ***ACCOUNT CHANNEL HANDLE*** =$accountChannelHandle
        """.trimIndent()

        TextFieldDialog(
            initialTextFieldValue = TextFieldValue(text),
            onDone = { data ->
                var hasCookie = false
                data.split("\n").forEach { line ->
                    when {
                        line.startsWith("***INNERTUBE COOKIE*** =") -> {
                            onInnerTubeCookieChange(line.substringAfter("="))
                            hasCookie = true
                        }
                        line.startsWith("***VISITOR DATA*** =") -> onVisitorDataChange(line.substringAfter("="))
                        line.startsWith("***DATASYNC ID*** =") -> onDataSyncIdChange(line.substringAfter("="))
                        line.startsWith("***ACCOUNT NAME*** =") -> onAccountNameChange(line.substringAfter("="))
                        line.startsWith("***ACCOUNT EMAIL*** =") -> onAccountEmailChange(line.substringAfter("="))
                        line.startsWith("***ACCOUNT CHANNEL HANDLE*** =") -> onAccountChannelHandleChange(line.substringAfter("="))
                    }
                }
                if (!hasCookie && data.contains("SAPISID")) {
                    onInnerTubeCookieChange(data.trim())
                }
            },
            onDismiss = { showTokenEditor = false },
            singleLine = false,
            maxLines = 20,
            isInputValid = { input ->
                input.isNotBlank() && (input.contains("SAPISID") || input.contains("VISITOR DATA") || "SAPISID" in parseCookieString(input))
            },
            extraContent = {
                InfoLabel(text = stringResource(R.string.token_adv_login_description))
            }
        )
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cyanAccent = if (isDark) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep
    val fgPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val fgMuted = if (isDark) VortexObsidianGlass.MutedSlate else Color(0xFF475569)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
    ) {
        // Floating Vortex Obsidian Glass Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .obsidianGlassSurface(shape = CircleShape, accentCyan = true),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                            tint = if (isDark) VortexObsidianGlass.CyanNeonBright else VortexObsidianGlass.CyanNeonDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.45).sp
                    ),
                    color = fgPrimary,
                    maxLines = 1
                )
            }
        }

        // Bento-Grid + Grouped Menu dengan Staggered Slide-Up + Fade-In
        val logoTheme = com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme.current
        val bentoShape = RoundedCornerShape(22.dp)
        val cardBg = if (isDark) Color(0xFF131722).copy(alpha = 0.88f) else Color(0xFFF3F5FA)
        val cardBorder = if (isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.08f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(contentScrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // BENTO 1: Kartu Panjang Paling Atas — Logo Vortex Music + Nama Aplikasi + Versi
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(bentoShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF171C29), Color(0xFF0E121B))
                                } else {
                                    listOf(Color(0xFFF6F8FC), Color(0xFFECEFF6))
                                }
                            ),
                            bentoShape
                        )
                        .border(1.dp, cardBorder, bentoShape)
                        .clickable { navController.navigate("settings/about") }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        com.ikyvortex.vortexmusic.ui.component.VortexGlassLogoBadge(
                            logoTheme = logoTheme,
                            badgeSize = 46.dp,
                            cornerRadius = 14.dp,
                            isDarkSurface = isDark
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Vortex Music",
                                color = fgPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} • ${BuildConfig.ARCHITECTURE}",
                                color = fgMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(logoTheme.primaryColor.copy(alpha = 0.16f), CircleShape)
                            .border(0.8.dp, logoTheme.primaryColor.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (latestVersionName != BuildConfig.VERSION_NAME) "Update" else "Terbaru",
                            color = if (isDark) logoTheme.secondaryColor else logoTheme.primaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // BENTO 2: Kartu Lebar Penuh — "Tampilan" (Animasi, warna logo, cover berputar, getaran)
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(bentoShape)
                        .background(cardBg, bentoShape)
                        .border(1.dp, cardBorder, bentoShape)
                        .clickable { navController.navigate("settings/appearance") }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(logoTheme.primaryColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Tampilan",
                                tint = logoTheme.primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Tampilan",
                                color = fgPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Animasi, warna logo, cover berputar, getaran",
                                color = fgMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = fgMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // BENTO 3: 2 Kartu Sejajar (2 Kolom) — "Pemutaran" di kiri & "Ekualiser" di kanan
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Kiri: Pemutaran
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(bentoShape)
                            .background(cardBg, bentoShape)
                            .border(1.dp, cardBorder, bentoShape)
                            .clickable { navController.navigate("settings/player") }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(logoTheme.primaryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = "Pemutaran",
                                tint = logoTheme.primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Pemutaran",
                                color = fgPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "Audio, crossfade & lirik",
                                color = fgMuted,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Kanan: Ekualiser
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(bentoShape)
                            .background(cardBg, bentoShape)
                            .border(1.dp, cardBorder, bentoShape)
                            .clickable { navController.navigate("equalizer") }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(logoTheme.secondaryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = "Ekualiser",
                                tint = logoTheme.secondaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Ekualiser",
                                color = fgPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "Preset, bass & frekuensi",
                                color = fgMuted,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // BENTO 4: Kartu Lebar Penuh — "Akun & keamanan"
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(bentoShape)
                        .background(cardBg, bentoShape)
                        .border(1.dp, cardBorder, bentoShape)
                        .clickable {
                            if (isLoggedIn) navController.navigate("account")
                            else navController.navigate("login")
                        }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (isDark) 0.08f else 0.06f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!accountImageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = accountImageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Akun & keamanan",
                                    tint = fgPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Akun & keamanan",
                                color = fgPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isLoggedIn) {
                                    accountName.ifEmpty { accountNamePref }.ifEmpty { accountEmail.ifEmpty { "Terhubung" } }
                                } else {
                                    "Masuk, sinkronisasi & keamanan akun"
                                },
                                color = fgMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = fgMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // GRUP 1: Tampilan & Pemutaran
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 4) {
                BentoSettingsGroup(
                    title = "Tampilan & Pemutaran",
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    fgPrimary = fgPrimary,
                    fgMuted = fgMuted,
                    items = listOf(
                        Triple("Tema & Warna Logo", Icons.Rounded.Tune, { navController.navigate("settings/appearance/theme") }),
                        Triple("Konten & Bahasa", Icons.Rounded.Language, { navController.navigate("settings/content") }),
                        Triple("Alarm Musik", Icons.Rounded.Alarm, { navController.navigate("settings/alarm") }),
                        Triple("Integrasi (Discord / Last.fm)", Icons.Rounded.Extension, { navController.navigate("settings/integrations") })
                    )
                )
            }

            // GRUP 2: Akun & Data
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 5) {
                BentoSettingsGroup(
                    title = "Akun & Data",
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    fgPrimary = fgPrimary,
                    fgMuted = fgMuted,
                    items = listOf(
                        Triple("Cadangkan & Pulihkan", Icons.Rounded.Backup, { navController.navigate("settings/backup_restore") }),
                        Triple(
                            if (isLoggedIn) "Keluar dari Akun" else "Masuk dengan Token",
                            Icons.Rounded.AccountCircle,
                            {
                                if (isLoggedIn) showLogoutDialog = true else showTokenEditor = true
                            }
                        )
                    )
                )
            }

            // GRUP 3: Privasi & Penyimpanan
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 6) {
                BentoSettingsGroup(
                    title = "Privasi & Penyimpanan",
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    fgPrimary = fgPrimary,
                    fgMuted = fgMuted,
                    items = listOf(
                        Triple("Privasi", Icons.Rounded.Security, { navController.navigate("settings/privacy") }),
                        Triple("Penyimpanan & Cache", Icons.Rounded.Storage, { navController.navigate("settings/storage") })
                    )
                )
            }

            // GRUP 4: Sistem & Tentang
            com.ikyvortex.vortexmusic.ui.component.StaggeredSlideFade(index = 7) {
                BentoSettingsGroup(
                    title = "Sistem & Tentang",
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    fgPrimary = fgPrimary,
                    fgMuted = fgMuted,
                    items = listOf(
                        Triple("Pembaruan Aplikasi", Icons.Rounded.SystemUpdate, { navController.navigate("settings/updater") }),
                        Triple("Tentang Vortex Music", Icons.Rounded.Info, { navController.navigate("settings/about") })
                    )
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun BentoSettingsGroup(
    title: String,
    cardBg: Color,
    cardBorder: Color,
    fgPrimary: Color,
    fgMuted: Color,
    items: List<Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>>,
) {
    val groupShape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = fgMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape)
                .background(cardBg, groupShape)
                .border(1.dp, cardBorder, groupShape)
        ) {
            items.forEachIndexed { idx, (label, iconVec, onClick) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.07f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVec,
                                contentDescription = label,
                                tint = fgPrimary.copy(alpha = 0.90f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = label,
                            color = fgPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = fgMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (idx < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(0.8.dp)
                            .background(cardBorder)
                    )
                }
            }
        }
    }
}

private fun toggleLockscreenLyricsWithPermissionCheck(
    context: android.content.Context,
    enable: Boolean,
    onLockscreenLyricsChange: (Boolean) -> Unit,
) {
    onLockscreenLyricsChange(enable)
    if (enable && !LockscreenLyricsBridge.isAccessibilityServiceEnabled(context)) {
        Toast.makeText(
            context,
            context.getString(R.string.lockscreen_lyrics_enable_accessibility_toast),
            Toast.LENGTH_LONG
        ).show()
        runCatching {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun GeneralSettingsContent(
    navController: NavController,
    context: android.content.Context,
    isLoggedIn: Boolean,
    accountName: String,
    accountImageUrl: String?,
    accountEmail: String,
    accountChannelHandle: String,
    useLoginForBrowse: Boolean,
    onUseLoginForBrowseChange: (Boolean) -> Unit,
    ytmSync: Boolean,
    onYtmSyncChange: (Boolean) -> Unit,
    newReleaseNotifications: Boolean,
    onNewReleaseNotificationsChange: (Boolean) -> Unit,
    onShowTokenEditor: () -> Unit,
    onShowLogoutDialog: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cyanAccent = if (isDark) VortexObsidianGlass.CyanNeon else VortexObsidianGlass.CyanNeonDeep
    val fgPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val fgMuted = if (isDark) VortexObsidianGlass.MutedSlate else Color(0xFF475569)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1.35f)
                .obsidianGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    isHighlighted = isLoggedIn,
                    accentCyan = isLoggedIn
                )
                .drawBehind {
                    if (isDark) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    VortexObsidianGlass.CyanNeon.copy(alpha = if (isLoggedIn) 0.16f else 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.20f, size.height * 0.30f),
                                radius = size.width * 0.65f
                            ),
                            radius = size.width * 0.65f,
                            center = Offset(size.width * 0.20f, size.height * 0.30f)
                        )
                    }
                }
                .clickable {
                    if (isLoggedIn) navController.navigate("account")
                    else navController.navigate("login")
                }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoggedIn && accountImageUrl != null) {
                    AsyncImage(
                        model = accountImageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.2.dp, cyanAccent.copy(alpha = 0.65f), CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(cyanAccent.copy(alpha = if (isDark) 0.16f else 0.12f))
                            .border(0.9.dp, cyanAccent.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(if (isLoggedIn) R.drawable.account else R.drawable.login),
                            contentDescription = null,
                            tint = if (isDark) VortexObsidianGlass.CyanNeonBright else VortexObsidianGlass.CyanNeonDeep,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLoggedIn) accountName.ifEmpty { stringResource(R.string.account) } else stringResource(R.string.login),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        isLoggedIn && accountEmail.isNotEmpty() -> accountEmail
                        isLoggedIn && accountChannelHandle.isNotEmpty() -> accountChannelHandle
                        isLoggedIn -> stringResource(R.string.account_active)
                        else -> stringResource(R.string.sign_in_account)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = fgMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .obsidianGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentCyan = true
                )
                .drawBehind {
                    if (isDark) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    VortexObsidianGlass.CyanNeon.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.80f, size.height * 0.25f),
                                radius = size.width * 0.70f
                            ),
                            radius = size.width * 0.70f,
                            center = Offset(size.width * 0.80f, size.height * 0.25f)
                        )
                    }
                }
                .clickable { navController.navigate("settings/about") }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = "https://files.catbox.moe/21bgwe.jpg",
                    contentDescription = "Developer",
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.account),
                    error = painterResource(R.drawable.account),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.4.dp, cyanAccent.copy(alpha = 0.72f), CircleShape)
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.developer),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ɪᴋʏ ᴠᴏʀᴛᴇx",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) VortexObsidianGlass.CyanNeonBright else VortexObsidianGlass.CyanNeonDeep,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (isLoggedIn) {
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .obsidianGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    baseTint = Color(0xFFEF4444).copy(alpha = if (isDark) 0.12f else 0.08f)
                )
                .border(0.8.dp, Color(0xFFF87171).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .clickable(onClick = onShowLogoutDialog),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.action_logout),
                color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    var showDynamicIslandDialog by rememberSaveable { mutableStateOf(false) }
    var showAppLanguageDialog by rememberSaveable { mutableStateOf(false) }
    val (appLanguageCode, onAppLanguageCodeChange) = rememberPreference(
        key = AppLanguageKey,
        defaultValue = AppLanguage.DEFAULT.code,
    )
    val currentAppLanguage = remember(appLanguageCode) {
        AppLanguage.fromCode(appLanguageCode)
    }
    val (dynamicIslandEnabled, _) = rememberPreference(
        com.ikyvortex.vortexmusic.constants.DynamicIslandEnabledKey,
        defaultValue = false
    )
    val (dynamicIslandMode, _) = com.ikyvortex.vortexmusic.utils.rememberEnumPreference(
        com.ikyvortex.vortexmusic.constants.DynamicIslandModeKey,
        defaultValue = com.ikyvortex.vortexmusic.constants.DynamicIslandMode.KECIL
    )
    val (lockscreenLyricsEnabled, onLockscreenLyricsChange) = rememberPreference(
        LockscreenLyricsEnabledKey,
        defaultValue = false
    )

    if (showDynamicIslandDialog) {
        com.ikyvortex.vortexmusic.ui.component.DynamicIslandSettingsDialog(
            onDismiss = { showDynamicIslandDialog = false }
        )
    }

    if (showAppLanguageDialog) {
        AppLanguageDialog(
            currentLanguage = currentAppLanguage,
            onSelect = { selectedLanguage ->
                showAppLanguageDialog = false
                if (selectedLanguage != currentAppLanguage) {
                    AppLanguageManager.changeLanguage(
                        context = context,
                        language = selectedLanguage,
                        onPersistDataStore = onAppLanguageCodeChange,
                    )
                }
            },
            onDismiss = { showAppLanguageDialog = false },
        )
    }

    Material3SettingsGroup(
        title = stringResource(R.string.app_language),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.language),
                iconTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                title = { Text(stringResource(R.string.app_language)) },
                description = {
                    Text("${currentAppLanguage.nativeName} • ${stringResource(R.string.app_language_desc)}")
                },
                onClick = { showAppLanguageDialog = true }
            )
        )
    )

    Spacer(modifier = Modifier.height(10.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .obsidianGlassSurface(
                shape = RoundedCornerShape(22.dp),
                isHighlighted = dynamicIslandEnabled,
                accentCyan = dynamicIslandEnabled
            )
            .drawBehind {
                if (isDark) {
                    val glowTint = if (dynamicIslandEnabled) VortexObsidianGlass.CyanNeon else Color(0xFF34D399)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowTint.copy(alpha = if (dynamicIslandEnabled) 0.20f else 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.14f, size.height * 0.50f),
                            radius = size.height * 1.15f
                        ),
                        radius = size.height * 1.15f,
                        center = Offset(size.width * 0.14f, size.height * 0.50f)
                    )
                }
            }
            .clickable { showDynamicIslandDialog = true }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val islandAccent = if (dynamicIslandEnabled) {
                if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7)
            } else {
                if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(islandAccent.copy(alpha = if (isDark) 0.16f else 0.13f), CircleShape)
                    .border(0.8.dp, islandAccent.copy(alpha = if (isDark) 0.42f else 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.equalizer),
                    contentDescription = null,
                    tint = islandAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dynamic Island",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fgPrimary
                )
                val modeName = when (dynamicIslandMode) {
                    com.ikyvortex.vortexmusic.constants.DynamicIslandMode.BOLA -> stringResource(R.string.dynamic_island_mode_ball)
                    com.ikyvortex.vortexmusic.constants.DynamicIslandMode.KECIL -> stringResource(R.string.dynamic_island_mode_small)
                    com.ikyvortex.vortexmusic.constants.DynamicIslandMode.SEDANG -> stringResource(R.string.dynamic_island_mode_medium)
                }
                Text(
                    text = if (dynamicIslandEnabled) {
                        stringResource(R.string.dynamic_island_active_desc, modeName)
                    } else {
                        stringResource(R.string.dynamic_island_inactive_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = fgMuted
                )
            }

            Spacer(Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .obsidianGlassSurface(
                        shape = CircleShape,
                        isHighlighted = true,
                        accentCyan = true,
                        baseTint = cyanAccent.copy(alpha = if (isDark) 0.22f else 0.14f)
                    )
                    .clickable { showDynamicIslandDialog = true }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (dynamicIslandEnabled) stringResource(R.string.action_configure) else stringResource(R.string.enable),
                    color = if (isDark) Color(0xFFE0F2FE) else VortexObsidianGlass.CyanNeonDeep,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    val isServiceActive = LockscreenLyricsBridge.isAccessibilityServiceEnabled(context)

    Material3SettingsGroup(
        title = stringResource(R.string.lockscreen_section_title),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.lyrics),
                iconTint = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED),
                title = { Text(stringResource(R.string.lockscreen_lyrics_title)) },
                description = {
                    Text(
                        when {
                            lockscreenLyricsEnabled && isServiceActive -> stringResource(R.string.lockscreen_lyrics_active_desc)
                            lockscreenLyricsEnabled && !isServiceActive -> stringResource(R.string.lockscreen_lyrics_permission_desc)
                            else -> stringResource(R.string.lockscreen_lyrics_inactive_desc)
                        }
                    )
                },
                trailingContent = {
                    Switch(
                        checked = lockscreenLyricsEnabled,
                        onCheckedChange = { enabled ->
                            toggleLockscreenLyricsWithPermissionCheck(
                                context = context,
                                enable = enabled,
                                onLockscreenLyricsChange = onLockscreenLyricsChange
                            )
                        }
                    )
                },
                onClick = {
                    if (lockscreenLyricsEnabled && !isServiceActive) {
                        toggleLockscreenLyricsWithPermissionCheck(
                            context = context,
                            enable = true,
                            onLockscreenLyricsChange = onLockscreenLyricsChange
                        )
                    } else {
                        toggleLockscreenLyricsWithPermissionCheck(
                            context = context,
                            enable = !lockscreenLyricsEnabled,
                            onLockscreenLyricsChange = onLockscreenLyricsChange
                        )
                    }
                }
            )
        )
    )

    Spacer(modifier = Modifier.height(12.dp))

    Material3SettingsGroup(
        title = stringResource(R.string.account),
        items = buildList {
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.token),
                    iconTint = if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706),
                    title = { Text(stringResource(R.string.advanced_login)) },
                    description = {
                        Text(
                            if (isLoggedIn) stringResource(R.string.token_shown)
                            else stringResource(R.string.token_adv_login_description)
                        )
                    },
                    onClick = onShowTokenEditor
                )
            )
            if (isLoggedIn) {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.add_circle),
                        iconTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                        title = { Text(stringResource(R.string.more_content)) },
                        trailingContent = {
                            Switch(
                                checked = useLoginForBrowse,
                                onCheckedChange = {
                                    YouTube.useLoginForBrowse = it
                                    onUseLoginForBrowseChange(it)
                                }
                            )
                        },
                        onClick = {
                            val newVal = !useLoginForBrowse
                            YouTube.useLoginForBrowse = newVal
                            onUseLoginForBrowseChange(newVal)
                        }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.cached),
                        iconTint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
                        title = { Text(stringResource(R.string.yt_sync)) },
                        trailingContent = {
                            Switch(
                                checked = ytmSync,
                                onCheckedChange = onYtmSyncChange
                            )
                        },
                        onClick = { onYtmSyncChange(!ytmSync) }
                    )
                )
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.notification),
                        iconTint = if (isDark) Color(0xFFF9A8D4) else Color(0xFFDB2777),
                        title = { Text(stringResource(R.string.new_release_notifications)) },
                        trailingContent = {
                            Switch(
                                checked = newReleaseNotifications,
                                onCheckedChange = { enabled ->
                                    onNewReleaseNotificationsChange(enabled)
                                    if (enabled) {
                                        NewReleaseNotificationScheduler.schedule(context)
                                    } else {
                                        NewReleaseNotificationScheduler.cancel(context)
                                    }
                                }
                            )
                        },
                        onClick = {
                            val enabled = !newReleaseNotifications
                            onNewReleaseNotificationsChange(enabled)
                            if (enabled) {
                                NewReleaseNotificationScheduler.schedule(context)
                            } else {
                                NewReleaseNotificationScheduler.cancel(context)
                            }
                        }
                    )
                )
            }
        }
    )

    Spacer(modifier = Modifier.height(16.dp))

    Material3SettingsGroup(
        title = stringResource(R.string.integrations),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.discord),
                iconTint = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                title = { Text(stringResource(R.string.discord_integration)) },
                description = { Text(stringResource(R.string.discord_integration_desc)) },
                onClick = { navController.navigate("settings/integrations/discord") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.music_note),
                iconTint = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                title = { Text(stringResource(R.string.lastfm_integration)) },
                description = { Text(stringResource(R.string.lastfm_integration_desc)) },
                onClick = { navController.navigate("settings/integrations/lastfm") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.group),
                iconTint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
                title = { Text(stringResource(R.string.listen_together)) },
                description = { Text(stringResource(R.string.listen_together_description)) },
                onClick = { navController.navigate("settings/integrations/listen_together") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.integration),
                iconTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                title = { Text(stringResource(R.string.integrations)) },
                description = { Text(stringResource(R.string.integrations_manage_desc)) },
                onClick = { navController.navigate("settings/integrations") }
            )
        )
    )
}

@Composable
private fun AppearanceSettingsContent(
    navController: NavController
) {
    val context = LocalContext.current
    var showDynamicIslandDialog by rememberSaveable { mutableStateOf(false) }
    var showAppLanguageDialog by rememberSaveable { mutableStateOf(false) }
    val (appLanguageCode, onAppLanguageCodeChange) = rememberPreference(
        key = AppLanguageKey,
        defaultValue = AppLanguage.DEFAULT.code,
    )
    val currentAppLanguage = remember(appLanguageCode) {
        AppLanguage.fromCode(appLanguageCode)
    }
    val (dynamicIslandEnabled, _) = rememberPreference(
        com.ikyvortex.vortexmusic.constants.DynamicIslandEnabledKey,
        defaultValue = false
    )
    val (dynamicIslandMode, _) = com.ikyvortex.vortexmusic.utils.rememberEnumPreference(
        com.ikyvortex.vortexmusic.constants.DynamicIslandModeKey,
        defaultValue = com.ikyvortex.vortexmusic.constants.DynamicIslandMode.KECIL
    )
    val (lockscreenLyricsEnabled, onLockscreenLyricsChange) = rememberPreference(
        LockscreenLyricsEnabledKey,
        defaultValue = false
    )

    if (showDynamicIslandDialog) {
        com.ikyvortex.vortexmusic.ui.component.DynamicIslandSettingsDialog(
            onDismiss = { showDynamicIslandDialog = false }
        )
    }

    if (showAppLanguageDialog) {
        AppLanguageDialog(
            currentLanguage = currentAppLanguage,
            onSelect = { selectedLanguage ->
                showAppLanguageDialog = false
                if (selectedLanguage != currentAppLanguage) {
                    AppLanguageManager.changeLanguage(
                        context = context,
                        language = selectedLanguage,
                        onPersistDataStore = onAppLanguageCodeChange,
                    )
                }
            },
            onDismiss = { showAppLanguageDialog = false },
        )
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Material3SettingsGroup(
        title = stringResource(R.string.app_language),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.language),
                iconTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                title = { Text(stringResource(R.string.app_language)) },
                description = {
                    Text("${currentAppLanguage.nativeName} • ${stringResource(R.string.app_language_desc)}")
                },
                onClick = { showAppLanguageDialog = true }
            )
        )
    )

    Spacer(modifier = Modifier.height(10.dp))

    Material3SettingsGroup(
        title = stringResource(R.string.settings_section_ui),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.equalizer),
                iconTint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
                title = { Text("Dynamic Island") },
                description = {
                    val modeLabel = when (dynamicIslandMode) {
                        com.ikyvortex.vortexmusic.constants.DynamicIslandMode.BOLA -> stringResource(R.string.dynamic_island_mode_ball)
                        com.ikyvortex.vortexmusic.constants.DynamicIslandMode.KECIL -> stringResource(R.string.dynamic_island_mode_small)
                        com.ikyvortex.vortexmusic.constants.DynamicIslandMode.SEDANG -> stringResource(R.string.dynamic_island_mode_medium)
                    }
                    Text(
                        if (dynamicIslandEnabled) {
                            stringResource(R.string.dynamic_island_active_desc, modeLabel)
                        } else {
                            stringResource(R.string.dynamic_island_inactive_detail_desc)
                        }
                    )
                },
                onClick = { showDynamicIslandDialog = true }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.lyrics),
                iconTint = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED),
                title = { Text(stringResource(R.string.lockscreen_lyrics_title)) },
                description = {
                    Text(
                        if (lockscreenLyricsEnabled) stringResource(R.string.lockscreen_lyrics_active_short)
                        else stringResource(R.string.lockscreen_lyrics_inactive_short)
                    )
                },
                trailingContent = {
                    Switch(
                        checked = lockscreenLyricsEnabled,
                        onCheckedChange = { enabled ->
                            toggleLockscreenLyricsWithPermissionCheck(
                                context = context,
                                enable = enabled,
                                onLockscreenLyricsChange = onLockscreenLyricsChange
                            )
                        }
                    )
                },
                onClick = {
                    toggleLockscreenLyricsWithPermissionCheck(
                        context = context,
                        enable = !lockscreenLyricsEnabled,
                        onLockscreenLyricsChange = onLockscreenLyricsChange
                    )
                }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.palette),
                iconTint = if (isDark) Color(0xFFF9A8D4) else Color(0xFFDB2777),
                title = { Text(stringResource(R.string.appearance)) },
                description = { Text(stringResource(R.string.appearance_settings_desc)) },
                onClick = { navController.navigate("settings/appearance") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.palette),
                iconTint = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0D9488),
                title = { Text(stringResource(R.string.theme)) },
                description = { Text(stringResource(R.string.theme_desc)) },
                onClick = { navController.navigate("settings/appearance/theme") }
            )
        )
    )
}

@Composable
private fun PlayerContentSettingsContent(
    navController: NavController
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var showCrossfadeDialog by rememberSaveable { mutableStateOf(false) }
    val (crossfadeEnabled, _) = rememberPreference(
        com.ikyvortex.vortexmusic.constants.CrossfadeEnabledKey,
        defaultValue = false
    )
    val (crossfadeDuration, _) = rememberPreference(
        com.ikyvortex.vortexmusic.constants.CrossfadeDurationKey,
        defaultValue = 5f
    )

    if (showCrossfadeDialog) {
        CrossfadeSettingsDialog(
            onDismiss = { showCrossfadeDialog = false }
        )
    }

    Material3SettingsGroup(
        title = stringResource(R.string.settings_section_player_content),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.play),
                iconTint = if (isDark) Color(0xFF67E8F9) else Color(0xFF0891B2),
                title = { Text(stringResource(R.string.player_and_audio)) },
                description = { Text(stringResource(R.string.player_audio_settings_desc)) },
                onClick = { navController.navigate("settings/player") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.linear_scale),
                iconTint = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                title = { Text(stringResource(R.string.crossfade)) },
                description = {
                    Text(
                        if (crossfadeEnabled) {
                            stringResource(
                                R.string.crossfade_active_desc,
                                crossfadeDuration.toInt(),
                                stringResource(R.string.crossfade_desc)
                            )
                        } else {
                            stringResource(R.string.crossfade_desc)
                        }
                    )
                },
                onClick = { showCrossfadeDialog = true }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.language),
                iconTint = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0D9488),
                title = { Text(stringResource(R.string.content)) },
                description = { Text(stringResource(R.string.content_settings_desc)) },
                onClick = { navController.navigate("settings/content") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.translate),
                iconTint = if (isDark) Color(0xFFD8B4FE) else Color(0xFF9333EA),
                title = { Text(stringResource(R.string.ai_lyrics_translation)) },
                description = { Text(stringResource(R.string.ai_lyrics_settings_desc)) },
                onClick = { navController.navigate("settings/ai") }
            )
        )
    )
}

@Composable
private fun PrivacyStorageSettingsContent(
    navController: NavController
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Material3SettingsGroup(
        title = stringResource(R.string.settings_section_privacy_data),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.security),
                iconTint = if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706),
                title = { Text(stringResource(R.string.privacy)) },
                description = { Text(stringResource(R.string.privacy_settings_desc)) },
                onClick = { navController.navigate("settings/privacy") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.storage),
                iconTint = if (isDark) Color(0xFF93C5FD) else Color(0xFF2563EB),
                title = { Text(stringResource(R.string.storage)) },
                description = { Text(stringResource(R.string.storage_settings_desc)) },
                onClick = { navController.navigate("settings/storage") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.restore),
                iconTint = if (isDark) Color(0xFF86EFAC) else Color(0xFF16A34A),
                title = { Text(stringResource(R.string.backup_restore)) },
                description = { Text(stringResource(R.string.backup_restore_settings_desc)) },
                onClick = { navController.navigate("settings/backup_restore") }
            )
        )
    )
}

@Composable
private fun SystemSettingsContent(
    navController: NavController,
    context: android.content.Context,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    isAndroid12OrLater: Boolean,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Material3SettingsGroup(
        title = stringResource(R.string.settings_section_system),
        items = buildList {
            if (isAndroid12OrLater) {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.link),
                        iconTint = if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5),
                        title = { Text(stringResource(R.string.default_links)) },
                        description = { Text(stringResource(R.string.default_links_desc)) },
                        onClick = {
                            try {
                                val intent = Intent(
                                    Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                                    "package:${context.packageName}".toUri()
                                )
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    R.string.open_app_settings_error,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    )
                )
            }
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.update),
                    iconTint = if (isDark) Color(0xFF6EE7B7) else Color(0xFF059669),
                    title = { Text(stringResource(R.string.updater)) },
                    description = { Text(stringResource(R.string.updater_settings_desc)) },
                    onClick = { navController.navigate("settings/updater") }
                )
            )
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.info),
                    iconTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                    title = { Text(stringResource(R.string.developer_and_about)) },
                    description = { Text(stringResource(R.string.developer_and_about_desc)) },
                    onClick = { navController.navigate("settings/about") }
                )
            )
        }
    )
}
