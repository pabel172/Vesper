package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlbumGroup
import com.example.data.ArtistGroup
import com.example.data.CollectionFilter
import com.example.data.FolderGroup
import com.example.data.LibraryTab
import com.example.data.PlaylistModel
import com.example.data.Track
import com.example.data.TrackSource
import com.example.data.formatBytes
import com.example.data.formatDurationMs
import com.example.data.pickFallbackArtRes
import com.example.ui.VesperUiState
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.GlassCard
import com.example.ui.components.OfflineBadge
import com.example.ui.components.WaveformBars
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnTeal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VesperBaseDark
import com.example.ui.theme.VesperDeepNight
import com.example.ui.theme.VesperPurple
import com.example.ui.theme.VesperTeal
import com.example.ui.theme.VesperTealBright
import com.example.ui.theme.VesperTealContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    state: VesperUiState,
    bottomPadding: Dp,
    onTabSelected: (LibraryTab) -> Unit,
    onOpenCollection: (CollectionFilter) -> Unit,
    onCloseCollection: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onScanDeviceClick: () -> Unit,
    onPickFolderClick: () -> Unit,
    onEnablePreviewsClick: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayAll: (List<Track>, Boolean) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (PlaylistModel) -> Unit,
    onAddTrackToPlaylist: (PlaylistModel, Track) -> Unit,
    onRemoveTrackFromPlaylist: (Long, String) -> Unit,
    onRemoveImportedTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    var trackForOptions by remember { mutableStateOf<Track?>(null) }
    var trackForPlaylistPicker by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val activeCollection = state.activeCollection
    if (activeCollection != null) {
        BackHandler { onCloseCollection() }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeCollection != null) {
                IconButton(
                    onClick = onCloseCollection,
                    modifier = Modifier.testTag("collection_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = collectionTitle(activeCollection, state.playlists),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        OfflineBadge()
                    }
                }
            }

            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier.testTag("search_toggle_button")
            ) {
                Icon(
                    imageVector = if (state.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(
                        if (state.isSearchActive) R.string.cd_clear_search else R.string.cd_search
                    ),
                    tint = if (state.isSearchActive) VesperTealBright else TextPrimary
                )
            }

            IconButton(
                onClick = onScanDeviceClick,
                modifier = Modifier.testTag("header_scan_button")
            ) {
                if (state.isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = VesperTeal
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_scan_refresh),
                        tint = TextPrimary
                    )
                }
            }
        }

        // Animated frosted search field
        AnimatedVisibility(
            visible = state.isSearchActive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = VesperTealBright
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = TextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlassFill,
                    unfocusedContainerColor = GlassFillSubtle,
                    focusedBorderColor = VesperTeal.copy(alpha = 0.7f),
                    unfocusedBorderColor = GlassBorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = VesperTeal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("library_search_input")
            )
        }

        if (activeCollection != null) {
            CollectionDetailView(
                collection = activeCollection,
                state = state,
                bottomPadding = bottomPadding,
                onPlayTrack = onPlayTrack,
                onPlayAll = onPlayAll,
                onToggleFavorite = onToggleFavorite,
                onMoreOptions = { trackForOptions = it },
                onDeletePlaylist = onDeletePlaylist,
                onRemoveFromPlaylist = onRemoveTrackFromPlaylist
            )
        } else {
            // Frosted glass tab bar: Songs, Albums, Artists, Playlists, Folders
            LibraryGlassTabBar(
                selectedTab = state.selectedTab,
                onSelect = onTabSelected,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
            )

            // Main content area
            when {
                state.allTracks.isEmpty() && !state.isScanning && state.selectedTab != LibraryTab.PLAYLISTS -> {
                    OfflineEmptyLibraryState(
                        bottomPadding = bottomPadding,
                        onScanDeviceClick = onScanDeviceClick,
                        onPickFolderClick = onPickFolderClick,
                        onEnablePreviewsClick = onEnablePreviewsClick
                    )
                }

                state.selectedTab == LibraryTab.SONGS -> {
                    val tracks = state.filteredTracks
                    if (tracks.isEmpty()) {
                        SearchEmptyState(bottomPadding)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item("actions_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onPlayAll(tracks, false) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = VesperTeal,
                                            contentColor = TextOnTeal
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("play_all_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.action_play_all),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onPlayAll(tracks, true) },
                                        border = BorderStroke(1.dp, GlassBorderLight),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = GlassFill,
                                            contentColor = TextPrimary
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("shuffle_all_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.action_shuffle),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            items(tracks, key = { it.id }) { track ->
                                TrackGlassRow(
                                    track = track,
                                    isActive = state.currentTrack?.id == track.id,
                                    isPlaying = state.isPlaying && state.currentTrack?.id == track.id,
                                    isFavorite = track.id in state.favoriteIds,
                                    onClick = { onPlayTrack(track, tracks) },
                                    onToggleFavorite = { onToggleFavorite(track.id) },
                                    onMoreClick = { trackForOptions = track }
                                )
                            }
                        }
                    }
                }

                state.selectedTab == LibraryTab.ALBUMS -> {
                    val albums = if (state.searchQuery.isBlank()) {
                        state.albums
                    } else {
                        val q = state.searchQuery.trim().lowercase()
                        state.albums.filter {
                            it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
                        }
                    }
                    if (albums.isEmpty()) {
                        SearchEmptyState(bottomPadding)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomPadding
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(albums, key = { it.key }) { album ->
                                AlbumGlassCard(
                                    album = album,
                                    onClick = {
                                        onOpenCollection(CollectionFilter.Album(album.name, album.artist))
                                    }
                                )
                            }
                        }
                    }
                }

                state.selectedTab == LibraryTab.ARTISTS -> {
                    val artists = if (state.searchQuery.isBlank()) {
                        state.artists
                    } else {
                        val q = state.searchQuery.trim().lowercase()
                        state.artists.filter { it.name.lowercase().contains(q) }
                    }
                    if (artists.isEmpty()) {
                        SearchEmptyState(bottomPadding)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(artists, key = { it.name }) { artist ->
                                ArtistGlassRow(
                                    artist = artist,
                                    onClick = { onOpenCollection(CollectionFilter.Artist(artist.name)) }
                                )
                            }
                        }
                    }
                }

                state.selectedTab == LibraryTab.PLAYLISTS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = bottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item("create_playlist_btn") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_playlist_card"),
                                fillColor = VesperTealContainer,
                                borderColor = VesperTeal.copy(alpha = 0.4f),
                                onClick = { showCreatePlaylistDialog = true }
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
                                            .background(VesperTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = stringResource(R.string.cd_add_playlist),
                                            tint = TextOnTeal
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = stringResource(R.string.action_new_playlist),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Saved locally on this device",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VesperTealBright
                                        )
                                    }
                                }
                            }
                        }

                        item("favorites_playlist_card") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("favorites_playlist_card"),
                                onClick = { onOpenCollection(CollectionFilter.Favorites) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(VesperTeal.copy(alpha = 0.7f), VesperPurple)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = TextPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.favorites),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${state.favoriteIds.size} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = VesperTealBright
                                    )
                                }
                            }
                        }

                        if (state.playlists.isEmpty()) {
                            item("playlists_empty") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = VesperTealBright,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = stringResource(R.string.empty_playlists_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.empty_playlists_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(state.playlists, key = { it.id }) { playlist ->
                                PlaylistGlassRow(
                                    playlist = playlist,
                                    onClick = { onOpenCollection(CollectionFilter.Playlist(playlist.id)) },
                                    onDelete = { onDeletePlaylist(playlist) }
                                )
                            }
                        }
                    }
                }

                state.selectedTab == LibraryTab.FOLDERS -> {
                    val folders = if (state.searchQuery.isBlank()) {
                        state.folders
                    } else {
                        val q = state.searchQuery.trim().lowercase()
                        state.folders.filter {
                            it.name.lowercase().contains(q) || it.path.lowercase().contains(q)
                        }
                    }
                    if (folders.isEmpty()) {
                        SearchEmptyState(bottomPadding)
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(folders, key = { it.path }) { folder ->
                                FolderGlassRow(
                                    folder = folder,
                                    onClick = {
                                        onOpenCollection(CollectionFilter.Folder(folder.path, folder.name))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Track options bottom sheet
    trackForOptions?.let { track ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { trackForOptions = null },
            sheetState = sheetState,
            containerColor = VesperBaseDark.copy(alpha = 0.96f),
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    AlbumArtImage(
                        albumArtUri = track.albumArtUri,
                        fallbackArtRes = track.fallbackArtRes,
                        contentDescription = null,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} • ${track.album}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                SheetOptionRow(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    label = "Play next in queue",
                    onClick = {
                        onEnqueueNext(track)
                        trackForOptions = null
                    }
                )
                SheetOptionRow(
                    icon = if (track.id in state.favoriteIds) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (track.id in state.favoriteIds) "Remove from favorites" else "Add to favorites",
                    iconTint = if (track.id in state.favoriteIds) VesperTeal else TextPrimary,
                    onClick = {
                        onToggleFavorite(track.id)
                        trackForOptions = null
                    }
                )
                SheetOptionRow(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = stringResource(R.string.action_add_to_playlist),
                    onClick = {
                        val target = track
                        trackForOptions = null
                        trackForPlaylistPicker = target
                    }
                )
                if (activeCollection is CollectionFilter.Playlist) {
                    SheetOptionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Remove from this playlist",
                        iconTint = ErrorSoft,
                        onClick = {
                            onRemoveTrackFromPlaylist(activeCollection.playlistId, track.id)
                            trackForOptions = null
                        }
                    )
                }
                if (track.source == TrackSource.SAF_IMPORT) {
                    SheetOptionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Remove imported track",
                        iconTint = ErrorSoft,
                        onClick = {
                            onRemoveImportedTrack(track)
                            trackForOptions = null
                        }
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Add to playlist picker dialog
    trackForPlaylistPicker?.let { track ->
        AlertDialog(
            onDismissRequest = { trackForPlaylistPicker = null },
            containerColor = VesperBaseDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Add to playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.playlists.isEmpty()) {
                        Text("Create a playlist first to organize your offline tracks.")
                    } else {
                        state.playlists.forEach { playlist ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onAddTrackToPlaylist(playlist, track)
                                    trackForPlaylistPicker = null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = VesperTealBright
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        trackForPlaylistPicker = null
                        showCreatePlaylistDialog = true
                    }
                ) {
                    Text(stringResource(R.string.action_new_playlist), color = VesperTealBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { trackForPlaylistPicker = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }

    // Create playlist dialog
    if (showCreatePlaylistDialog) {
        var playlistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = VesperBaseDark,
            titleContentColor = TextPrimary,
            title = { Text(stringResource(R.string.action_new_playlist)) },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    placeholder = { Text(stringResource(R.string.playlist_name_hint), color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VesperTeal,
                        unfocusedBorderColor = GlassBorderLight,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = VesperTeal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            onCreatePlaylist(playlistName)
                            showCreatePlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VesperTeal,
                        contentColor = TextOnTeal
                    ),
                    modifier = Modifier.testTag("confirm_create_playlist_button")
                ) {
                    Text(stringResource(R.string.action_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LibraryGlassTabBar(
    selectedTab: LibraryTab,
    onSelect: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        LibraryTab.SONGS to R.string.tab_songs,
        LibraryTab.ALBUMS to R.string.tab_albums,
        LibraryTab.ARTISTS to R.string.tab_artists,
        LibraryTab.PLAYLISTS to R.string.tab_playlists,
        LibraryTab.FOLDERS to R.string.tab_folders
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (tab, labelRes) ->
            val selected = tab == selectedTab
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) VesperTeal else GlassFill,
                border = BorderStroke(
                    1.dp,
                    if (selected) VesperTealBright else GlassBorderLight
                ),
                onClick = { onSelect(tab) },
                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) TextOnTeal else TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun TrackGlassRow(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row_${track.id}"),
        shape = RoundedCornerShape(18.dp),
        fillColor = if (isActive) VesperTealContainer else GlassFill,
        borderColor = if (isActive) VesperTeal.copy(alpha = 0.52f) else GlassBorderSubtle,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                AlbumArtImage(
                    albumArtUri = track.albumArtUri,
                    fallbackArtRes = track.fallbackArtRes,
                    contentDescription = stringResource(R.string.cd_album_art),
                    modifier = Modifier.fillMaxSize()
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(VesperDeepNight.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        WaveformBars(isPlaying = isPlaying)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isActive) VesperTealBright else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track.isPreview) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = VesperTealBright,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${track.artist} • ${formatDurationMs(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.action_favorite),
                    tint = if (isFavorite) VesperTeal else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AlbumGlassCard(album: AlbumGroup, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            ) {
                AlbumArtImage(
                    albumArtUri = album.albumArtUri,
                    fallbackArtRes = album.fallbackArtRes,
                    contentDescription = album.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(VesperDeepNight.copy(alpha = 0.68f))
                        .border(1.dp, VesperTeal.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = VesperTealBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${album.artist} • ${album.tracks.size} tracks",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArtistGlassRow(artist: ArtistGroup, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(GlassFillStrong)
                    .border(1.dp, GlassBorderLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = VesperTealBright,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${artist.albumCount} ${if (artist.albumCount == 1) "album" else "albums"} • ${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = VesperTealBright
            )
        }
    }
}

@Composable
private fun PlaylistGlassRow(
    playlist: PlaylistModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassFillStrong)
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = VesperTealBright
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.trackIds.size} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onDelete) {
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

@Composable
private fun FolderGlassRow(folder: FolderGroup, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VesperTealContainer)
                    .border(1.dp, VesperTeal.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = VesperTealBright
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${folder.tracks.size} tracks • ${formatBytes(folder.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}

@Composable
private fun CollectionDetailView(
    collection: CollectionFilter,
    state: VesperUiState,
    bottomPadding: Dp,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayAll: (List<Track>, Boolean) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoreOptions: (Track) -> Unit,
    onDeletePlaylist: (PlaylistModel) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit
) {
    val tracks = remember(collection, state.allTracks, state.playlists, state.favoriteIds) {
        when (collection) {
            is CollectionFilter.Album -> state.allTracks.filter {
                it.album.equals(collection.name, true) && it.artist.equals(collection.artist, true)
            }
            is CollectionFilter.Artist -> state.allTracks.filter {
                it.artist.equals(collection.name, true)
            }
            is CollectionFilter.Folder -> state.allTracks.filter {
                it.folderPath == collection.path
            }
            is CollectionFilter.Playlist -> {
                val ids = state.playlists.find { it.id == collection.playlistId }?.trackIds.orEmpty().toSet()
                state.allTracks.filter { it.id in ids }
            }
            is CollectionFilter.Favorites -> state.allTracks.filter { it.id in state.favoriteIds }
        }
    }

    val heroArt = tracks.firstOrNull()?.fallbackArtRes ?: pickFallbackArtRes(collection.toString())
    val heroArtUri = tracks.firstOrNull()?.albumArtUri
    val subtitle = when (collection) {
        is CollectionFilter.Album -> "${collection.artist} • ${tracks.size} tracks"
        is CollectionFilter.Artist -> "${tracks.size} offline songs"
        is CollectionFilter.Folder -> "${collection.name} • ${tracks.size} tracks"
        is CollectionFilter.Playlist -> "Offline playlist • ${tracks.size} tracks"
        is CollectionFilter.Favorites -> "Pinned favorites • ${tracks.size} tracks"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item("collection_hero") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtImage(
                        albumArtUri = heroArtUri,
                        fallbackArtRes = heroArt,
                        contentDescription = null,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collectionTitle(collection, state.playlists),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPlayAll(tracks, false) },
                                enabled = tracks.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VesperTeal,
                                    contentColor = TextOnTeal
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_play_all), style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onPlayAll(tracks, true) },
                                enabled = tracks.isNotEmpty(),
                                border = BorderStroke(1.dp, GlassBorderLight),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item("collection_empty") {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = VesperTealBright,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_album_detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(tracks, key = { it.id }) { track ->
                TrackGlassRow(
                    track = track,
                    isActive = state.currentTrack?.id == track.id,
                    isPlaying = state.isPlaying && state.currentTrack?.id == track.id,
                    isFavorite = track.id in state.favoriteIds,
                    onClick = { onPlayTrack(track, tracks) },
                    onToggleFavorite = { onToggleFavorite(track.id) },
                    onMoreClick = { onMoreOptions(track) }
                )
            }
        }
    }
}

@Composable
private fun OfflineEmptyLibraryState(
    bottomPadding: Dp,
    onScanDeviceClick: () -> Unit,
    onPickFolderClick: () -> Unit,
    onEnablePreviewsClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_offline_wave),
                        contentDescription = stringResource(R.string.cd_offline_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, GlassBorderLight, RoundedCornerShape(20.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OfflineBadge()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.empty_library_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_library_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onScanDeviceClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VesperTeal,
                            contentColor = TextOnTeal
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_scan_button")
                    ) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_scan_device), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onPickFolderClick,
                        border = BorderStroke(1.dp, GlassBorderLight),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GlassFill,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("empty_pick_folder_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_pick_folder), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onEnablePreviewsClick,
                        modifier = Modifier.testTag("empty_load_previews_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_load_previews),
                            color = VesperTealBright,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyState(bottomPadding: Dp) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .padding(bottom = bottomPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = VesperTealBright,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.empty_search_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.empty_search_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SheetOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
    }
}

private fun collectionTitle(collection: CollectionFilter, playlists: List<PlaylistModel>): String =
    when (collection) {
        is CollectionFilter.Album -> collection.name
        is CollectionFilter.Artist -> collection.name
        is CollectionFilter.Folder -> collection.name
        is CollectionFilter.Playlist -> playlists.find { it.id == collection.playlistId }?.name ?: "Playlist"
        is CollectionFilter.Favorites -> "Favorites"
    }
