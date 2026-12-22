package com.example.data

import android.Manifest
import android.app.Service
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Bound Android service that discovers local audio files and storage folders
 * through MediaStore with live progress reporting, cancellation support,
 * and automatic ContentObserver change detection.
 */
class MediaStoreFolderScannerService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): MediaStoreFolderScannerService = this@MediaStoreFolderScannerService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var scanJob: Job? = null
    private var contentObserver: ContentObserver? = null

    private val _progress = MutableStateFlow(MediaStoreScanProgress())
    val progress: StateFlow<MediaStoreScanProgress> = _progress.asStateFlow()

    private val _discoveredTracks = MutableStateFlow<List<Track>>(emptyList())
    val discoveredTracks: StateFlow<List<Track>> = _discoveredTracks.asStateFlow()

    private val _discoveredFolders = MutableStateFlow<List<DiscoveredDeviceFolder>>(emptyList())
    val discoveredFolders: StateFlow<List<DiscoveredDeviceFolder>> = _discoveredFolders.asStateFlow()

    override fun onBind(intent: Intent?): IBinder {
        registerMediaObserverIfPermitted()
        return binder
    }

    override fun onDestroy() {
        unregisterMediaObserver()
        scanJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    fun hasAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun registerMediaObserverIfPermitted() {
        if (contentObserver != null || !hasAudioPermission()) return
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                if (!_progress.value.isScanning) {
                    _progress.value = _progress.value.copy(hasPendingChanges = true)
                }
            }
        }
        val targetUri = audioCollectionUri()
        runCatching {
            contentResolver.registerContentObserver(targetUri, true, observer)
            contentObserver = observer
        }
    }

    private fun unregisterMediaObserver() {
        contentObserver?.let { observer ->
            runCatching { contentResolver.unregisterContentObserver(observer) }
        }
        contentObserver = null
    }

    fun cancelScan() {
        scanJob?.cancel()
        scanJob = null
        _progress.value = _progress.value.copy(
            isScanning = false,
            currentFolder = "",
            errorMessage = null
        )
    }

    fun startScan(
        options: MediaStoreScanOptions = MediaStoreScanOptions(),
        onFinished: ((tracksFound: Int, foldersFound: Int, timestampMs: Long) -> Unit)? = null
    ) {
        if (!hasAudioPermission()) {
            _progress.value = _progress.value.copy(
                isScanning = false,
                currentFolder = "",
                errorMessage = "Audio permission is required to scan device storage."
            )
            return
        }

        registerMediaObserverIfPermitted()
        scanJob?.cancel()

        scanJob = serviceScope.launch {
            _progress.value = _progress.value.copy(
                isScanning = true,
                scannedCount = 0,
                totalCount = 0,
                currentFolder = "Querying local storage...",
                hasPendingChanges = false,
                errorMessage = null
            )

            try {
                val (tracks, folders) = queryMediaStoreWithProgress(options)
                val finishedAt = System.currentTimeMillis()
                _discoveredTracks.value = tracks
                _discoveredFolders.value = folders
                _progress.value = MediaStoreScanProgress(
                    isScanning = false,
                    scannedCount = tracks.size,
                    totalCount = tracks.size,
                    currentFolder = "",
                    lastScanTimestampMs = finishedAt,
                    hasPendingChanges = false,
                    errorMessage = null
                )
                onFinished?.invoke(tracks.size, folders.size, finishedAt)
            } catch (ce: CancellationException) {
                throw ce
            } catch (se: SecurityException) {
                _progress.value = _progress.value.copy(
                    isScanning = false,
                    currentFolder = "",
                    errorMessage = "Storage access denied. Grant audio permission to scan."
                )
            } catch (e: Exception) {
                _progress.value = _progress.value.copy(
                    isScanning = false,
                    currentFolder = "",
                    errorMessage = e.message ?: "Unable to complete local storage scan."
                )
            }
        }
    }

    private suspend fun queryMediaStoreWithProgress(
        options: MediaStoreScanOptions
    ): Pair<List<Track>, List<DiscoveredDeviceFolder>> {
        val collection = audioCollectionUri()
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
        }.toTypedArray()

        val minDuration = if (options.skipShortClips) 30_000L else options.minDurationMs
        val selectionParts = mutableListOf<String>()
        val selectionArgs = mutableListOf<String>()

        if (options.musicOnly) {
            selectionParts.add("${MediaStore.Audio.Media.IS_MUSIC} != 0")
        }
        selectionParts.add("${MediaStore.Audio.Media.DURATION} >= ?")
        selectionArgs.add(minDuration.toString())

        val selection = selectionParts.joinToString(" AND ")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        val tracks = mutableListOf<Track>()
        val formatsByFolder = mutableMapOf<String, MutableSet<String>>()

        contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs.toTypedArray(),
            sortOrder
        )?.use { cursor ->
            val total = cursor.count
            _progress.value = _progress.value.copy(totalCount = total)

            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val displayCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else -1
            val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else -1

            var processed = 0
            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()

                val mediaId = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                val rawArtist = cursor.getString(artistCol)
                val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                val rawAlbum = cursor.getString(albumCol)
                val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Single" else rawAlbum
                val albumId = cursor.getLong(albumIdCol)
                val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                val dateAdded = cursor.getLong(dateCol) * 1000L
                val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                val displayName = if (displayCol >= 0) cursor.getString(displayCol) else null

                val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                val bucketName = if (bucketCol >= 0) cursor.getString(bucketCol) else null
                val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null

                val folderPath = when {
                    !relPath.isNullOrBlank() -> relPath.trimEnd('/')
                    !dataPath.isNullOrBlank() -> File(dataPath).parent ?: "Device Audio"
                    else -> "Device Audio"
                }
                val folderName = when {
                    !bucketName.isNullOrBlank() -> bucketName
                    else -> folderPath.substringAfterLast('/').ifBlank { "Device Audio" }
                }

                val formatLabel = resolveFormatLabel(displayName, mimeType)
                formatsByFolder.getOrPut(folderPath) { mutableSetOf() }.add(formatLabel)

                val contentUri = ContentUris.withAppendedId(collection, mediaId)
                val artUri = if (albumId > 0L) {
                    ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()
                } else null

                tracks.add(
                    Track(
                        id = "ms_$mediaId",
                        title = title,
                        artist = artist,
                        album = album,
                        folderName = folderName,
                        folderPath = folderPath,
                        durationMs = durationMs,
                        uriString = contentUri.toString(),
                        albumArtUri = artUri,
                        fallbackArtRes = pickFallbackArtRes("$album|$title"),
                        sizeBytes = sizeBytes,
                        dateAdded = dateAdded,
                        source = TrackSource.MEDIA_STORE
                    )
                )

                processed++
                if (processed == 1 || processed % 10 == 0 || processed == total) {
                    _progress.value = _progress.value.copy(
                        scannedCount = processed,
                        totalCount = total,
                        currentFolder = folderName
                    )
                }
            }
        }

        val folders = tracks
            .groupBy { it.folderPath }
            .values
            .map { folderTracks ->
                val first = folderTracks.first()
                DiscoveredDeviceFolder(
                    path = first.folderPath,
                    name = first.folderName,
                    trackCount = folderTracks.size,
                    totalSizeBytes = folderTracks.sumOf { it.sizeBytes },
                    totalDurationMs = folderTracks.sumOf { it.durationMs },
                    formats = formatsByFolder[first.folderPath]?.sorted() ?: emptyList(),
                    isIncluded = true
                )
            }
            .sortedByDescending { it.trackCount }

        return tracks to folders
    }

    private fun audioCollectionUri(): Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

    private fun resolveFormatLabel(displayName: String?, mimeType: String?): String {
        val ext = displayName?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }
        if (ext != null && ext.length <= 5) {
            return ext.uppercase()
        }
        return when (mimeType?.lowercase()) {
            "audio/mpeg", "audio/mp3" -> "MP3"
            "audio/flac" -> "FLAC"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "M4A"
            "audio/wav", "audio/x-wav" -> "WAV"
            "audio/ogg" -> "OGG"
            "audio/opus" -> "OPUS"
            "audio/aac" -> "AAC"
            else -> "AUDIO"
        }
    }
}
