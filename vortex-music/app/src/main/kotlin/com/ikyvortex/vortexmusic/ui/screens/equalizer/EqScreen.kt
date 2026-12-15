package com.ikyvortex.vortexmusic.ui.screens.equalizer

import android.annotation.SuppressLint
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.session.PlaybackState
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ikyvortex.vortexmusic.LocalPlayerConnection
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.EqBand14000HzKey
import com.ikyvortex.vortexmusic.constants.EqBand230HzKey
import com.ikyvortex.vortexmusic.constants.EqBand3600HzKey
import com.ikyvortex.vortexmusic.constants.EqBand60HzKey
import com.ikyvortex.vortexmusic.constants.EqBand910HzKey
import com.ikyvortex.vortexmusic.constants.EqBassBoostKey
import com.ikyvortex.vortexmusic.constants.EqEnabledKey
import com.ikyvortex.vortexmusic.constants.EqPresetKey
import com.ikyvortex.vortexmusic.eq.data.SavedEQProfile
import com.ikyvortex.vortexmusic.ui.theme.LocalAppLogoTheme
import com.ikyvortex.vortexmusic.utils.rememberPreference
import timber.log.Timber
import kotlin.math.roundToInt

/**
 * EQ Screen - Manage and select EQ profiles
 */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun EqScreen(
    viewModel: EQViewModel = hiltViewModel(),
    playbackState: PlaybackState? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current

    var showError by remember { mutableStateOf<String?>(null) }

    // Activity result launcher for system equalizer
    val activityResultLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    // File picker for custom EQ import
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val contentResolver = context.contentResolver

                // Extract file name from URI
                var fileName = "custom_eq.txt"
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val displayNameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (displayNameIndex >= 0) {
                            val name = cursor.getString(displayNameIndex)
                            if (!name.isNullOrBlank()) {
                                fileName = name
                            }
                        }
                    }
                }

                val inputStream = contentResolver.openInputStream(uri)

                if (inputStream != null) {
                    viewModel.importCustomProfile(
                        fileName = fileName,
                        inputStream = inputStream,
                        onSuccess = {
                            Timber.d("Custom EQ profile imported successfully: $fileName")
                        },
                        onError = { error ->
                            Timber.d("Error: Unable to import Custom EQ profile: $fileName")
                            showError = context.getString(R.string.import_error_title) + ": " + error.message
                        })
                } else {
                    showError = context.getString(R.string.error_file_read)
                }
            } catch (e: Exception) {
                showError = context.getString(R.string.error_file_open, e.message)
            }
        }
    }

    EqScreenContent(
        profiles = state.profiles,
        activeProfileId = state.activeProfileId,
        onProfileSelected = { viewModel.selectProfile(it) },
        onImportCustomEQ = {
            // Launch file picker for .txt files
            filePickerLauncher.launch("text/plain")
        },
        onOpenSystemEqualizer = {
            playerConnection?.let { connection ->
                val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                    putExtra(
                        AudioEffect.EXTRA_AUDIO_SESSION,
                        connection.player.audioSessionId
                    )
                    putExtra(
                        AudioEffect.EXTRA_PACKAGE_NAME,
                        context.packageName
                    )
                    putExtra(
                        AudioEffect.EXTRA_CONTENT_TYPE,
                        AudioEffect.CONTENT_TYPE_MUSIC
                    )
                }
                if (intent.resolveActivity(context.packageManager) != null) {
                    activityResultLauncher.launch(intent)
                }
            }
        },
        onDeleteProfile = { viewModel.deleteProfile(it) }
    )

    // Error dialog
    if (showError != null) {
        AlertDialog(
            onDismissRequest = { showError = null },
            title = {
                Text(stringResource(R.string.import_error_title))
            },
            text = {
                Text(showError ?: "")
            },
            confirmButton = {
                TextButton(onClick = { showError = null }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }

    // Error dialog for apply failure
    if (state.error != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = {
                Text(stringResource(R.string.error_title))
            },
            text = {
                Text(stringResource(R.string.error_eq_apply_failed, state.error ?: ""))
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqScreenContent(
    profiles: List<SavedEQProfile>,
    activeProfileId: String?,
    onProfileSelected: (String?) -> Unit,
    onImportCustomEQ: () -> Unit,
    onOpenSystemEqualizer: () -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    val playerConnection = LocalPlayerConnection.current
    val logoTheme = LocalAppLogoTheme.current

    val (eqEnabled, onEqEnabledChange) = rememberPreference(EqEnabledKey, defaultValue = false)
    val (eqPreset, onEqPresetChange) = rememberPreference(EqPresetKey, defaultValue = "Datar")
    val (band60, onBand60Change) = rememberPreference(EqBand60HzKey, defaultValue = 0f)
    val (band230, onBand230Change) = rememberPreference(EqBand230HzKey, defaultValue = 0f)
    val (band910, onBand910Change) = rememberPreference(EqBand910HzKey, defaultValue = 0f)
    val (band3600, onBand3600Change) = rememberPreference(EqBand3600HzKey, defaultValue = 0f)
    val (band14000, onBand14000Change) = rememberPreference(EqBand14000HzKey, defaultValue = 0f)
    val (bassBoostVal, onBassBoostChange) = rememberPreference(EqBassBoostKey, defaultValue = 0f)

    // Hubungkan efek audio Android Equalizer & BassBoost secara aman ke sesi audio aktif
    val audioSessionId = remember(playerConnection) {
        runCatching { playerConnection?.player?.audioSessionId ?: 0 }.getOrDefault(0)
    }
    val hwEqualizer = remember(audioSessionId) {
        if (audioSessionId > 0) runCatching { Equalizer(0, audioSessionId) }.getOrNull() else null
    }
    val hwBassBoost = remember(audioSessionId) {
        if (audioSessionId > 0) runCatching { BassBoost(0, audioSessionId) }.getOrNull() else null
    }

    DisposableEffect(hwEqualizer, hwBassBoost) {
        onDispose {
            runCatching { hwEqualizer?.release() }
            runCatching { hwBassBoost?.release() }
        }
    }

    LaunchedEffect(eqEnabled, band60, band230, band910, band3600, band14000, bassBoostVal, hwEqualizer, hwBassBoost) {
        runCatching {
            hwEqualizer?.let { eq ->
                eq.enabled = eqEnabled
                val range = eq.bandLevelRange
                val minLvl = range[0].toInt()
                val maxLvl = range[1].toInt()
                val values = listOf(band60, band230, band910, band3600, band14000)
                val bandCount = eq.numberOfBands.toInt().coerceAtMost(values.size)
                for (i in 0 until bandCount) {
                    val norm = ((values[i] + 12f) / 24f).coerceIn(0f, 1f)
                    val target = (minLvl + (maxLvl - minLvl) * norm).roundToInt().coerceIn(minLvl, maxLvl).toShort()
                    eq.setBandLevel(i.toShort(), target)
                }
            }
            hwBassBoost?.let { bb ->
                bb.enabled = eqEnabled && bassBoostVal > 0f
                val strength = (bassBoostVal.coerceIn(0f, 1f) * 1000f).roundToInt().toShort()
                bb.setStrength(strength)
            }
        }
    }

    data class EqPresetSpec(
        val name: String,
        val b60: Float,
        val b230: Float,
        val b910: Float,
        val b3600: Float,
        val b14000: Float,
        val bass: Float,
    )

    val presets = remember {
        listOf(
            EqPresetSpec("Datar", 0f, 0f, 0f, 0f, 0f, 0f),
            EqPresetSpec("Bass boost", 7.5f, 4.5f, 0.5f, 0f, 1.5f, 0.65f),
            EqPresetSpec("Vokal", -1.5f, 1.5f, 5.5f, 4.0f, 1.5f, 0.15f),
            EqPresetSpec("Treble", -1.0f, 0f, 1.5f, 5.5f, 7.5f, 0.10f),
            EqPresetSpec("Rock", 5.5f, 2.5f, -1.0f, 3.5f, 6.0f, 0.45f),
            EqPresetSpec("Pop", 2.5f, 4.0f, 3.0f, 1.5f, 3.5f, 0.35f),
        )
    }

    val containerShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .heightIn(max = 660.dp)
            .padding(vertical = 16.dp)
            .clip(containerShape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF151822), Color(0xFF0A0C12))),
                containerShape
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        logoTheme.primaryColor.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                containerShape
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "eq_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Ekualiser",
                            color = Color(0xFFF8FAFC),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        )
                        Text(
                            text = if (eqEnabled) "Aktif • Preset $eqPreset" else "Nonaktif",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onImportCustomEQ) {
                            Icon(
                                painter = painterResource(R.drawable.add),
                                contentDescription = stringResource(R.string.import_profile),
                                tint = Color(0xFFE2E8F0)
                            )
                        }
                        IconButton(onClick = onOpenSystemEqualizer) {
                            Icon(
                                painter = painterResource(R.drawable.equalizer),
                                contentDescription = stringResource(R.string.system_equalizer),
                                tint = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }

            // 1. Kartu Toggle "Aktifkan ekualiser"
            item(key = "eq_master_toggle") {
                val toggleShape = RoundedCornerShape(20.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(toggleShape)
                        .background(Color.White.copy(alpha = 0.06f), toggleShape)
                        .border(0.9.dp, Color.White.copy(alpha = 0.14f), toggleShape)
                        .clickable { onEqEnabledChange(!eqEnabled) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Aktifkan ekualiser",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sesuaikan karakter suara & bass secara realtime",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = eqEnabled,
                        onCheckedChange = onEqEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF080A0F),
                            checkedTrackColor = Color.White
                        )
                    )
                }
            }

            // 2. Baris Chip Preset Pill ("Datar", "Bass boost", "Vokal", "Treble", "Rock", "Pop")
            item(key = "eq_preset_pills") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { spec ->
                        val active = eqPreset == spec.name
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.07f),
                                    CircleShape
                                )
                                .border(
                                    0.85.dp,
                                    if (active) Color.Transparent else Color.White.copy(alpha = 0.14f),
                                    CircleShape
                                )
                                .clickable {
                                    onEqPresetChange(spec.name)
                                    onBand60Change(spec.b60)
                                    onBand230Change(spec.b230)
                                    onBand910Change(spec.b910)
                                    onBand3600Change(spec.b3600)
                                    onBand14000Change(spec.b14000)
                                    onBassBoostChange(spec.bass)
                                    if (!eqEnabled) onEqEnabledChange(true)
                                }
                                .padding(horizontal = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = spec.name,
                                color = if (active) Color(0xFF080A0F) else Color(0xFFD5DCE8),
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 3. Slider Horizontal Tebal Putih Bersih: 5 Pita Frekuensi + Bass Boost
            item(key = "eq_frequency_sliders") {
                val panelShape = RoundedCornerShape(22.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (eqEnabled) 1f else 0.45f)
                        .clip(panelShape)
                        .background(Color.White.copy(alpha = 0.045f), panelShape)
                        .border(0.85.dp, Color.White.copy(alpha = 0.10f), panelShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EqWhiteBandSlider(
                        label = "60 Hz",
                        value = band60,
                        valueRange = -12f..12f,
                        valueText = "${if (band60 >= 0f) "+" else ""}${band60.roundToInt()} dB",
                        enabled = eqEnabled,
                        onValueChange = {
                            onBand60Change(it)
                            onEqPresetChange("Kustom")
                        }
                    )
                    EqWhiteBandSlider(
                        label = "230 Hz",
                        value = band230,
                        valueRange = -12f..12f,
                        valueText = "${if (band230 >= 0f) "+" else ""}${band230.roundToInt()} dB",
                        enabled = eqEnabled,
                        onValueChange = {
                            onBand230Change(it)
                            onEqPresetChange("Kustom")
                        }
                    )
                    EqWhiteBandSlider(
                        label = "910 Hz",
                        value = band910,
                        valueRange = -12f..12f,
                        valueText = "${if (band910 >= 0f) "+" else ""}${band910.roundToInt()} dB",
                        enabled = eqEnabled,
                        onValueChange = {
                            onBand910Change(it)
                            onEqPresetChange("Kustom")
                        }
                    )
                    EqWhiteBandSlider(
                        label = "3.6 kHz",
                        value = band3600,
                        valueRange = -12f..12f,
                        valueText = "${if (band3600 >= 0f) "+" else ""}${band3600.roundToInt()} dB",
                        enabled = eqEnabled,
                        onValueChange = {
                            onBand3600Change(it)
                            onEqPresetChange("Kustom")
                        }
                    )
                    EqWhiteBandSlider(
                        label = "14.0 kHz",
                        value = band14000,
                        valueRange = -12f..12f,
                        valueText = "${if (band14000 >= 0f) "+" else ""}${band14000.roundToInt()} dB",
                        enabled = eqEnabled,
                        onValueChange = {
                            onBand14000Change(it)
                            onEqPresetChange("Kustom")
                        }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    EqWhiteBandSlider(
                        label = "Bass boost",
                        value = bassBoostVal,
                        valueRange = 0f..1f,
                        valueText = "${(bassBoostVal * 100).roundToInt()}%",
                        enabled = eqEnabled,
                        onValueChange = {
                            onBassBoostChange(it)
                            onEqPresetChange("Kustom")
                        }
                    )
                }
            }

            // 4. Profil Kustom (Pertahankan fitur import profil EQ yang ada)
            val customProfiles = profiles.filter { it.isCustom }
            if (customProfiles.isNotEmpty()) {
                item(key = "eq_custom_header") {
                    Text(
                        text = "Profil Kustom (${customProfiles.size})",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                item(key = "eq_no_profile") {
                    NoEqualizationItem(
                        isSelected = activeProfileId == null,
                        onSelected = { onProfileSelected(null) }
                    )
                }
                items(customProfiles, key = { it.id }) { profile ->
                    EQProfileItem(
                        profile = profile,
                        isSelected = activeProfileId == profile.id,
                        onSelected = { onProfileSelected(profile.id) },
                        onDelete = { onDeleteProfile(profile.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EqWhiteBandSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFFE2E8F0),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                disabledThumbColor = Color.White.copy(alpha = 0.4f),
                disabledActiveTrackColor = Color.White.copy(alpha = 0.35f),
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.10f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        )
    }
}

// --- HELPER COMPOSABLES ---

@Composable
private fun NoEqualizationItem(
    isSelected: Boolean,
    onSelected: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(
                stringResource(R.string.eq_disabled),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        leadingContent = {
            RadioButton(
                selected = isSelected,
                onClick = onSelected
            )
        },
        modifier = Modifier
            .clickable(onClick = onSelected)
            .padding(horizontal = 8.dp) // align with design
    )
}

@Composable
private fun EQProfileItem(
    profile: SavedEQProfile,
    isSelected: Boolean,
    onSelected: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    ListItem(
        headlineContent = {
            Text(
                text = profile.deviceModel,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        supportingContent = {
            Text(
                if (profile.bands.size == 1) "${profile.bands.size} band" else "${profile.bands.size} bands"
            )
        },
        leadingContent = {
            RadioButton(
                selected = isSelected,
                onClick = onSelected
            )
        },
        trailingContent = {
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = stringResource(R.string.delete_profile_desc),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        },
        modifier = Modifier
            .clickable(onClick = onSelected)
            .padding(horizontal = 8.dp)
    )

    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_profile_desc)) },
            text = {
                Text(
                    stringResource(R.string.delete_profile_confirmation, profile.name)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}