package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AudioPermissionState
import com.example.data.MainDestination
import com.example.ui.VesperViewModel
import com.example.ui.components.FrostedBottomNavBar
import com.example.ui.components.FrostedMiniPlayer
import com.example.ui.components.FrostedNavRail
import com.example.ui.components.GlassCard
import com.example.ui.components.VesperBackdrop
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SleepTimerScreen
import com.example.ui.theme.GlassPanelBg
import com.example.ui.theme.LocalVesperAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VesperAccentPalette
import com.example.ui.theme.VesperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VesperTheme {
                VesperApp()
            }
        }
    }
}

@Composable
private fun VesperApp(viewModel: VesperViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.findActivity()
    val lifecycleOwner = LocalLifecycleOwner.current
    var askedNotificationOnce by remember { mutableStateOf(false) }

    // Smoothly animate the extracted album-art accent palette across the whole app
    val animatedAccent by animateColorAsState(state.accentPalette.accent, tween(520), label = "accent")
    val animatedAccentBright by animateColorAsState(state.accentPalette.accentBright, tween(520), label = "accent_bright")
    val animatedAccentContainer by animateColorAsState(state.accentPalette.accentContainer, tween(520), label = "accent_container")
    val animatedOnAccent by animateColorAsState(state.accentPalette.onAccent, tween(420), label = "on_accent")

    val dynamicPalette = VesperAccentPalette(
        accent = animatedAccent,
        accentBright = animatedAccentBright,
        accentContainer = animatedAccentContainer,
        onAccent = animatedOnAccent
    )

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val checkGranted = {
        ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
    }

    val checkRationale = {
        activity?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, audioPermission) } ?: false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionResult(
            granted = granted,
            shouldShowRationale = !granted && checkRationale()
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Non-blocking: audio continues regardless of notification choice */ }

    val ensureNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationOnce) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationOnce = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.scanFolderTree(uri)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importAudioFiles(uris)
    }

    val lyricsPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLyricsForCurrentTrack(uri)
    }

    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }
        Unit
    }

    val requestPermission = {
        if (checkGranted()) {
            viewModel.refreshPermissionState(granted = true, shouldShowRationale = false, autoScanIfNewlyGranted = true)
        } else {
            viewModel.onPermissionRequestLaunched()
            permissionLauncher.launch(audioPermission)
        }
    }

    val triggerDeviceScan = {
        when {
            checkGranted() -> {
                viewModel.refreshPermissionState(granted = true, shouldShowRationale = false)
                viewModel.scanDeviceMusic()
            }
            state.permissionState == AudioPermissionState.PERMANENTLY_DENIED -> openAppSettings()
            else -> requestPermission()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = checkGranted()
                viewModel.refreshPermissionState(
                    granted = granted,
                    shouldShowRationale = !granted && checkRationale(),
                    autoScanIfNewlyGranted = true
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeTrack = state.currentTrack
    val progressFraction = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    CompositionLocalProvider(LocalVesperAccent provides dynamicPalette) {
        Box(modifier = Modifier.fillMaxSize()) {
            VesperBackdrop(
                albumArtUri = activeTrack?.albumArtUri,
                fallbackArtRes = activeTrack?.fallbackArtRes,
                blurStrength = 48.dp,
                artAlpha = 0.44f
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 700.dp

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            FrostedNavRail(
                                current = state.currentDestination,
                                sleepActive = state.sleepTimer.isActive,
                                onSelect = viewModel::selectDestination
                            )

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 820.dp)
                                        .align(Alignment.TopCenter)
                                ) {
                                    MainContentHost(
                                        state = state,
                                        bottomPadding = if (activeTrack != null) 110.dp else 24.dp,
                                        viewModel = viewModel,
                                        onEnsureNotificationPerm = ensureNotificationPermission,
                                        onRequestPermission = requestPermission,
                                        onOpenSettings = openAppSettings,
                                        onScanDevice = triggerDeviceScan,
                                        onPickFolder = { folderPickerLauncher.launch(null) },
                                        onImportFiles = { filePickerLauncher.launch(arrayOf("audio/*")) }
                                    )
                                }

                                if (activeTrack != null) {
                                    FrostedMiniPlayer(
                                        track = activeTrack,
                                        isPlaying = state.isPlaying,
                                        isFavorite = activeTrack.id in state.favoriteIds,
                                        progressFraction = progressFraction,
                                        sleepActive = state.sleepTimer.isActive,
                                        onExpand = viewModel::expandPlayer,
                                        onTogglePlay = {
                                            ensureNotificationPermission()
                                            viewModel.togglePlayPause()
                                        },
                                        onNext = viewModel::playNext,
                                        onToggleFavorite = { viewModel.toggleFavorite(activeTrack.id) },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .widthIn(max = 680.dp)
                                            .padding(bottom = 14.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                            ) {
                                MainContentHost(
                                    state = state,
                                    bottomPadding = if (activeTrack != null) 196.dp else 112.dp,
                                    viewModel = viewModel,
                                    onEnsureNotificationPerm = ensureNotificationPermission,
                                    onRequestPermission = requestPermission,
                                    onOpenSettings = openAppSettings,
                                    onScanDevice = triggerDeviceScan,
                                    onPickFolder = { folderPickerLauncher.launch(null) },
                                    onImportFiles = { filePickerLauncher.launch(arrayOf("audio/*")) }
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                            ) {
                                if (activeTrack != null) {
                                    FrostedMiniPlayer(
                                        track = activeTrack,
                                        isPlaying = state.isPlaying,
                                        isFavorite = activeTrack.id in state.favoriteIds,
                                        progressFraction = progressFraction,
                                        sleepActive = state.sleepTimer.isActive,
                                        onExpand = viewModel::expandPlayer,
                                        onTogglePlay = {
                                            ensureNotificationPermission()
                                            viewModel.togglePlayPause()
                                        },
                                        onNext = viewModel::playNext,
                                        onToggleFavorite = { viewModel.toggleFavorite(activeTrack.id) }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                FrostedBottomNavBar(
                                    current = state.currentDestination,
                                    sleepActive = state.sleepTimer.isActive,
                                    onSelect = viewModel::selectDestination
                                )
                            }
                        }
                    }
                }
            }

            // Transient frosted status banner
            AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                state.statusBanner?.let { msg ->
                    GlassCard(
                        shape = RoundedCornerShape(18.dp),
                        fillColor = GlassPanelBg.copy(alpha = 0.88f),
                        borderColor = dynamicPalette.accent.copy(alpha = 0.55f),
                        onClick = viewModel::dismissBanner
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = dynamicPalette.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Full-screen Now Playing overlay
            AnimatedVisibility(
                visible = state.isPlayerExpanded && activeTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                if (activeTrack != null) {
                    NowPlayingScreen(
                        state = state,
                        track = activeTrack,
                        onMinimize = viewModel::minimizePlayer,
                        onTogglePlay = {
                            ensureNotificationPermission()
                            viewModel.togglePlayPause()
                        },
                        onSeek = viewModel::seekTo,
                        onNext = viewModel::playNext,
                        onPrevious = viewModel::playPrevious,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavorite = { viewModel.toggleFavorite(activeTrack.id) },
                        onOpenEqualizer = { viewModel.selectDestination(MainDestination.EQUALIZER) },
                        onOpenSleepTimer = { viewModel.selectDestination(MainDestination.SLEEP) },
                        onSelectQueueTrack = {
                            ensureNotificationPermission()
                            viewModel.playTrack(it, state.queue)
                        },
                        onMoveQueueItem = viewModel::moveQueueItem,
                        onRemoveQueueItem = viewModel::removeFromQueue,
                        onShuffleQueue = viewModel::shuffleQueue,
                        onImportLyricsClick = { lyricsPickerLauncher.launch(arrayOf("*/*")) },
                        onRemoveLyricsClick = viewModel::removeLyricsForCurrentTrack
                    )
                }
            }
        }
    }
}

@Composable
private fun MainContentHost(
    state: com.example.ui.VesperUiState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    viewModel: VesperViewModel,
    onEnsureNotificationPerm: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanDevice: () -> Unit,
    onPickFolder: () -> Unit,
    onImportFiles: () -> Unit
) {
    when (state.currentDestination) {
        MainDestination.LIBRARY -> {
            LibraryScreen(
                state = state,
                bottomPadding = bottomPadding,
                onTabSelected = viewModel::selectLibraryTab,
                onOpenCollection = viewModel::openCollection,
                onCloseCollection = viewModel::closeCollection,
                onToggleSearch = viewModel::toggleSearch,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onSelectSortOrder = viewModel::selectSortOrder,
                onSelectAccentTheme = viewModel::setAccentThemeMode,
                onClearHistory = viewModel::clearPlayHistory,
                onScanDeviceClick = onScanDevice,
                onPickFolderClick = onPickFolder,
                onEnablePreviewsClick = { viewModel.setPreviewsEnabled(true) },
                onPlayTrack = { track, q ->
                    onEnsureNotificationPerm()
                    viewModel.playTrack(track, q)
                },
                onPlayAll = { list, shuffle ->
                    onEnsureNotificationPerm()
                    viewModel.playAll(list, shuffle)
                },
                onEnqueueNext = viewModel::enqueueNext,
                onToggleFavorite = viewModel::toggleFavorite,
                onCreatePlaylist = viewModel::createPlaylist,
                onDeletePlaylist = viewModel::deletePlaylist,
                onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                onRemoveImportedTrack = viewModel::removeImportedTrack
            )
        }

        MainDestination.SCANNER -> {
            ScannerScreen(
                state = state,
                bottomPadding = bottomPadding,
                onRequestPermissionClick = onRequestPermission,
                onOpenSettingsClick = onOpenSettings,
                onScanDeviceClick = onScanDevice,
                onCancelScanClick = viewModel::cancelDeviceScan,
                onToggleMusicOnly = viewModel::setScanMusicOnly,
                onToggleSkipShortClips = viewModel::setScanSkipShortClips,
                onToggleDeviceFolderIncluded = viewModel::toggleDeviceFolderIncluded,
                onPickFolderClick = onPickFolder,
                onImportFilesClick = onImportFiles,
                onRescanFolder = viewModel::rescanFolder,
                onRemoveFolder = viewModel::removeScannedFolder,
                onTogglePreviews = viewModel::setPreviewsEnabled
            )
        }

        MainDestination.EQUALIZER -> {
            EqualizerScreen(
                state = state,
                bottomPadding = bottomPadding,
                onToggleEnabled = viewModel::setEqEnabled,
                onSelectPreset = viewModel::selectEqPreset,
                onBandChange = viewModel::updateEqBand,
                onBassBoostChange = viewModel::updateBassBoost,
                onStereoWidthChange = viewModel::updateStereoWidth,
                onPreampGainChange = viewModel::updatePreampGain,
                onSpeedChange = viewModel::updatePlaybackSpeed,
                onPitchChange = viewModel::updatePlaybackPitch,
                onCrossfadeChange = viewModel::updateCrossfadeSeconds,
                onReset = viewModel::resetEqualizer
            )
        }

        MainDestination.SLEEP -> {
            SleepTimerScreen(
                state = state,
                bottomPadding = bottomPadding,
                onStartMinutes = viewModel::startSleepTimerMinutes,
                onStartEndOfTrack = viewModel::startSleepEndOfTrack,
                onCancelTimer = viewModel::cancelSleepTimer,
                onToggleFadeOut = viewModel::setSleepFadeOut
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
