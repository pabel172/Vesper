package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vesperDataStore by preferencesDataStore(name = "vesper_prefs")

data class VesperSettings(
    val eqEnabled: Boolean = true,
    val eqPresetName: String = "Flat",
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoost: Float = 0.15f,
    val stereoWidth: Float = 0.2f,
    val preampGain: Float = 0.85f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepFadeOut: Boolean = true,
    val previewsEnabled: Boolean = true,
    val scanMusicOnly: Boolean = true,
    val scanSkipShortClips: Boolean = false,
    val excludedFolderPaths: Set<String> = emptySet(),
    val hasRequestedAudioPermission: Boolean = false,
    val lastDeviceScanMs: Long = 0L
)

class VesperPreferences(private val context: Context) {
    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val STEREO_WIDTH = floatPreferencesKey("stereo_width")
        val PREAMP_GAIN = floatPreferencesKey("preamp_gain")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val REPEAT = stringPreferencesKey("repeat")
        val SLEEP_FADE = booleanPreferencesKey("sleep_fade")
        val PREVIEWS_ENABLED = booleanPreferencesKey("previews_enabled")
        val SCAN_MUSIC_ONLY = booleanPreferencesKey("scan_music_only")
        val SCAN_SKIP_SHORT = booleanPreferencesKey("scan_skip_short")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val HAS_REQUESTED_AUDIO_PERM = booleanPreferencesKey("has_requested_audio_perm")
        val LAST_DEVICE_SCAN_MS = longPreferencesKey("last_device_scan_ms")
    }

    val settingsFlow: Flow<VesperSettings> = context.vesperDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.EQ_BANDS]
        val parsedBands = rawBands
            ?.split(",")
            ?.mapNotNull { it.toFloatOrNull()?.coerceIn(-1f, 1f) }
            ?.takeIf { it.size == 5 }
            ?: listOf(0f, 0f, 0f, 0f, 0f)

        val repeatMode = prefs[Keys.REPEAT]?.let {
            runCatching { RepeatMode.valueOf(it) }.getOrNull()
        } ?: RepeatMode.OFF

        VesperSettings(
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPresetName = prefs[Keys.EQ_PRESET] ?: "Flat",
            eqBands = parsedBands,
            bassBoost = (prefs[Keys.BASS_BOOST] ?: 0.15f).coerceIn(0f, 1f),
            stereoWidth = (prefs[Keys.STEREO_WIDTH] ?: 0.20f).coerceIn(0f, 1f),
            preampGain = (prefs[Keys.PREAMP_GAIN] ?: 0.85f).coerceIn(0.1f, 1f),
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = repeatMode,
            sleepFadeOut = prefs[Keys.SLEEP_FADE] ?: true,
            previewsEnabled = prefs[Keys.PREVIEWS_ENABLED] ?: true,
            scanMusicOnly = prefs[Keys.SCAN_MUSIC_ONLY] ?: true,
            scanSkipShortClips = prefs[Keys.SCAN_SKIP_SHORT] ?: false,
            excludedFolderPaths = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            hasRequestedAudioPermission = prefs[Keys.HAS_REQUESTED_AUDIO_PERM] ?: false,
            lastDeviceScanMs = prefs[Keys.LAST_DEVICE_SCAN_MS] ?: 0L
        )
    }

    suspend fun updateEqEnabled(enabled: Boolean) {
        context.vesperDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun updateEqBands(presetName: String, bands: List<Float>) {
        context.vesperDataStore.edit {
            it[Keys.EQ_PRESET] = presetName
            it[Keys.EQ_BANDS] = bands.joinToString(",") { value -> "%.3f".format(value) }
        }
    }

    suspend fun updateBassBoost(value: Float) {
        context.vesperDataStore.edit { it[Keys.BASS_BOOST] = value.coerceIn(0f, 1f) }
    }

    suspend fun updateStereoWidth(value: Float) {
        context.vesperDataStore.edit { it[Keys.STEREO_WIDTH] = value.coerceIn(0f, 1f) }
    }

    suspend fun updatePreampGain(value: Float) {
        context.vesperDataStore.edit { it[Keys.PREAMP_GAIN] = value.coerceIn(0.1f, 1f) }
    }

    suspend fun updateShuffle(enabled: Boolean) {
        context.vesperDataStore.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun updateRepeatMode(mode: RepeatMode) {
        context.vesperDataStore.edit { it[Keys.REPEAT] = mode.name }
    }

    suspend fun updateSleepFadeOut(enabled: Boolean) {
        context.vesperDataStore.edit { it[Keys.SLEEP_FADE] = enabled }
    }

    suspend fun updatePreviewsEnabled(enabled: Boolean) {
        context.vesperDataStore.edit { it[Keys.PREVIEWS_ENABLED] = enabled }
    }

    suspend fun updateScanMusicOnly(enabled: Boolean) {
        context.vesperDataStore.edit { it[Keys.SCAN_MUSIC_ONLY] = enabled }
    }

    suspend fun updateScanSkipShortClips(enabled: Boolean) {
        context.vesperDataStore.edit { it[Keys.SCAN_SKIP_SHORT] = enabled }
    }

    suspend fun setFolderExcluded(folderPath: String, excluded: Boolean) {
        context.vesperDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet()
            prefs[Keys.EXCLUDED_FOLDERS] = if (excluded) current + folderPath else current - folderPath
        }
    }

    suspend fun markAudioPermissionRequested() {
        context.vesperDataStore.edit { it[Keys.HAS_REQUESTED_AUDIO_PERM] = true }
    }

    suspend fun updateLastDeviceScanMs(timestampMs: Long) {
        context.vesperDataStore.edit { it[Keys.LAST_DEVICE_SCAN_MS] = timestampMs }
    }
}
