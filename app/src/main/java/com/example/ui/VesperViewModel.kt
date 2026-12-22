package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VesperAudioPlayer
import com.example.data.AlbumGroup
import com.example.data.AmbientPreviewGenerator
import com.example.data.ArtistGroup
import com.example.data.AudioPermissionState
import com.example.data.CollectionFilter
import com.example.data.DefaultBandLabels
import com.example.data.DiscoveredDeviceFolder
import com.example.data.EqPreset
import com.example.data.FolderGroup
import com.example.data.LibraryTab
import com.example.data.LocalAudioScanner
import com.example.data.MainDestination
import com.example.data.MediaStoreFolderScannerService
import com.example.data.MediaStoreScanOptions
import com.example.data.MediaStoreScanProgress
import com.example.data.PlaylistModel
import com.example.data.RepeatMode
import com.example.data.ScannedFolderEntity
import com.example.data.Track
import com.example.data.VesperDatabase
import com.example.data.VesperPreferences
import com.example.data.VesperRepository
import com.example.data.VesperSettings
import com.example.data.pickFallbackArtRes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SleepTimerState(
    val isActive: Boolean = false,
    val endOfTrack: Boolean = false,
    val totalSeconds: Int = 15 * 60,
    val remainingSeconds: Int = 0
)

data class VesperUiState(
    val isScanning: Boolean = false,
    val hasScannedDevice: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val permissionState: AudioPermissionState = AudioPermissionState.NOT_REQUESTED,
    val scanProgress: MediaStoreScanProgress = MediaStoreScanProgress(),
    val deviceFolders: List<DiscoveredDeviceFolder> = emptyList(),
    val statusBanner: String? = null,
    val currentDestination: MainDestination = MainDestination.LIBRARY,
    val selectedTab: LibraryTab = LibraryTab.SONGS,
    val activeCollection: CollectionFilter? = null,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val isPlayerExpanded: Boolean = false,
    val allTracks: List<Track> = emptyList(),
    val filteredTracks: List<Track> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val folders: List<FolderGroup> = emptyList(),
    val playlists: List<PlaylistModel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val scannedFolders: List<ScannedFolderEntity> = emptyList(),
    val queue: List<Track> = emptyList(),
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bandLabels: List<String> = DefaultBandLabels,
    val hardwareEqAvailable: Boolean = true,
    val playbackError: String? = null,
    val settings: VesperSettings = VesperSettings(),
    val sleepTimer: SleepTimerState = SleepTimerState()
)

class VesperViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VesperRepository(
        dao = VesperDatabase.getInstance(application).vesperDao(),
        preferences = VesperPreferences(application),
        scanner = LocalAudioScanner(application),
        previewGenerator = AmbientPreviewGenerator(application)
    )

    private val audioPlayer = VesperAudioPlayer(
        context = application,
        scope = viewModelScope,
        onTrackCompleted = { handleTrackCompleted() }
    )

    private val mediaStoreTracks = MutableStateFlow<List<Track>>(emptyList())
    private val rawDeviceFolders = MutableStateFlow<List<DiscoveredDeviceFolder>>(emptyList())
    private val serviceProgress = MutableStateFlow(MediaStoreScanProgress())
    private val previewTracks = MutableStateFlow<List<Track>>(emptyList())
    private val isSafScanning = MutableStateFlow(false)
    private val hasScannedDevice = MutableStateFlow(false)
    private val permissionState = MutableStateFlow(AudioPermissionState.NOT_REQUESTED)
    private val statusBanner = MutableStateFlow<String?>(null)
    private val currentDestination = MutableStateFlow(MainDestination.LIBRARY)
    private val selectedTab = MutableStateFlow(LibraryTab.SONGS)
    private val activeCollection = MutableStateFlow<CollectionFilter?>(null)
    private val isSearchActive = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val isPlayerExpanded = MutableStateFlow(false)
    private val queue = MutableStateFlow<List<Track>>(emptyList())
    private val currentTrack = MutableStateFlow<Track?>(null)
    private val sleepTimer = MutableStateFlow(SleepTimerState())
    private var sleepJob: Job? = null
    private var bannerJob: Job? = null

    private var scannerService: MediaStoreFolderScannerService? = null
    private var isServiceBound = false
    private var pendingScanOnBind = false
    private var serviceCollectorsJob: Job? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? MediaStoreFolderScannerService.LocalBinder ?: return
            val boundService = binder.getService()
            scannerService = boundService
            isServiceBound = true
            observeScannerService(boundService)

            if (pendingScanOnBind && boundService.hasAudioPermission()) {
                pendingScanOnBind = false
                triggerBoundMediaStoreScan()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serviceCollectorsJob?.cancel()
            scannerService = null
            isServiceBound = false
        }
    }

    private data class NavigationSlice(
        val destination: MainDestination,
        val tab: LibraryTab,
        val collection: CollectionFilter?,
        val searchActive: Boolean,
        val query: String,
        val playerExpanded: Boolean
    )

    private data class ScanSlice(
        val safScanning: Boolean,
        val scannedOnce: Boolean,
        val permission: AudioPermissionState,
        val progress: MediaStoreScanProgress,
        val deviceFolders: List<DiscoveredDeviceFolder>,
        val banner: String?
    )

    private data class LibrarySlice(
        val mediaStore: List<Track>,
        val imported: List<Track>,
        val previews: List<Track>,
        val favorites: Set<String>,
        val playlists: List<PlaylistModel>,
        val folders: List<ScannedFolderEntity>
    )

    private val navFlow = combine(
        currentDestination,
        selectedTab,
        activeCollection,
        isSearchActive,
        searchQuery
    ) { dest, tab, coll, sActive, q ->
        NavigationSlice(dest, tab, coll, sActive, q, false)
    }.combine(isPlayerExpanded) { slice, expanded ->
        slice.copy(playerExpanded = expanded)
    }

    private val scanFlow = combine(
        isSafScanning,
        hasScannedDevice,
        permissionState,
        serviceProgress,
        rawDeviceFolders
    ) { safScanning, scanned, perm, prog, devFolders ->
        ScanSlice(safScanning, scanned, perm, prog, devFolders, null)
    }.combine(statusBanner) { slice, banner ->
        slice.copy(banner = banner)
    }

    private val libraryFlow = combine(
        mediaStoreTracks,
        repository.importedTracksFlow,
        previewTracks,
        repository.favoriteIdsFlow,
        repository.playlistsFlow
    ) { ms, imp, prev, favs, pl ->
        LibrarySlice(ms, imp, prev, favs, pl, emptyList())
    }.combine(repository.scannedFoldersFlow) { slice, folders ->
        slice.copy(folders = folders)
    }

    val uiState: StateFlow<VesperUiState> = combine(
        navFlow,
        scanFlow,
        libraryFlow,
        audioPlayer.telemetry,
        repository.settingsFlow
    ) { nav, scan, lib, telemetry, settings ->
        Triple(Triple(nav, scan, lib), telemetry, settings)
    }.combine(combine(queue, currentTrack, sleepTimer) { q, curr, timer -> Triple(q, curr, timer) }) { left, right ->
        val (bundle, telemetry, settings) = left
        val (nav, scan, lib) = bundle
        val (qList, curr, timer) = right

        val excluded = settings.excludedFolderPaths
        val visibleMediaStoreTracks = lib.mediaStore.filter { it.folderPath !in excluded }

        val mappedDeviceFolders = scan.deviceFolders.map { folder ->
            folder.copy(isIncluded = folder.path !in excluded)
        }

        val combinedTracks = buildList {
            addAll(visibleMediaStoreTracks)
            addAll(lib.imported)
            if (settings.previewsEnabled) {
                addAll(lib.previews)
            }
        }.distinctBy { it.id }

        val queryTrim = nav.query.trim().lowercase()
        val filtered = if (queryTrim.isEmpty()) {
            combinedTracks
        } else {
            combinedTracks.filter { track ->
                track.title.lowercase().contains(queryTrim) ||
                    track.artist.lowercase().contains(queryTrim) ||
                    track.album.lowercase().contains(queryTrim) ||
                    track.folderName.lowercase().contains(queryTrim)
            }
        }

        val albums = combinedTracks
            .groupBy { "${it.album.lowercase()}|${it.artist.lowercase()}" }
            .values
            .map { groupTracks ->
                val first = groupTracks.first()
                AlbumGroup(
                    key = "${first.album}|${first.artist}",
                    name = first.album,
                    artist = first.artist,
                    tracks = groupTracks,
                    albumArtUri = groupTracks.firstNotNullOfOrNull { it.albumArtUri },
                    fallbackArtRes = pickFallbackArtRes(first.album)
                )
            }
            .sortedBy { it.name.lowercase() }

        val artists = combinedTracks
            .groupBy { it.artist.lowercase() }
            .values
            .map { groupTracks ->
                val first = groupTracks.first()
                ArtistGroup(
                    name = first.artist,
                    tracks = groupTracks,
                    albumCount = groupTracks.map { it.album.lowercase() }.distinct().size,
                    fallbackArtRes = pickFallbackArtRes(first.artist)
                )
            }
            .sortedBy { it.name.lowercase() }

        val folders = combinedTracks
            .groupBy { it.folderPath }
            .values
            .map { groupTracks ->
                val first = groupTracks.first()
                FolderGroup(
                    path = first.folderPath,
                    name = first.folderName,
                    tracks = groupTracks,
                    totalSizeBytes = groupTracks.sumOf { it.sizeBytes }
                )
            }
            .sortedBy { it.name.lowercase() }

        val activeCurrent = curr ?: combinedTracks.firstOrNull()
        val mergedProgress = if (scan.progress.lastScanTimestampMs > 0L) {
            scan.progress
        } else {
            scan.progress.copy(lastScanTimestampMs = settings.lastDeviceScanMs)
        }

        VesperUiState(
            isScanning = scan.safScanning || scan.progress.isScanning,
            hasScannedDevice = scan.scannedOnce,
            hasAudioPermission = scan.permission == AudioPermissionState.GRANTED,
            permissionState = scan.permission,
            scanProgress = mergedProgress,
            deviceFolders = mappedDeviceFolders,
            statusBanner = scan.banner,
            currentDestination = nav.destination,
            selectedTab = nav.tab,
            activeCollection = nav.collection,
            isSearchActive = nav.searchActive,
            searchQuery = nav.query,
            isPlayerExpanded = nav.playerExpanded,
            allTracks = combinedTracks,
            filteredTracks = filtered,
            albums = albums,
            artists = artists,
            folders = folders,
            playlists = lib.playlists,
            favoriteIds = lib.favorites,
            scannedFolders = lib.folders,
            queue = qList.ifEmpty { combinedTracks },
            currentTrack = activeCurrent,
            isPlaying = telemetry.isPlaying,
            isPreparing = telemetry.isPreparing,
            positionMs = telemetry.positionMs,
            durationMs = if (telemetry.durationMs > 0L) telemetry.durationMs else (activeCurrent?.durationMs ?: 0L),
            bandLabels = telemetry.bandLabels,
            hardwareEqAvailable = telemetry.hardwareEqAvailable,
            playbackError = telemetry.errorMessage,
            settings = settings,
            sleepTimer = timer
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VesperUiState()
    )

    init {
        bindScannerService()
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                audioPlayer.applySettings(settings)
            }
        }
        viewModelScope.launch {
            loadAmbientPreviewsInternal()
        }
    }

    private fun bindScannerService() {
        val app = getApplication<Application>()
        val intent = Intent(app, MediaStoreFolderScannerService::class.java)
        runCatching {
            app.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    private fun observeScannerService(service: MediaStoreFolderScannerService) {
        serviceCollectorsJob?.cancel()
        serviceCollectorsJob = viewModelScope.launch {
            launch {
                service.progress.collect { prog ->
                    serviceProgress.value = prog
                }
            }
            launch {
                service.discoveredTracks.collect { tracks ->
                    mediaStoreTracks.value = tracks
                    if (tracks.isNotEmpty() && currentTrack.value == null) {
                        currentTrack.value = tracks.first()
                        queue.value = tracks
                    }
                }
            }
            launch {
                service.discoveredFolders.collect { folders ->
                    rawDeviceFolders.value = folders
                }
            }
        }
    }

    private suspend fun loadAmbientPreviewsInternal() {
        val previews = repository.ensureAmbientPreviews()
        previewTracks.value = previews
        if (currentTrack.value == null && previews.isNotEmpty()) {
            currentTrack.value = previews.first()
            queue.value = previews
        }
    }

    fun refreshPermissionState(
        granted: Boolean,
        shouldShowRationale: Boolean,
        autoScanIfNewlyGranted: Boolean = false
    ) {
        viewModelScope.launch {
            val previouslyGranted = permissionState.value == AudioPermissionState.GRANTED
            val settings = repository.settingsFlow.first()
            val nextState = when {
                granted -> AudioPermissionState.GRANTED
                shouldShowRationale -> AudioPermissionState.SHOW_RATIONALE
                settings.hasRequestedAudioPermission -> AudioPermissionState.PERMANENTLY_DENIED
                else -> AudioPermissionState.NOT_REQUESTED
            }
            permissionState.value = nextState

            if (granted) {
                scannerService?.registerMediaObserverIfPermitted()
                if ((autoScanIfNewlyGranted && !previouslyGranted) || !hasScannedDevice.value) {
                    scanDeviceMusic()
                }
            }
        }
    }

    fun onPermissionRequestLaunched() {
        viewModelScope.launch {
            repository.markAudioPermissionRequested()
        }
    }

    fun onPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        viewModelScope.launch {
            repository.markAudioPermissionRequested()
            val nextState = when {
                granted -> AudioPermissionState.GRANTED
                shouldShowRationale -> AudioPermissionState.SHOW_RATIONALE
                else -> AudioPermissionState.PERMANENTLY_DENIED
            }
            permissionState.value = nextState

            if (granted) {
                scanDeviceMusic()
            } else if (shouldShowRationale) {
                showBanner("Audio access is needed to auto-discover device music folders.")
            } else {
                showBanner("Permission disabled — open app settings or use manual folder picker.")
            }
        }
    }

    fun scanDeviceMusic() {
        if (permissionState.value != AudioPermissionState.GRANTED) {
            return
        }
        val boundService = scannerService
        if (boundService != null) {
            triggerBoundMediaStoreScan()
        } else {
            pendingScanOnBind = true
            bindScannerService()
        }
    }

    private fun triggerBoundMediaStoreScan() {
        val service = scannerService ?: return
        viewModelScope.launch {
            val settings = repository.settingsFlow.first()
            val options = MediaStoreScanOptions(
                musicOnly = settings.scanMusicOnly,
                skipShortClips = settings.scanSkipShortClips
            )
            service.startScan(options) { trackCount, folderCount, timestampMs ->
                viewModelScope.launch {
                    hasScannedDevice.value = true
                    repository.setLastDeviceScanMs(timestampMs)
                    if (trackCount > 0) {
                        showBanner("Found $trackCount ${if (trackCount == 1) "track" else "tracks"} in $folderCount ${if (folderCount == 1) "folder" else "folders"}.")
                    } else {
                        showBanner("No device audio matched the current scan filters.")
                    }
                }
            }
        }
    }

    fun cancelDeviceScan() {
        scannerService?.cancelScan()
        showBanner("Scan canceled.")
    }

    fun setScanMusicOnly(enabled: Boolean) {
        viewModelScope.launch {
            repository.setScanMusicOnly(enabled)
            if (permissionState.value == AudioPermissionState.GRANTED) {
                triggerBoundMediaStoreScan()
            }
        }
    }

    fun setScanSkipShortClips(enabled: Boolean) {
        viewModelScope.launch {
            repository.setScanSkipShortClips(enabled)
            if (permissionState.value == AudioPermissionState.GRANTED) {
                triggerBoundMediaStoreScan()
            }
        }
    }

    fun toggleDeviceFolderIncluded(folderPath: String, included: Boolean) {
        viewModelScope.launch {
            repository.setFolderExcluded(folderPath, excluded = !included)
        }
    }

    fun scanFolderTree(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            isSafScanning.value = true
            val added = repository.scanAndSaveFolder(treeUri)
            isSafScanning.value = false
            showBanner(
                if (added > 0) "Indexed $added ${if (added == 1) "track" else "tracks"} from folder."
                else "No playable audio files found in that folder."
            )
        }
    }

    fun rescanFolder(folder: ScannedFolderEntity) {
        scanFolderTree(Uri.parse(folder.treeUri))
    }

    fun removeScannedFolder(folder: ScannedFolderEntity) {
        viewModelScope.launch {
            repository.removeScannedFolder(folder.treeUri)
            showBanner("Removed folder \"${folder.displayName}\".")
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            uris.forEach { uri ->
                runCatching {
                    getApplication<Application>().contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            isSafScanning.value = true
            val added = repository.importAudioFiles(uris)
            isSafScanning.value = false
            showBanner("Imported $added ${if (added == 1) "file" else "files"}.")
        }
    }

    fun setPreviewsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPreviewsEnabled(enabled)
            if (enabled) {
                loadAmbientPreviewsInternal()
                showBanner("Ambient preview tracks enabled.")
            } else {
                showBanner("Ambient preview tracks hidden.")
            }
        }
    }

    fun removeImportedTrack(track: Track) {
        viewModelScope.launch {
            repository.removeImportedTrack(track.id)
            showBanner("Removed \"${track.title}\" from library.")
        }
    }

    // Navigation
    fun selectDestination(destination: MainDestination) {
        currentDestination.value = destination
        isPlayerExpanded.value = false
    }

    fun selectLibraryTab(tab: LibraryTab) {
        selectedTab.value = tab
        activeCollection.value = null
    }

    fun openCollection(collection: CollectionFilter) {
        activeCollection.value = collection
    }

    fun closeCollection() {
        activeCollection.value = null
    }

    fun toggleSearch() {
        val next = !isSearchActive.value
        isSearchActive.value = next
        if (!next) searchQuery.value = ""
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun expandPlayer() {
        if (uiState.value.currentTrack != null) {
            isPlayerExpanded.value = true
        }
    }

    fun minimizePlayer() {
        isPlayerExpanded.value = false
    }

    // Playback
    fun playTrack(track: Track, contextQueue: List<Track> = uiState.value.allTracks) {
        val newQueue = contextQueue.ifEmpty { listOf(track) }
        queue.value = newQueue
        currentTrack.value = track
        audioPlayer.playTrack(track, autoStart = true)
    }

    fun playAll(tracks: List<Track>, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val playQueue = if (shuffle) tracks.shuffled() else tracks
        viewModelScope.launch {
            repository.setShuffle(shuffle)
        }
        playTrack(playQueue.first(), playQueue)
    }

    fun togglePlayPause() {
        val active = currentTrack.value ?: uiState.value.allTracks.firstOrNull()
        if (active == null) return
        currentTrack.value = active
        audioPlayer.togglePlayPause(fallbackTrack = active)
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }

    fun playNext() {
        val list = uiState.value.queue.ifEmpty { uiState.value.allTracks }
        if (list.isEmpty()) return
        val curr = currentTrack.value
        val nextTrack = if (uiState.value.settings.shuffleEnabled && list.size > 1) {
            list.filter { it.id != curr?.id }.random()
        } else {
            val idx = list.indexOfFirst { it.id == curr?.id }
            list[(idx + 1).mod(list.size)]
        }
        currentTrack.value = nextTrack
        audioPlayer.playTrack(nextTrack, autoStart = true)
    }

    fun playPrevious() {
        if (audioPlayer.telemetry.value.positionMs > 3000L) {
            audioPlayer.seekTo(0L)
            return
        }
        val list = uiState.value.queue.ifEmpty { uiState.value.allTracks }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == currentTrack.value?.id }
        val prevIdx = if (idx <= 0) list.lastIndex else idx - 1
        val prevTrack = list[prevIdx]
        currentTrack.value = prevTrack
        audioPlayer.playTrack(prevTrack, autoStart = true)
    }

    fun enqueueNext(track: Track) {
        val currentList = uiState.value.queue.toMutableList()
        val existingIdx = currentList.indexOfFirst { it.id == track.id }
        if (existingIdx >= 0) currentList.removeAt(existingIdx)
        val currIdx = currentList.indexOfFirst { it.id == currentTrack.value?.id }
        val insertIdx = (currIdx + 1).coerceIn(0, currentList.size)
        currentList.add(insertIdx, track)
        queue.value = currentList
        showBanner("\"${track.title}\" will play next.")
    }

    fun toggleShuffle() {
        viewModelScope.launch {
            repository.setShuffle(!uiState.value.settings.shuffleEnabled)
        }
    }

    fun cycleRepeatMode() {
        viewModelScope.launch {
            repository.setRepeatMode(uiState.value.settings.repeatMode.next())
        }
    }

    private fun handleTrackCompleted() {
        val timer = sleepTimer.value
        if (timer.isActive && timer.endOfTrack) {
            cancelSleepTimer()
            audioPlayer.pause()
            showBanner("Sleep timer paused playback.")
            return
        }

        val list = uiState.value.queue.ifEmpty { uiState.value.allTracks }
        if (list.isEmpty()) return

        when (uiState.value.settings.repeatMode) {
            RepeatMode.ONE -> {
                currentTrack.value?.let { audioPlayer.playTrack(it, autoStart = true) }
            }
            RepeatMode.ALL -> {
                playNext()
            }
            RepeatMode.OFF -> {
                if (uiState.value.settings.shuffleEnabled && list.size > 1) {
                    playNext()
                } else {
                    val idx = list.indexOfFirst { it.id == currentTrack.value?.id }
                    if (idx >= 0 && idx < list.lastIndex) {
                        val nextTrack = list[idx + 1]
                        currentTrack.value = nextTrack
                        audioPlayer.playTrack(nextTrack, autoStart = true)
                    } else {
                        audioPlayer.pause()
                    }
                }
            }
        }
    }

    // Favorites & Playlists
    fun toggleFavorite(trackId: String) {
        viewModelScope.launch {
            val isFav = trackId in uiState.value.favoriteIds
            repository.toggleFavorite(trackId, isFav)
        }
    }

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.createPlaylist(trimmed)
            showBanner("Created playlist \"$trimmed\".")
        }
    }

    fun deletePlaylist(playlist: PlaylistModel) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            if (activeCollection.value is CollectionFilter.Playlist &&
                (activeCollection.value as CollectionFilter.Playlist).playlistId == playlist.id
            ) {
                activeCollection.value = null
            }
            showBanner("Deleted playlist \"${playlist.name}\".")
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistModel, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlist.id, track.id)
            showBanner("Added to \"${playlist.name}\".")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    // Equalizer
    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setEqEnabled(enabled) }
    }

    fun selectEqPreset(preset: EqPreset) {
        viewModelScope.launch {
            repository.setEqEnabled(true)
            repository.setEqBands(preset.name, preset.bands)
        }
    }

    fun updateEqBand(index: Int, value: Float) {
        val bands = uiState.value.settings.eqBands.toMutableList()
        if (index !in bands.indices) return
        bands[index] = value.coerceIn(-1f, 1f)
        viewModelScope.launch {
            repository.setEqEnabled(true)
            repository.setEqBands("Custom", bands)
        }
    }

    fun updateBassBoost(value: Float) {
        viewModelScope.launch { repository.setBassBoost(value) }
    }

    fun updateStereoWidth(value: Float) {
        viewModelScope.launch { repository.setStereoWidth(value) }
    }

    fun updatePreampGain(value: Float) {
        viewModelScope.launch { repository.setPreampGain(value) }
    }

    fun resetEqualizer() {
        viewModelScope.launch {
            repository.setEqBands("Flat", listOf(0f, 0f, 0f, 0f, 0f))
            repository.setBassBoost(0f)
            repository.setStereoWidth(0f)
            repository.setPreampGain(0.85f)
        }
    }

    // Sleep Timer
    fun setSleepFadeOut(enabled: Boolean) {
        viewModelScope.launch { repository.setSleepFadeOut(enabled) }
    }

    fun startSleepTimerMinutes(minutes: Int) {
        sleepJob?.cancel()
        audioPlayer.setFadeMultiplier(1f)
        val totalSec = (minutes.coerceIn(1, 120)) * 60
        sleepTimer.value = SleepTimerState(
            isActive = true,
            endOfTrack = false,
            totalSeconds = totalSec,
            remainingSeconds = totalSec
        )
        showBanner("Sleep timer set for $minutes min.")
        sleepJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val curr = sleepTimer.value
                if (!curr.isActive || curr.endOfTrack) break
                val next = (curr.remainingSeconds - 1).coerceAtLeast(0)
                sleepTimer.value = curr.copy(remainingSeconds = next)

                if (uiState.value.settings.sleepFadeOut && next in 1..10) {
                    audioPlayer.setFadeMultiplier(next / 10f)
                }

                if (next == 0) {
                    audioPlayer.pause()
                    audioPlayer.setFadeMultiplier(1f)
                    sleepTimer.value = SleepTimerState(isActive = false, totalSeconds = curr.totalSeconds)
                    showBanner("Sleep timer finished — playback paused.")
                    break
                }
            }
        }
    }

    fun startSleepEndOfTrack() {
        sleepJob?.cancel()
        audioPlayer.setFadeMultiplier(1f)
        sleepTimer.value = SleepTimerState(
            isActive = true,
            endOfTrack = true,
            totalSeconds = 0,
            remainingSeconds = 0
        )
        showBanner("Playback will pause after this track.")
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        audioPlayer.setFadeMultiplier(1f)
        sleepTimer.value = SleepTimerState(
            isActive = false,
            endOfTrack = false,
            totalSeconds = sleepTimer.value.totalSeconds.coerceAtLeast(60),
            remainingSeconds = 0
        )
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        statusBanner.value = null
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        statusBanner.value = message
        bannerJob = viewModelScope.launch {
            delay(3200L)
            statusBanner.value = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        serviceCollectorsJob?.cancel()
        if (isServiceBound) {
            runCatching { getApplication<Application>().unbindService(serviceConnection) }
            isServiceBound = false
        }
        sleepJob?.cancel()
        audioPlayer.release()
    }
}
