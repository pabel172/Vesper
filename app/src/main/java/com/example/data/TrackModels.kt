package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class MainDestination {
    LIBRARY,
    SCANNER,
    EQUALIZER,
    SLEEP
}

enum class LibraryTab {
    SONGS,
    ALBUMS,
    ARTISTS,
    PLAYLISTS,
    FOLDERS
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class TrackSource {
    MEDIA_STORE,
    SAF_IMPORT,
    AMBIENT_PREVIEW
}

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val folderPath: String,
    val durationMs: Long,
    val uriString: String,
    val albumArtUri: String? = null,
    @DrawableRes val fallbackArtRes: Int = R.drawable.img_album_nebula,
    val sizeBytes: Long = 0L,
    val dateAdded: Long = 0L,
    val source: TrackSource = TrackSource.MEDIA_STORE
) {
    val isPreview: Boolean get() = source == TrackSource.AMBIENT_PREVIEW
}

data class AlbumGroup(
    val key: String,
    val name: String,
    val artist: String,
    val tracks: List<Track>,
    val albumArtUri: String?,
    @DrawableRes val fallbackArtRes: Int
)

data class ArtistGroup(
    val name: String,
    val tracks: List<Track>,
    val albumCount: Int,
    @DrawableRes val fallbackArtRes: Int
)

data class FolderGroup(
    val path: String,
    val name: String,
    val tracks: List<Track>,
    val totalSizeBytes: Long
)

data class PlaylistModel(
    val id: Long,
    val name: String,
    val trackIds: List<String>,
    val createdAt: Long
)

sealed interface CollectionFilter {
    data class Album(val name: String, val artist: String) : CollectionFilter
    data class Artist(val name: String) : CollectionFilter
    data class Playlist(val playlistId: Long) : CollectionFilter
    data class Folder(val path: String, val name: String) : CollectionFilter
    data object Favorites : CollectionFilter
    data object RecentlyPlayed : CollectionFilter
    data object MostPlayed : CollectionFilter
}

enum class AudioPermissionState {
    GRANTED,
    NOT_REQUESTED,
    SHOW_RATIONALE,
    PERMANENTLY_DENIED
}

data class DiscoveredDeviceFolder(
    val path: String,
    val name: String,
    val trackCount: Int,
    val totalSizeBytes: Long,
    val totalDurationMs: Long,
    val formats: List<String> = emptyList(),
    val isIncluded: Boolean = true
)

data class MediaStoreScanProgress(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val currentFolder: String = "",
    val lastScanTimestampMs: Long = 0L,
    val hasPendingChanges: Boolean = false,
    val errorMessage: String? = null
) {
    val fraction: Float
        get() = if (totalCount > 0) (scannedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
}

data class MediaStoreScanOptions(
    val musicOnly: Boolean = true,
    val skipShortClips: Boolean = false,
    val minDurationMs: Long = 3_000L
)

enum class SongSortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    RECENTLY_ADDED("Added"),
    MOST_PLAYED("Most Played"),
    RECENTLY_PLAYED("Recent"),
    DURATION("Duration")
}

enum class AccentThemeMode(val label: String) {
    DYNAMIC_ART("Album Art"),
    TEAL("Teal"),
    CORAL("Coral"),
    AMBER("Amber"),
    VIOLET("Violet")
}

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class TrackLyrics(
    val trackId: String,
    val rawLrc: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean
)

data class TrackPlayStats(
    val trackId: String,
    val playCount: Int,
    val lastPlayedAt: Long,
    val totalListenMs: Long
)

data class EqPreset(
    val name: String,
    val bands: List<Float> // Normalized -1f..1f across 5 bands
)

val DefaultEqPresets = listOf(
    EqPreset("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    EqPreset("Deep Bass", listOf(0.75f, 0.45f, -0.05f, 0.10f, 0.20f)),
    EqPreset("Vocal", listOf(-0.20f, 0.15f, 0.65f, 0.50f, 0.15f)),
    EqPreset("Late Night", listOf(0.35f, 0.20f, -0.15f, -0.25f, -0.35f)),
    EqPreset("Electronic", listOf(0.60f, 0.30f, -0.20f, 0.35f, 0.65f)),
    EqPreset("Acoustic", listOf(0.25f, 0.10f, 0.30f, 0.40f, 0.35f))
)

val DefaultBandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

fun pickFallbackArtRes(seed: String): Int {
    val arts = listOf(
        R.drawable.img_album_nebula,
        R.drawable.img_album_midnight,
        R.drawable.img_album_aurora
    )
    val index = (seed.hashCode() and Int.MAX_VALUE) % arts.size
    return arts[index]
}

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        "%.1f GB".format(mb / 1024.0)
    } else {
        "%.1f MB".format(mb)
    }
}
