package com.example.data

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

    suspend fun setEqEnabled(enabled: Boolean) = preferences.updateEqEnabled(enabled)
    suspend fun setEqBands(presetName: String, bands: List<Float>) = preferences.updateEqBands(presetName, bands)
    suspend fun setBassBoost(value: Float) = preferences.updateBassBoost(value)
    suspend fun setStereoWidth(value: Float) = preferences.updateStereoWidth(value)
    suspend fun setPreampGain(value: Float) = preferences.updatePreampGain(value)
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
}
