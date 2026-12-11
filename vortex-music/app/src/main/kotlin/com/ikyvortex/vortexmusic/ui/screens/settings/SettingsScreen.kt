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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ikyvortex.innertube.YouTube
import com.ikyvortex.innertube.utils.parseCookieString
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
import com.ikyvortex.vortexmusic.ui.utils.backToMain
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
    ) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings)) },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = null
                    )
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = {
                        Text(
                            text = stringResource(tab.titleRes),
                            fontWeight = if (selectedTab == tab) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(tab.iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    border = null
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(contentScrollState)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            when (selectedTab) {
                SettingsTab.GENERAL -> {
                    GeneralSettingsContent(
                        navController = navController,
                        context = context,
                        isLoggedIn = isLoggedIn,
                        accountName = accountName.ifEmpty { accountNamePref },
                        accountImageUrl = accountImageUrl,
                        accountEmail = accountEmail,
                        accountChannelHandle = accountChannelHandle,
                        useLoginForBrowse = useLoginForBrowse,
                        onUseLoginForBrowseChange = onUseLoginForBrowseChange,
                        ytmSync = ytmSync,
                        onYtmSyncChange = onYtmSyncChange,
                        newReleaseNotifications = newReleaseNotifications,
                        onNewReleaseNotificationsChange = onNewReleaseNotificationsChange,
                        onShowTokenEditor = { showTokenEditor = true },
                        onShowLogoutDialog = { showLogoutDialog = true }
                    )
                }

                SettingsTab.APPEARANCE -> {
                    AppearanceSettingsContent(navController = navController)
                }

                SettingsTab.PLAYER_CONTENT -> {
                    PlayerContentSettingsContent(navController = navController)
                }

                SettingsTab.PRIVACY_STORAGE -> {
                    PrivacyStorageSettingsContent(navController = navController)
                }

                SettingsTab.SYSTEM -> {
                    SystemSettingsContent(
                        navController = navController,
                        context = context,
                        uriHandler = uriHandler,
                        isAndroid12OrLater = isAndroid12OrLater
                    )
                }

                SettingsTab.ALL -> {
                    GeneralSettingsContent(
                        navController = navController,
                        context = context,
                        isLoggedIn = isLoggedIn,
                        accountName = accountName.ifEmpty { accountNamePref },
                        accountImageUrl = accountImageUrl,
                        accountEmail = accountEmail,
                        accountChannelHandle = accountChannelHandle,
                        useLoginForBrowse = useLoginForBrowse,
                        onUseLoginForBrowseChange = onUseLoginForBrowseChange,
                        ytmSync = ytmSync,
                        onYtmSyncChange = onYtmSyncChange,
                        newReleaseNotifications = newReleaseNotifications,
                        onNewReleaseNotificationsChange = onNewReleaseNotificationsChange,
                        onShowTokenEditor = { showTokenEditor = true },
                        onShowLogoutDialog = { showLogoutDialog = true }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AppearanceSettingsContent(navController = navController)

                    Spacer(modifier = Modifier.height(16.dp))

                    PlayerContentSettingsContent(navController = navController)

                    Spacer(modifier = Modifier.height(16.dp))

                    PrivacyStorageSettingsContent(navController = navController)

                    Spacer(modifier = Modifier.height(16.dp))

                    SystemSettingsContent(
                        navController = navController,
                        context = context,
                        uriHandler = uriHandler,
                        isAndroid12OrLater = isAndroid12OrLater
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier
                .weight(1.35f)
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    if (isLoggedIn) navController.navigate("account")
                    else navController.navigate("login")
                },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            )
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
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(if (isLoggedIn) R.drawable.account else R.drawable.login),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLoggedIn) accountName.ifEmpty { stringResource(R.string.account) } else stringResource(R.string.login),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Card(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable { navController.navigate("settings/about") },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            )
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
                        .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.developer),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ɪᴋʏ ᴠᴏʀᴛᴇx",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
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
        OutlinedButton(
            onClick = onShowLogoutDialog,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(stringResource(R.string.action_logout))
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
                title = { Text(stringResource(R.string.app_language)) },
                description = {
                    Text("${currentAppLanguage.nativeName} • ${stringResource(R.string.app_language_desc)}")
                },
                onClick = { showAppLanguageDialog = true }
            )
        )
    )

    Spacer(modifier = Modifier.height(10.dp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { showDynamicIslandDialog = true },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dynamicIslandEnabled) {
                Color(0xFF1DB954).copy(alpha = 0.16f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1DB954).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.equalizer),
                    contentDescription = null,
                    tint = Color(0xFF1DB954),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dynamic Island",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(12.dp))

            Button(
                onClick = { showDynamicIslandDialog = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (dynamicIslandEnabled) stringResource(R.string.action_configure) else stringResource(R.string.enable),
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
                title = { Text(stringResource(R.string.discord_integration)) },
                description = { Text(stringResource(R.string.discord_integration_desc)) },
                onClick = { navController.navigate("settings/integrations/discord") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.music_note),
                title = { Text(stringResource(R.string.lastfm_integration)) },
                description = { Text(stringResource(R.string.lastfm_integration_desc)) },
                onClick = { navController.navigate("settings/integrations/lastfm") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.group),
                title = { Text(stringResource(R.string.listen_together)) },
                description = { Text(stringResource(R.string.listen_together_description)) },
                onClick = { navController.navigate("settings/integrations/listen_together") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.integration),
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

    Material3SettingsGroup(
        title = stringResource(R.string.app_language),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.language),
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
                title = { Text(stringResource(R.string.appearance)) },
                description = { Text(stringResource(R.string.appearance_settings_desc)) },
                onClick = { navController.navigate("settings/appearance") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.palette),
                title = { Text(stringResource(R.string.theme)) },
                description = { Text(stringResource(R.string.theme_desc)) },
                onClick = { navController.navigate("settings/appearance/theme") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.palette),
                title = { Text("Theme Logo") },
                description = { Text("Ubah gaya ikon aplikasi Vortex Music di beranda HP") },
                onClick = { navController.navigate("settings/logo_theme") }
            )
        )
    )
}

@Composable
private fun PlayerContentSettingsContent(
    navController: NavController
) {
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
                title = { Text(stringResource(R.string.player_and_audio)) },
                description = { Text(stringResource(R.string.player_audio_settings_desc)) },
                onClick = { navController.navigate("settings/player") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.linear_scale),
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
                title = { Text(stringResource(R.string.content)) },
                description = { Text(stringResource(R.string.content_settings_desc)) },
                onClick = { navController.navigate("settings/content") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.translate),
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
    Material3SettingsGroup(
        title = stringResource(R.string.settings_section_privacy_data),
        items = listOf(
            Material3SettingsItem(
                icon = painterResource(R.drawable.security),
                title = { Text(stringResource(R.string.privacy)) },
                description = { Text(stringResource(R.string.privacy_settings_desc)) },
                onClick = { navController.navigate("settings/privacy") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.storage),
                title = { Text(stringResource(R.string.storage)) },
                description = { Text(stringResource(R.string.storage_settings_desc)) },
                onClick = { navController.navigate("settings/storage") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.palette),
                title = { Text("Tampilan") },
                description = { Text("Mode terang/gelap, tema, dan ikon") },
                onClick = { navController.navigate("settings/display") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.storage),
                title = { Text("Data") },
                description = { Text("Pemakaian penyimpanan, cache, cadangan") },
                onClick = { navController.navigate("settings/data") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.speed),
                title = { Text("Performa") },
                description = { Text("Mode efek visual dan tes ponsel") },
                onClick = { navController.navigate("settings/performance") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.lyrics),
                title = { Text("Lirik") },
                description = { Text("Susunan, ukuran, dan perilaku lirik") },
                onClick = { navController.navigate("settings/lyrics_style") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.tune),
                title = { Text("Dynamic Island dan widget") },
                description = { Text("Kapsul lirik, preset, letak, dan widget") },
                onClick = { navController.navigate("settings/island") }
            ),
            Material3SettingsItem(
                icon = painterResource(R.drawable.restore),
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
    Material3SettingsGroup(
        title = stringResource(R.string.settings_section_system),
        items = buildList {
            if (isAndroid12OrLater) {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.link),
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
                    title = { Text(stringResource(R.string.updater)) },
                    description = { Text(stringResource(R.string.updater_settings_desc)) },
                    onClick = { navController.navigate("settings/updater") }
                )
            )
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.info),
                    title = { Text(stringResource(R.string.developer_and_about)) },
                    description = { Text(stringResource(R.string.developer_and_about_desc)) },
                    onClick = { navController.navigate("settings/about") }
                )
            )
        }
    )
}
