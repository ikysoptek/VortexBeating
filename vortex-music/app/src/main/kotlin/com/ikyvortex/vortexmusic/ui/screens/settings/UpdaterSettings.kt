/**
 * Vortex Music Project (C) 2026
 */

package com.ikyvortex.vortexmusic.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.ikyvortex.vortexmusic.BuildConfig
import com.ikyvortex.vortexmusic.LocalPlayerAwareWindowInsets
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.CheckForUpdatesKey
import com.ikyvortex.vortexmusic.ui.component.IconButton
import com.ikyvortex.vortexmusic.ui.component.Material3SettingsGroup
import com.ikyvortex.vortexmusic.ui.component.Material3SettingsItem
import com.ikyvortex.vortexmusic.ui.utils.backToMain
import com.ikyvortex.vortexmusic.utils.AppLocaleManager.localized
import com.ikyvortex.vortexmusic.utils.ReleaseInfo
import com.ikyvortex.vortexmusic.utils.Updater
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdaterScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val (checkForUpdates, onCheckForUpdatesChange) = rememberPreference(CheckForUpdatesKey, true)

    var isChecking by remember { mutableStateOf(false) }
    var checkedUpdateInfo by remember { mutableStateOf<ReleaseInfo?>(Updater.getCachedLatestRelease()) }
    var updateAvailable by remember {
        mutableStateOf(
            checkedUpdateInfo?.let { Updater.isUpdateAvailable(BuildConfig.VERSION_NAME, it.versionName) } ?: false
        )
    }
    var hasCheckedOnce by remember { mutableStateOf(checkedUpdateInfo != null) }
    var checkError by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    fun openReleaseUrl(release: ReleaseInfo) {
        val targetUrl = Updater.getDownloadUrlForCurrentVariant(release)
            ?: "https://github.com/ikysoptek/VortexBeating/releases"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
        }
    }

    fun performManualCheck() {
        coroutineScope.launch {
            isChecking = true
            checkError = null
            Updater.checkForUpdate(forceRefresh = true)
                .onSuccess { (info, hasUpdate) ->
                    checkedUpdateInfo = info
                    updateAvailable = hasUpdate
                    hasCheckedOnce = true
                    if (hasUpdate && info != null) {
                        showUpdateDialog = true
                    }
                }
                .onFailure {
                    checkError = it.message ?: localized("Failed to check for updates", "Gagal memeriksa pembaruan")
                }
            isChecking = false
        }
    }

    if (showUpdateDialog && checkedUpdateInfo != null && updateAvailable) {
        val info = checkedUpdateInfo!!
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = {
                Text(
                    localized(
                        "Update Available: ${info.versionName}",
                        "Pembaruan Tersedia: ${info.versionName}"
                    )
                )
            },
            text = {
                Text(
                    info.description.ifBlank {
                        localized(
                            "A new version of Vortex Music is available.",
                            "Versi baru Vortex Music tersedia di GitHub Releases."
                        )
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUpdateDialog = false
                        openReleaseUrl(info)
                    }
                ) {
                    Text(localized("Download", "Unduh"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text(localized("Later", "Nanti"))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )

        Spacer(Modifier.height(4.dp))

        // Current Version Info
        Material3SettingsGroup(
            title = localized("Current Version", "Versi Saat Ini"),
            items = listOf(
                Material3SettingsItem(
                    title = {
                        Text(
                            localized(
                                "Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                "Versi: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                            )
                        )
                    },
                    description = {
                        val arch = BuildConfig.ARCHITECTURE
                        val variant = when {
                            BuildConfig.CAST_AVAILABLE -> "GMS"
                            arch != "universal" -> "Standalone"
                            else -> "FOSS"
                        }
                        Text("$arch - $variant")
                    }
                )
            )
        )

        Spacer(Modifier.height(16.dp))

        // Auto Update Settings
        Material3SettingsGroup(
            title = localized("Update Settings", "Pengaturan Pembaruan"),
            items = listOf(
                Material3SettingsItem(
                    title = { Text(stringResource(R.string.check_for_updates)) },
                    description = {
                        Text(
                            localized(
                                "Automatically check for the latest version when the app opens",
                                "Periksa versi terbaru secara otomatis saat aplikasi dibuka"
                            )
                        )
                    },
                    icon = painterResource(R.drawable.update),
                    trailingContent = {
                        Switch(
                            checked = checkForUpdates,
                            onCheckedChange = onCheckForUpdatesChange
                        )
                    },
                    onClick = { onCheckForUpdatesChange(!checkForUpdates) }
                )
            )
        )

        Spacer(Modifier.height(16.dp))

        // Manual Check
        Material3SettingsGroup(
            title = localized("Check for Updates", "Periksa Pembaruan"),
            items = buildList {
                add(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.refresh),
                        title = {
                            when {
                                isChecking -> Text(localized("Checking for updates...", "Memeriksa pembaruan..."))
                                updateAvailable && checkedUpdateInfo != null ->
                                    Text(
                                        localized(
                                            "Latest version ${checkedUpdateInfo!!.versionName}",
                                            "Versi terbaru ${checkedUpdateInfo!!.versionName}"
                                        )
                                    )
                                hasCheckedOnce -> Text(localized("App is up to date", "Aplikasi sudah versi terbaru"))
                                else -> Text(localized("Check for Updates", "Periksa Pembaruan"))
                            }
                        },
                        description = if (updateAvailable && checkedUpdateInfo != null) {
                            {
                                Text(
                                    checkedUpdateInfo!!.description.ifBlank {
                                        localized(
                                            "Tap to view update details",
                                            "Ketuk untuk melihat detail pembaruan"
                                        )
                                    }
                                )
                            }
                        } else {
                            null
                        },
                        trailingContent = {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.padding(end = 16.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (updateAvailable) {
                                Icon(
                                    painter = painterResource(R.drawable.download),
                                    contentDescription = localized("Update available", "Pembaruan tersedia"),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        onClick = {
                            if (!isChecking) {
                                if (updateAvailable && checkedUpdateInfo != null) {
                                    showUpdateDialog = true
                                } else {
                                    performManualCheck()
                                }
                            }
                        }
                    )
                )

                if (updateAvailable) {
                    add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.refresh),
                            title = { Text(localized("Check Again", "Periksa Ulang")) },
                            onClick = { if (!isChecking) performManualCheck() }
                        )
                    )
                }
            }
        )

        checkError?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        Spacer(Modifier.height(32.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.updater)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        }
    )
}
