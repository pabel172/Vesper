package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class VesperRepository(
    private val dao: VesperDao,
    private val preferences: VesperPreferences,
    private val scanner: LocalAudioScanner,
    private val previewGenerator: AmbientPreviewGenerator
) {
    val settingsFlow: Flow<VesperSettings> = preferences.settingsFlow

    val favoriteIdsFlow: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    val playHistoryMapFlow: Flow<Map<String, TrackPlayStats>> = dao.observePlayHistory().map { list ->
        list.associate { entity ->
            entity.trackId to TrackPlayStats(
                trackId = entity.trackId,
                playCount = entity.playCount,
                lastPlayedAt = entity.lastPlayedAt,
                totalListenMs = entity.totalListenMs
            )
        }
    }

    val lyricsMapFlow: Flow<Map<String, TrackLyrics>> = dao.observeAllLyrics().map { list ->
        list.associate { entity ->
            entity.trackId to LrcParser.parse(entity.trackId, entity.rawLrc)
        }
    }

    val playlistsFlow: Flow<List<PlaylistModel>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistRefs()
    ) { playlists, refs ->
        val refsByPlaylist = refs.groupBy { it.playlistId }
        playlists.map { entity ->
            PlaylistModel(
                id = entity.id,
                name = entity.name,
                trackIds = refsByPlaylist[entity.id]?.map { it.trackId } ?: emptyList(),
                createdAt = entity.createdAt
            )
        }
    }

    val importedTracksFlow: Flow<List<Track>> = dao.observeImportedTracks().map { entities ->
        entities.map { entity ->
            Track(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                folderName = entity.folderName,
                folderPath = entity.folderPath,
                durationMs = entity.durationMs,
                uriString = entity.uriString,
                albumArtUri = null,
                fallbackArtRes = pickFallbackArtRes("${entity.album}|${entity.title}"),
                sizeBytes = entity.sizeBytes,
                dateAdded = entity.dateAdded,
                source = TrackSource.SAF_IMPORT
            )
        }
    }

    val scannedFoldersFlow: Flow<List<ScannedFolderEntity>> = dao.observeScannedFolders()

    suspend fun scanDeviceMediaStore(): List<Track> = scanner.scanMediaStore()

    suspend fun ensureAmbientPreviews(): List<Track> = previewGenerator.ensurePreviewTracks()

    suspend fun scanAndSaveFolder(treeUri: Uri): Int {
        val (folderName, tracks) = scanner.scanDocumentTree(treeUri)
        val folderKey = treeUri.toString()
        dao.deleteImportedTracksByFolder(folderKey)
        if (tracks.isNotEmpty()) {
            dao.insertImportedTracks(tracks)
        }
        dao.upsertScannedFolder(
            ScannedFolderEntity(
                treeUri = folderKey,
                displayName = folderName,
                trackCount = tracks.size,
                lastScannedAt = System.currentTimeMillis()
            )
        )
        return tracks.size
    }

    suspend fun removeScannedFolder(treeUri: String) {
        dao.deleteImportedTracksByFolder(treeUri)
        dao.deleteScannedFolder(treeUri)
    }

    suspend fun importAudioFiles(uris: List<Uri>): Int {
        val tracks = scanner.importAudioUris(uris)
        if (tracks.isNotEmpty()) {
            dao.insertImportedTracks(tracks)
        }
        return tracks.size
    }

    suspend fun removeImportedTrack(trackId: String) {
        dao.deleteImportedTrack(trackId)
    }

    suspend fun toggleFavorite(trackId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(trackId)
        } else {
            dao.insertFavorite(FavoriteTrackEntity(trackId))
        }
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    // Play history stats
    suspend fun recordTrackStarted(trackId: String) {
        val existing = dao.getPlayHistory(trackId)
        val updated = PlayHistoryEntity(
            trackId = trackId,
            playCount = (existing?.playCount ?: 0) + 1,
            lastPlayedAt = System.currentTimeMillis(),
            totalListenMs = existing?.totalListenMs ?: 0L
        )
        dao.upsertPlayHistory(updated)
    }

    suspend fun addTrackListenDuration(trackId: String, deltaMs: Long) {
        if (deltaMs <= 0L) return
        val existing = dao.getPlayHistory(trackId)
        val updated = PlayHistoryEntity(
            trackId = trackId,
            playCount = existing?.playCount ?: 1,
            lastPlayedAt = System.currentTimeMillis(),
            totalListenMs = (existing?.totalListenMs ?: 0L) + deltaMs
        )
        dao.upsertPlayHistory(updated)
    }

    suspend fun clearPlayHistory() {
        dao.clearPlayHistory()
    }

    // Synced LRC lyrics
    suspend fun importLyricsFromUri(context: Context, trackId: String, uri: Uri): TrackLyrics? {
        val text = LrcParser.readTextFromUri(context, uri) ?: return null
        dao.upsertLyrics(TrackLyricsEntity(trackId = trackId, rawLrc = text))
        return LrcParser.parse(trackId, text)
    }

    suspend fun saveRawLyrics(trackId: String, rawLrc: String) {
        dao.upsertLyrics(TrackLyricsEntity(trackId = trackId, rawLrc = rawLrc))
    }

    suspend fun deleteLyrics(trackId: String) {
        dao.deleteLyrics(trackId)
    }

    // Preferences
    suspend fun setEqEnabled(enabled: Boolean) = preferences.updateEqEnabled(enabled)
    suspend fun setEqBands(presetName: String, bands: List<Float>) = preferences.updateEqBands(presetName, bands)
    suspend fun setBassBoost(value: Float) = preferences.updateBassBoost(value)
    suspend fun setStereoWidth(value: Float) = preferences.updateStereoWidth(value)
    suspend fun setPreampGain(value: Float) = preferences.updatePreampGain(value)
    suspend fun setPlaybackSpeed(speed: Float) = preferences.updatePlaybackSpeed(speed)
    suspend fun setPlaybackPitch(pitch: Float) = preferences.updatePlaybackPitch(pitch)
    suspend fun setCrossfadeSeconds(seconds: Int) = preferences.updateCrossfadeSeconds(seconds)
    suspend fun setShuffle(enabled: Boolean) = preferences.updateShuffle(enabled)
    suspend fun setRepeatMode(mode: RepeatMode) = preferences.updateRepeatMode(mode)
    suspend fun setSleepFadeOut(enabled: Boolean) = preferences.updateSleepFadeOut(enabled)
    suspend fun setPreviewsEnabled(enabled: Boolean) = preferences.updatePreviewsEnabled(enabled)
    suspend fun setScanMusicOnly(enabled: Boolean) = preferences.updateScanMusicOnly(enabled)
    suspend fun setScanSkipShortClips(enabled: Boolean) = preferences.updateScanSkipShortClips(enabled)
    suspend fun setFolderExcluded(folderPath: String, excluded: Boolean) =
        preferences.setFolderExcluded(folderPath, excluded)
    suspend fun markAudioPermissionRequested() = preferences.markAudioPermissionRequested()
    suspend fun setLastDeviceScanMs(timestampMs: Long) = preferences.updateLastDeviceScanMs(timestampMs)
    suspend fun setSongSort(order: SongSortOrder, ascending: Boolean) = preferences.updateSongSort(order, ascending)
    suspend fun setAccentThemeMode(mode: AccentThemeMode) = preferences.updateAccentThemeMode(mode)
}
