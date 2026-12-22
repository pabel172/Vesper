package com.example.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalAudioScanner(private val context: Context) {

    private val audioExtensions = setOf(
        "mp3", "m4a", "flac", "wav", "ogg", "aac", "opus", "wma"
    )

    suspend fun scanMediaStore(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 3000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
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

                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val folderPath = when {
                        !relPath.isNullOrBlank() -> relPath.trimEnd('/')
                        !dataPath.isNullOrBlank() -> File(dataPath).parent ?: "Device Audio"
                        else -> "Device Audio"
                    }
                    val folderName = folderPath.substringAfterLast('/').ifBlank { "Device Audio" }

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
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        tracks
    }

    suspend fun scanDocumentTree(treeUri: Uri): Pair<String, List<ImportedTrackEntity>> =
        withContext(Dispatchers.IO) {
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val folderLabel = rootDocId
                .substringAfterLast(':')
                .substringAfterLast('/')
                .ifBlank { "Local Folder" }
            val folderKey = treeUri.toString()
            val results = mutableListOf<ImportedTrackEntity>()

            fun traverse(parentDocId: String, currentFolderName: String, depth: Int) {
                if (depth > 4) return
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                )

                try {
                    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                        val docIdCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                        while (cursor.moveToNext()) {
                            val docId = cursor.getString(docIdCol) ?: continue
                            val name = cursor.getString(nameCol) ?: "Audio"
                            val mime = cursor.getString(mimeCol) ?: ""
                            val size = cursor.getLong(sizeCol).coerceAtLeast(0L)

                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                traverse(docId, name, depth + 1)
                            } else {
                                val ext = name.substringAfterLast('.', "").lowercase()
                                if (mime.startsWith("audio/") || ext in audioExtensions) {
                                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                    results.add(
                                        extractTrackMetadata(
                                            uri = docUri,
                                            fallbackName = name,
                                            folderName = currentFolderName,
                                            folderPath = folderKey,
                                            sizeBytes = size
                                        )
                                    )
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Ignore unreadable sub-entries cleanly
                }
            }

            traverse(rootDocId, folderLabel, 0)
            folderLabel to results
        }

    suspend fun importAudioUris(uris: List<Uri>): List<ImportedTrackEntity> =
        withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                runCatching {
                    val (displayName, size) = queryOpenableInfo(uri)
                    extractTrackMetadata(
                        uri = uri,
                        fallbackName = displayName,
                        folderName = "Imported",
                        folderPath = "saf://imported",
                        sizeBytes = size
                    )
                }.getOrNull()
            }
        }

    private fun queryOpenableInfo(uri: Uri): Pair<String, Long> {
        var name = "Audio Track"
        var size = 0L
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameCol >= 0) cursor.getString(nameCol)?.let { name = it }
                if (sizeCol >= 0) size = cursor.getLong(sizeCol).coerceAtLeast(0L)
            }
        }
        return name to size
    }

    private fun extractTrackMetadata(
        uri: Uri,
        fallbackName: String,
        folderName: String,
        folderPath: String,
        sizeBytes: Long
    ): ImportedTrackEntity {
        val cleanName = fallbackName.substringBeforeLast('.').ifBlank { fallbackName }
        var title = cleanName
        var artist = "Unknown Artist"
        var album = folderName
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }
                ?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.let { durationMs = it.coerceAtLeast(0L) }
        } catch (_: Exception) {
            // Keep graceful filename fallback
        } finally {
            runCatching { retriever.release() }
        }

        val id = "saf_${uri.toString().hashCode().toUInt()}"
        return ImportedTrackEntity(
            id = id,
            title = title,
            artist = artist,
            album = album,
            folderName = folderName,
            folderPath = folderPath,
            durationMs = durationMs,
            uriString = uri.toString(),
            sizeBytes = sizeBytes,
            dateAdded = System.currentTimeMillis()
        )
    }
}
