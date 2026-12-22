package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
    val previewsEnabled: Boolean = true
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
            previewsEnabled = prefs[Keys.PREVIEWS_ENABLED] ?: true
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
}
