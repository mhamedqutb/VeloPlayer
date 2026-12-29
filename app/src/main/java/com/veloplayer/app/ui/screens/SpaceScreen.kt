package com.veloplayer.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veloplayer.app.BuildConfig
import com.veloplayer.app.R
import com.veloplayer.app.data.AppSettings
import com.veloplayer.app.data.EnhancePreset
import com.veloplayer.app.data.LocalVideo
import com.veloplayer.app.ui.components.AssignLabelDialog
import com.veloplayer.app.ui.components.BrandHeader
import com.veloplayer.app.ui.components.PinDialog
import com.veloplayer.app.ui.components.VideoInfoDialog
import com.veloplayer.app.ui.components.VideoListRow
import com.veloplayer.app.ui.theme.ElectricCyan
import com.veloplayer.app.ui.theme.EmeraldOk
import com.veloplayer.app.ui.theme.ObsidianBg
import com.veloplayer.app.ui.theme.ObsidianCard
import com.veloplayer.app.ui.theme.ObsidianElevated
import com.veloplayer.app.ui.theme.SubtleBorder
import com.veloplayer.app.ui.theme.TextPrimary
import com.veloplayer.app.ui.theme.TextSecondary
import com.veloplayer.app.ui.theme.VividViolet
import com.veloplayer.app.util.FormatUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpaceScreen(
    videos: List<LocalVideo>,
    favorites: Set<String>,
    privateIds: Set<String>,
    positions: Map<String, Long>,
    viewCounts: Map<String, Int>,
    labels: List<String>,
    videoLabels: Map<String, String>,
    settings: AppSettings,
    hasPin: Boolean,
    onSetPin: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onAddLabel: (String) -> Unit,
    onDeleteLabel: (String) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPlayVideo: (LocalVideo, List<LocalVideo>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssignLabel: (String, String?) -> Unit,
    onTogglePrivate: (String) -> Unit,
    onShareVideo: (LocalVideo) -> Unit
) {
    var vaultUnlocked by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var newLabelInput by remember { mutableStateOf("") }
    var labelDialogVideo by remember { mutableStateOf<LocalVideo?>(null) }
    var infoDialogVideo by remember { mutableStateOf<LocalVideo?>(null) }

    val privateVideos = remember(videos, privateIds) { videos.filter { it.id in privateIds } }
    val wrongPinMsg = stringResource(R.string.wrong_pin)
    val isArabic = FormatUtils.isArabicLocale()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BrandHeader(
                title = stringResource(R.string.nav_space),
                subtitle = stringResource(R.string.ad_free_badge)
            )
        }

        // Ad-Free Privacy Shield Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(ObsidianCard, Color(0xFF0E2934))))
                    .border(1.dp, EmeraldOk.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.VerifiedUser, null, tint = EmeraldOk, modifier = Modifier.size(30.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.about_title) + " v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        stringResource(R.string.ad_free_badge),
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldOk
                    )
                }
            }
        }

        // Private Space (PIN-Locked Vault)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, VividViolet.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (vaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            null,
                            tint = VividViolet
                        )
                        Column {
                            Text(stringResource(R.string.private_space), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                stringResource(R.string.videos_count, privateVideos.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    if (vaultUnlocked) {
                        OutlinedButton(onClick = { vaultUnlocked = false }) {
                            Text(stringResource(R.string.private_lock), color = TextPrimary)
                        }
                    } else {
                        Button(
                            onClick = { pinError = null; showPinDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = VividViolet, contentColor = TextPrimary)
                        ) {
                            Text(stringResource(if (hasPin) R.string.private_unlock else R.string.add))
                        }
                    }
                }
                if (!vaultUnlocked) {
                    Text(
                        stringResource(if (hasPin) R.string.private_locked else R.string.private_setup),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        if (vaultUnlocked) {
            items(privateVideos, key = { "priv_${it.id}" }) { vid ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    VideoListRow(
                        video = vid,
                        isFavorite = vid.id in favorites,
                        isPrivate = true,
                        label = videoLabels[vid.id],
                        positionMs = positions[vid.id] ?: 0L,
                        viewCount = viewCounts[vid.id] ?: 0,
                        onClick = { onPlayVideo(vid, privateVideos) },
                        onToggleFavorite = { onToggleFavorite(vid.id) },
                        onAssignLabel = { labelDialogVideo = vid },
                        onTogglePrivate = { onTogglePrivate(vid.id) },
                        onShowInfo = { infoDialogVideo = vid },
                        onShare = { onShareVideo(vid) }
                    )
                }
            }
        }

        // Custom Labels Manager (LPlayer-style personalization)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.custom_labels), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newLabelInput,
                        onValueChange = { newLabelInput = it },
                        placeholder = { Text(stringResource(R.string.new_label_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = SubtleBorder,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newLabelInput.isNotBlank()) {
                                onAddLabel(newLabelInput)
                                newLabelInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Default.Add, null)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    labels.forEach { label ->
                        InputChip(
                            selected = false,
                            onClick = {},
                            label = { Text(label) },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteLabel(label) }
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                containerColor = ObsidianElevated,
                                labelColor = TextPrimary,
                                trailingIconColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        // Settings Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                // Language selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.pref_language), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "system" to stringResource(R.string.pref_lang_system),
                            "ar" to "العربية",
                            "en" to "English"
                        ).forEach { (code, title) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = {
                                    onUpdateSettings { it.copy(languageCode = code) }
                                    FormatUtils.applyLanguage(code)
                                },
                                label = { Text(title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = ObsidianBg,
                                    containerColor = ObsidianElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                SettingSwitchRow(
                    title = stringResource(R.string.pref_auto_resume),
                    checked = settings.autoResume,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(autoResume = c) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.pref_gestures),
                    checked = settings.gesturesEnabled,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(gesturesEnabled = c) } }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.pref_keep_screen_on),
                    checked = settings.keepScreenOn,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(keepScreenOn = c) } }
                )

                // Default Picture Preset
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.pref_default_preset), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnhancePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.defaultPresetKey == preset.key,
                                onClick = { onUpdateSettings { it.copy(defaultPresetKey = preset.key) } },
                                label = { Text(if (isArabic) preset.labelAr else preset.labelEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VividViolet,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ObsidianElevated,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Supported Formats Summary
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Shield, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.supported_formats_label), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Text(
                    "Streaming: HLS (.m3u8), MPEG-DASH (.mpd), RTSP, RTMP/RTMPS, SmoothStreaming (.ism), M3U/IPTV Playlists, Custom HTTP Headers (User-Agent, Referer, Origin, Cookie, Auth).\n\nContainers: MP4, MKV, WEBM, TS, MOV, AVI, FLV, 3GP, M4V.\nSubtitles: SRT, VTT, ASS/SSA, TTML, Embedded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }

    if (showPinDialog) {
        PinDialog(
            isSetup = !hasPin,
            errorText = pinError,
            onSubmit = { pin ->
                if (!hasPin) {
                    onSetPin(pin)
                    vaultUnlocked = true
                    showPinDialog = false
                } else if (onVerifyPin(pin)) {
                    vaultUnlocked = true
                    showPinDialog = false
                } else {
                    pinError = wrongPinMsg
                }
            },
            onDismiss = { showPinDialog = false }
        )
    }

    labelDialogVideo?.let { vid ->
        AssignLabelDialog(
            labels = labels,
            currentLabel = videoLabels[vid.id],
            onSelect = { onAssignLabel(vid.id, it) },
            onDismiss = { labelDialogVideo = null }
        )
    }

    infoDialogVideo?.let { vid ->
        VideoInfoDialog(video = vid, onDismiss = { infoDialogVideo = null })
    }
}

private fun Color(hex: Long) = androidx.compose.ui.graphics.Color(hex)

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = ElectricCyan
            )
        )
    }
}
