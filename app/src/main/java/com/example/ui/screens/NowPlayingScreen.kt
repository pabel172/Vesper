package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LrcParser
import com.example.data.RepeatMode
import com.example.data.Track
import com.example.data.TrackLyrics
import com.example.data.formatDurationMs
import com.example.ui.VesperUiState
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillSlider
import com.example.ui.components.OfflineBadge
import com.example.ui.components.VesperBackdrop
import com.example.ui.components.WaveformBars
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassPanelBg
import com.example.ui.theme.LocalVesperAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VesperBaseDark
import com.example.ui.theme.VesperDeepNight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: VesperUiState,
    track: Track,
    onMinimize: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSelectQueueTrack: (Track) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onShuffleQueue: () -> Unit,
    onImportLyricsClick: () -> Unit,
    onRemoveLyricsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onMinimize() }

    val palette = LocalVesperAccent.current
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyricsView by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValueMs by remember { mutableFloatStateOf(0f) }

    val duration = state.durationMs.coerceAtLeast(1L)
    val displayedPosition = if (isScrubbing) scrubValueMs.toLong() else state.positionMs.coerceIn(0L, duration)
    val isFavorite = track.id in state.favoriteIds

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1.0f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "art_scale"
    )

    VesperBackdrop(
        albumArtUri = track.albumArtUri,
        fallbackArtRes = track.fallbackArtRes,
        blurStrength = 60.dp,
        artAlpha = 0.68f,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.testTag("now_playing_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.now_playing),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = track.album,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { showLyricsView = !showLyricsView },
                    modifier = Modifier.testTag("now_playing_lyrics_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Toggle synced lyrics",
                        tint = if (showLyricsView) palette.accentBright else TextPrimary
                    )
                }

                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.testTag("now_playing_queue_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.cd_queue),
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Switchable Artwork / Synced LRC Lyrics showcase
            AnimatedContent(
                targetState = showLyricsView,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "artwork_lyrics_switch"
            ) { lyricsMode ->
                if (lyricsMode) {
                    SyncedLyricsPanel(
                        lyrics = state.currentLyrics,
                        positionMs = displayedPosition,
                        isBuiltInPreview = track.isPreview,
                        onSeekToLine = onSeek,
                        onImportLyricsClick = onImportLyricsClick,
                        onRemoveLyricsClick = onRemoveLyricsClick,
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .fillMaxWidth(0.96f)
                            .aspectRatio(1f)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth(0.90f)
                            .aspectRatio(1f)
                            .scale(artScale)
                            .clip(RoundedCornerShape(32.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.42f), palette.accent.copy(alpha = 0.25f))
                                ),
                                shape = RoundedCornerShape(32.dp)
                            )
                            .clickable { showLyricsView = true }
                    ) {
                        AlbumArtImage(
                            albumArtUri = track.albumArtUri,
                            fallbackArtRes = track.fallbackArtRes,
                            contentDescription = stringResource(R.string.cd_album_art),
                            modifier = Modifier.fillMaxSize()
                        )
                        if (track.isPreview) {
                            Surface(
                                shape = CircleShape,
                                color = VesperDeepNight.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "Offline Preview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (state.currentLyrics != null) {
                            Surface(
                                shape = CircleShape,
                                color = VesperDeepNight.copy(alpha = 0.62f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lyrics,
                                        contentDescription = null,
                                        tint = palette.accentBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (state.currentLyrics.isSynced) "LRC Sync" else "Lyrics",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Floating frosted glass control panel
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(30.dp),
                fillColor = GlassPanelBg.copy(alpha = 0.52f),
                borderColor = GlassBorderLight
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("now_playing_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.action_favorite),
                                tint = if (isFavorite) palette.accent else TextPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    GlassPillSlider(
                        value = displayedPosition.toFloat(),
                        valueRange = 0f..duration.toFloat(),
                        onValueChange = {
                            isScrubbing = true
                            scrubValueMs = it
                        },
                        onValueChangeFinished = {
                            isScrubbing = false
                            onSeek(scrubValueMs.toLong())
                        },
                        trackHeight = 7.dp,
                        thumbRadius = 8.dp,
                        contentDesc = "Playback scrubber",
                        modifier = Modifier.testTag("now_playing_scrubber")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(displayedPosition),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        if (state.settings.playbackSpeed != 1.0f || state.settings.playbackPitch != 1.0f) {
                            Text(
                                text = "%.2fx • %.2fP".format(state.settings.playbackSpeed, state.settings.playbackPitch),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentBright
                            )
                        }
                        Text(
                            text = formatDurationMs(duration),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier.testTag("now_playing_shuffle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(R.string.cd_shuffle),
                                tint = if (state.settings.shuffleEnabled) palette.accentBright else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier.testTag("now_playing_previous_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_previous),
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            palette.accent.copy(alpha = 0.44f),
                                            GlassFill.copy(alpha = 0.34f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.5.dp,
                                    brush = Brush.linearGradient(
                                        listOf(Color.White.copy(alpha = 0.65f), palette.accent.copy(alpha = 0.72f))
                                    ),
                                    shape = CircleShape
                                )
                                .clickable(onClick = onTogglePlay)
                                .testTag("now_playing_play_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isPreparing) {
                                CircularProgressIndicator(
                                    color = palette.accentBright,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (state.isPlaying) R.string.cd_pause else R.string.cd_play
                                    ),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.testTag("now_playing_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next),
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.testTag("now_playing_repeat_button")
                        ) {
                            val repeatActive = state.settings.repeatMode != RepeatMode.OFF
                            Icon(
                                imageVector = if (state.settings.repeatMode == RepeatMode.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = stringResource(R.string.cd_repeat),
                                tint = if (repeatActive) palette.accentBright else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("now_playing_eq_button"),
                            shape = RoundedCornerShape(16.dp),
                            fillColor = if (state.settings.eqEnabled) palette.accentContainer else GlassFill,
                            borderColor = if (state.settings.eqEnabled) palette.accent.copy(alpha = 0.42f) else GlassBorderLight,
                            onClick = onOpenEqualizer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = stringResource(R.string.cd_equalizer),
                                    tint = if (state.settings.eqEnabled) palette.accentBright else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = state.settings.eqPresetName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("now_playing_sleep_button"),
                            shape = RoundedCornerShape(16.dp),
                            fillColor = if (state.sleepTimer.isActive) palette.accentContainer else GlassFill,
                            borderColor = if (state.sleepTimer.isActive) palette.accent.copy(alpha = 0.42f) else GlassBorderLight,
                            onClick = onOpenSleepTimer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = stringResource(R.string.cd_sleep_timer),
                                    tint = if (state.sleepTimer.isActive) palette.accentBright else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val timerLabel = when {
                                    state.sleepTimer.isActive && state.sleepTimer.endOfTrack -> "End track"
                                    state.sleepTimer.isActive -> {
                                        val mins = state.sleepTimer.remainingSeconds / 60
                                        val secs = state.sleepTimer.remainingSeconds % 60
                                        "%d:%02d".format(mins, secs)
                                    }
                                    else -> "Sleep"
                                }
                                Text(
                                    text = timerLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    state.playbackError?.let { msg ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OfflineBadge()
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    // Reorderable Up Next Queue Bottom Sheet
    if (showQueueSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = sheetState,
            containerColor = VesperBaseDark.copy(alpha = 0.96f),
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.up_next)} (${state.queue.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onShuffleQueue,
                        modifier = Modifier.testTag("queue_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Shuffle", color = palette.accentBright)
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                ) {
                    itemsIndexed(state.queue, key = { idx, item -> "q_${item.id}_$idx" }) { index, item ->
                        val active = item.id == track.id
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            fillColor = if (active) palette.accentContainer else GlassFill,
                            borderColor = if (active) palette.accent.copy(alpha = 0.45f) else GlassBorderLight.copy(alpha = 0.14f),
                            onClick = {
                                onSelectQueueTrack(item)
                                showQueueSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtImage(
                                    albumArtUri = item.albumArtUri,
                                    fallbackArtRes = item.fallbackArtRes,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (active) palette.accentBright else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.artist} • ${formatDurationMs(item.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (active) {
                                    WaveformBars(isPlaying = state.isPlaying, modifier = Modifier.padding(end = 6.dp))
                                }
                                IconButton(
                                    onClick = { onMoveQueueItem(index, index - 1) },
                                    enabled = index > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = if (index > 0) TextSecondary else TextMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveQueueItem(index, index + 1) },
                                    enabled = index < state.queue.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = if (index < state.queue.lastIndex) TextSecondary else TextMuted.copy(alpha = 0.3f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (state.queue.size > 1) {
                                    IconButton(onClick = { onRemoveQueueItem(item.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove from queue",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    lyrics: TrackLyrics?,
    positionMs: Long,
    isBuiltInPreview: Boolean,
    onSeekToLine: (Long) -> Unit,
    onImportLyricsClick: () -> Unit,
    onRemoveLyricsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVesperAccent.current
    val listState = rememberLazyListState()
    val activeIndex = lyrics?.let { LrcParser.activeLineIndex(it, positionMs) } ?: -1

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    GlassCard(
        modifier = modifier.testTag("lyrics_panel"),
        shape = RoundedCornerShape(30.dp),
        fillColor = GlassPanelBg.copy(alpha = 0.56f),
        borderColor = palette.accent.copy(alpha = 0.32f)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = palette.accentBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (lyrics?.isSynced == true) "Synced Lyrics (.lrc)" else "Lyrics",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (lyrics != null && !isBuiltInPreview) {
                    IconButton(onClick = onRemoveLyricsClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove lyrics",
                            tint = ErrorSoft,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                TextButton(
                    onClick = onImportLyricsClick,
                    modifier = Modifier.testTag("import_lrc_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = palette.accentBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import .lrc", color = palette.accentBright, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (lyrics == null || lyrics.lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = palette.accentBright.copy(alpha = 0.7f),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No lyrics loaded for this track",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Attach a local .lrc file for auto-scrolling synced lyrics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = onImportLyricsClick,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f))
                        ) {
                            Text("Choose .lrc file", color = palette.accentBright)
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(lyrics.lines) { idx, line ->
                        val isActive = lyrics.isSynced && idx == activeIndex
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isActive) palette.accentContainer else Color.Transparent
                                )
                                .clickable(enabled = lyrics.isSynced) {
                                    onSeekToLine(line.timestampMs)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = line.text,
                                    style = if (isActive) {
                                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = when {
                                        isActive -> palette.accentBright
                                        !lyrics.isSynced -> TextPrimary
                                        idx < activeIndex -> TextSecondary.copy(alpha = 0.65f)
                                        else -> TextSecondary
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
