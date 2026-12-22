package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioPermissionState
import com.example.data.DiscoveredDeviceFolder
import com.example.data.ScannedFolderEntity
import com.example.data.formatBytes
import com.example.data.formatDurationMs
import com.example.ui.VesperUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.OfflineBadge
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassFill
import com.example.ui.theme.LocalVesperAccent
import com.example.ui.theme.SuccessTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ScannerScreen(
    state: VesperUiState,
    bottomPadding: Dp,
    onRequestPermissionClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onScanDeviceClick: () -> Unit,
    onCancelScanClick: () -> Unit,
    onToggleMusicOnly: (Boolean) -> Unit,
    onToggleSkipShortClips: (Boolean) -> Unit,
    onToggleDeviceFolderIncluded: (String, Boolean) -> Unit,
    onPickFolderClick: () -> Unit,
    onImportFilesClick: () -> Unit,
    onRescanFolder: (ScannedFolderEntity) -> Unit,
    onRemoveFolder: (ScannedFolderEntity) -> Unit,
    onTogglePreviews: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVesperAccent.current
    val totalSize = state.allTracks.sumOf { it.sizeBytes }
    val scanProg = state.scanProgress

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item("scanner_header") {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.scanner_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OfflineBadge()
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.scanner_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Runtime Permission Status Card
        item("scanner_permission_card") {
            PermissionStatusCard(
                permissionState = state.permissionState,
                lastScanMs = scanProg.lastScanTimestampMs,
                onRequestPermission = onRequestPermissionClick,
                onOpenSettings = onOpenSettingsClick,
                onRescan = onScanDeviceClick
            )
        }

        // Live MediaStore change alert from ContentObserver
        item("scanner_new_media_banner") {
            AnimatedVisibility(
                visible = scanProg.hasPendingChanges && !scanProg.isScanning && state.hasAudioPermission,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_new_media_banner"),
                    shape = RoundedCornerShape(18.dp),
                    fillColor = palette.accentContainer,
                    borderColor = palette.accent.copy(alpha = 0.55f),
                    onClick = onScanDeviceClick
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.scanner_new_media_detected),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Live Scan Progress Card
        item("scanner_live_progress") {
            AnimatedVisibility(
                visible = scanProg.isScanning,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_progress_card"),
                    shape = RoundedCornerShape(22.dp),
                    borderColor = palette.accent.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.accentBright
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (scanProg.totalCount > 0) {
                                    "Scanning ${scanProg.scannedCount} / ${scanProg.totalCount} files"
                                } else {
                                    "Scanning device storage..."
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onCancelScanClick,
                                modifier = Modifier.testTag("scanner_cancel_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.scanner_cancel_scan),
                                    color = ErrorSoft,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (scanProg.currentFolder.isNotBlank()) {
                            Text(
                                text = scanProg.currentFolder,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (scanProg.totalCount > 0) {
                            LinearProgressIndicator(
                                progress = { scanProg.fraction },
                                color = palette.accentBright,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            LinearProgressIndicator(
                                color = palette.accentBright,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // Error card from scanner service
        scanProg.errorMessage?.let { errorMsg ->
            item("scanner_error_card") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    borderColor = ErrorSoft.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = ErrorSoft
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Hero offline stats card
        item("scanner_hero") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_offline_wave),
                        contentDescription = stringResource(R.string.cd_offline_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard("Tracks", "${state.allTracks.size}", Modifier.weight(1f))
                        StatMiniCard("Folders", "${state.folders.size}", Modifier.weight(1f))
                        StatMiniCard("Local Size", formatBytes(totalSize), Modifier.weight(1f))
                    }
                }
            }
        }

        // Primary Scan & Manual Import actions
        item("scanner_actions") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onScanDeviceClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("scanner_scan_device_button")
                    ) {
                        if (state.isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.onAccent
                            )
                        } else {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.isScanning) "Scanning..." else stringResource(R.string.action_scan_device),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickFolderClick,
                            border = BorderStroke(1.dp, GlassBorderLight),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = GlassFill,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_pick_folder_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Folder", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onImportFilesClick,
                            border = BorderStroke(1.dp, GlassBorderLight),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = GlassFill,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_import_files_button")
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import Files", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // MediaStore Discovery Filters
        item("scanner_filters") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Scan Filters",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }

                    FilterToggleRow(
                        title = stringResource(R.string.scanner_filter_music_only),
                        subtitle = stringResource(R.string.scanner_filter_music_only_desc),
                        checked = state.settings.scanMusicOnly,
                        onCheckedChange = onToggleMusicOnly,
                        testTag = "scanner_music_only_switch"
                    )

                    FilterToggleRow(
                        title = stringResource(R.string.scanner_filter_skip_short),
                        subtitle = stringResource(R.string.scanner_filter_skip_short_desc),
                        checked = state.settings.scanSkipShortClips,
                        onCheckedChange = onToggleSkipShortClips,
                        testTag = "scanner_skip_short_switch"
                    )
                }
            }
        }

        // Discovered Device Storage Folders (MediaStore)
        item("device_folders_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.scanner_device_folders_title)} (${state.deviceFolders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (state.deviceFolders.isNotEmpty()) {
                    val includedCount = state.deviceFolders.count { it.isIncluded }
                    Text(
                        text = "$includedCount active",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentBright
                    )
                }
            }
        }

        if (state.deviceFolders.isEmpty()) {
            item("device_folders_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.scanner_device_folders_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(state.deviceFolders, key = { "ms_dir_${it.path}" }) { folder ->
                DiscoveredDeviceFolderCard(
                    folder = folder,
                    onToggleIncluded = { included ->
                        onToggleDeviceFolderIncluded(folder.path, included)
                    }
                )
            }
        }

        // Toggle for built-in ambient preview audio
        item("scanner_previews_toggle") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.accentContainer)
                            .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = null,
                            tint = palette.accentBright
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Built-in Ambient Previews",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.scanner_demo_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = state.settings.previewsEnabled,
                        onCheckedChange = onTogglePreviews,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent,
                            checkedTrackColor = palette.accent,
                            uncheckedThumbColor = TextPrimary,
                            uncheckedTrackColor = GlassFill
                        ),
                        modifier = Modifier.testTag("scanner_previews_switch")
                    )
                }
            }
        }

        // Manual SAF Indexed Folders section
        if (state.scannedFolders.isNotEmpty()) {
            item("scanned_folders_header") {
                Text(
                    text = "Added Folders (${state.scannedFolders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
            }

            items(state.scannedFolders, key = { it.treeUri }) { folder ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${folder.trackCount} audio files indexed",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { onRescanFolder(folder) }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_scan_refresh),
                                tint = palette.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { onRemoveFolder(folder) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_remove),
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    permissionState: AudioPermissionState,
    lastScanMs: Long,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRescan: () -> Unit
) {
    val palette = LocalVesperAccent.current
    val isGranted = permissionState == AudioPermissionState.GRANTED
    val isPermanentlyDenied = permissionState == AudioPermissionState.PERMANENTLY_DENIED
    val isRationale = permissionState == AudioPermissionState.SHOW_RATIONALE

    val titleRes = when (permissionState) {
        AudioPermissionState.GRANTED -> R.string.perm_card_title_granted
        AudioPermissionState.NOT_REQUESTED -> R.string.perm_card_title_needed
        AudioPermissionState.SHOW_RATIONALE -> R.string.perm_card_title_rationale
        AudioPermissionState.PERMANENTLY_DENIED -> R.string.perm_card_title_denied
    }
    val descRes = when (permissionState) {
        AudioPermissionState.GRANTED -> R.string.perm_card_desc_granted
        AudioPermissionState.NOT_REQUESTED -> R.string.perm_card_desc_needed
        AudioPermissionState.SHOW_RATIONALE -> R.string.perm_card_desc_rationale
        AudioPermissionState.PERMANENTLY_DENIED -> R.string.perm_card_desc_denied
    }

    val icon = when {
        isGranted -> Icons.Rounded.CheckCircle
        isPermanentlyDenied -> Icons.Rounded.Settings
        isRationale -> Icons.Rounded.WarningAmber
        else -> Icons.Rounded.Security
    }
    val accentColor = when {
        isGranted -> SuccessTeal
        isPermanentlyDenied -> ErrorSoft
        else -> palette.accentBright
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("permission_status_card"),
        shape = RoundedCornerShape(22.dp),
        fillColor = if (isGranted) palette.accentContainer else GlassFill,
        borderColor = accentColor.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isGranted && lastScanMs > 0L) {
                            "Last scanned: ${formatRelativeTime(lastScanMs)}"
                        } else {
                            stringResource(descRes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (isGranted) {
                    IconButton(
                        onClick = onRescan,
                        modifier = Modifier.testTag("permission_card_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_scan_refresh),
                            tint = palette.accentBright
                        )
                    }
                }
            }

            if (!isGranted) {
                Spacer(modifier = Modifier.height(12.dp))
                if (isPermanentlyDenied) {
                    Button(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_open_settings), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onRequestPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_permission_button")
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_grant_permission), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalVesperAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = TextPrimary,
                uncheckedTrackColor = GlassFill
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoveredDeviceFolderCard(
    folder: DiscoveredDeviceFolder,
    onToggleIncluded: (Boolean) -> Unit
) {
    val palette = LocalVesperAccent.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_folder_${folder.name.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(20.dp),
        fillColor = if (folder.isIncluded) GlassFill else GlassFill.copy(alpha = 0.06f),
        borderColor = if (folder.isIncluded) GlassBorderLight else GlassBorderLight.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (folder.isIncluded) palette.accentContainer else Color.White.copy(alpha = 0.08f))
                    .border(
                        1.dp,
                        if (folder.isIncluded) palette.accent.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = if (folder.isIncluded) palette.accentBright else TextMuted
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (folder.isIncluded) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${folder.trackCount} ${if (folder.trackCount == 1) "track" else "tracks"} • ${formatDurationMs(folder.totalDurationMs)} • ${formatBytes(folder.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (folder.formats.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        folder.formats.take(4).forEach { fmt ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.11f)
                            ) {
                                Text(
                                    text = fmt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (folder.isIncluded) palette.accentBright else TextMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = folder.isIncluded,
                onCheckedChange = onToggleIncluded,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = GlassFill
                )
            )
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalVesperAccent.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassFill)
            .border(1.dp, GlassBorderLight, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = palette.accentBright,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86_400L}d ago"
    }
}
