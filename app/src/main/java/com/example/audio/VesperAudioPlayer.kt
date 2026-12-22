package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.net.Uri
import android.os.PowerManager
import com.example.data.DefaultBandLabels
import com.example.data.Track
import com.example.data.VesperSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos

data class PlayerTelemetry(
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bandLabels: List<String> = DefaultBandLabels,
    val hardwareEqAvailable: Boolean = true,
    val errorMessage: String? = null
)

class VesperAudioPlayer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onTrackCompleted: () -> Unit,
    private val onCrossfadeTrigger: () -> Unit
) {
    private var mediaPlayer: MediaPlayer? = null
    private var fadingOutPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var progressJob: Job? = null
    private var crossfadeJob: Job? = null

    private var currentSettings: VesperSettings = VesperSettings()
    private var fadeMultiplier: Float = 1f
    private var incomingCrossfadeGain: Float = 1f
    private var hasTriggeredCrossfadeForCurrent = false

    private val _telemetry = MutableStateFlow(PlayerTelemetry())
    val telemetry: StateFlow<PlayerTelemetry> = _telemetry.asStateFlow()

    fun playTrack(track: Track, autoStart: Boolean = true, useCrossfade: Boolean = false) {
        val crossfadeMs = currentSettings.crossfadeSeconds * 1000L
        val oldPlayer = mediaPlayer
        val shouldCrossfade = useCrossfade &&
            crossfadeMs > 0L &&
            oldPlayer != null &&
            runCatching { oldPlayer.isPlaying }.getOrDefault(false)

        crossfadeJob?.cancel()
        releaseEffects()
        hasTriggeredCrossfadeForCurrent = false

        if (shouldCrossfade && oldPlayer != null) {
            releaseFadingOutPlayer()
            fadingOutPlayer = oldPlayer
            mediaPlayer = null
            incomingCrossfadeGain = 0f
        } else {
            releaseFadingOutPlayer()
            releasePlayer(oldPlayer)
            mediaPlayer = null
            incomingCrossfadeGain = 1f
        }

        _telemetry.value = _telemetry.value.copy(
            isPreparing = true,
            isPlaying = false,
            positionMs = 0L,
            durationMs = track.durationMs,
            errorMessage = null
        )

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)

            val uri = Uri.parse(track.uriString)
            player.setDataSource(context, uri)

            player.setOnPreparedListener { mp ->
                if (mp !== mediaPlayer) {
                    runCatching { mp.release() }
                    return@setOnPreparedListener
                }
                val actualDuration = mp.duration.toLong().coerceAtLeast(track.durationMs)
                attachEffects(mp.audioSessionId)
                applySettings(currentSettings)
                applyEffectiveVolume()

                if (autoStart) {
                    mp.start()
                    applyPlaybackParams(mp)
                    if (shouldCrossfade) {
                        runCrossfadeRamp(crossfadeMs)
                    } else {
                        incomingCrossfadeGain = 1f
                        applyEffectiveVolume()
                    }
                    startProgressPolling()
                }
                _telemetry.value = _telemetry.value.copy(
                    isPreparing = false,
                    isPlaying = autoStart,
                    durationMs = actualDuration,
                    positionMs = 0L,
                    errorMessage = null
                )
            }

            player.setOnCompletionListener { mp ->
                if (mp !== mediaPlayer) return@setOnCompletionListener
                stopProgressPolling()
                _telemetry.value = _telemetry.value.copy(isPlaying = false)
                onTrackCompleted()
            }

            player.setOnErrorListener { mp, _, _ ->
                if (mp !== mediaPlayer) return@setOnErrorListener true
                stopProgressPolling()
                _telemetry.value = _telemetry.value.copy(
                    isPreparing = false,
                    isPlaying = false,
                    errorMessage = "Unable to play this audio file."
                )
                true
            }

            player.prepareAsync()
        } catch (_: Exception) {
            releasePlayer(player)
            if (mediaPlayer === player) mediaPlayer = null
            releaseFadingOutPlayer()
            incomingCrossfadeGain = 1f
            _telemetry.value = _telemetry.value.copy(
                isPreparing = false,
                isPlaying = false,
                errorMessage = "Could not open this local audio source."
            )
        }
    }

    private fun runCrossfadeRamp(durationMs: Long) {
        val outgoing = fadingOutPlayer ?: run {
            incomingCrossfadeGain = 1f
            applyEffectiveVolume()
            return
        }
        crossfadeJob = scope.launch(Dispatchers.Main) {
            val steps = 20
            val stepDelay = (durationMs / steps).coerceAtLeast(40L)
            val baseGain = (if (currentSettings.eqEnabled) currentSettings.preampGain else 1f) * fadeMultiplier

            for (step in 1..steps) {
                val p = step.toFloat() / steps.toFloat()
                // Smooth equal-power-style cosine fade curve
                val inGain = (0.5 - 0.5 * cos(p * PI)).toFloat()
                val outGain = 1f - inGain

                incomingCrossfadeGain = inGain
                applyEffectiveVolume()

                val outVol = (outGain * baseGain).coerceIn(0f, 1f)
                runCatching { outgoing.setVolume(outVol, outVol) }
                delay(stepDelay)
            }
            incomingCrossfadeGain = 1f
            applyEffectiveVolume()
            releaseFadingOutPlayer()
        }
    }

    fun togglePlayPause(fallbackTrack: Track? = null) {
        val player = mediaPlayer
        if (player == null) {
            if (fallbackTrack != null) {
                playTrack(fallbackTrack, autoStart = true)
            }
            return
        }

        try {
            if (player.isPlaying) {
                player.pause()
                releaseFadingOutPlayer()
                incomingCrossfadeGain = 1f
                stopProgressPolling()
                _telemetry.value = _telemetry.value.copy(isPlaying = false)
            } else {
                applyEffectiveVolume()
                player.start()
                applyPlaybackParams(player)
                startProgressPolling()
                _telemetry.value = _telemetry.value.copy(isPlaying = true)
            }
        } catch (_: IllegalStateException) {
            if (fallbackTrack != null) {
                playTrack(fallbackTrack, autoStart = true)
            }
        }
    }

    fun pause() {
        crossfadeJob?.cancel()
        releaseFadingOutPlayer()
        incomingCrossfadeGain = 1f
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.pause()
            }
        } catch (_: IllegalStateException) {
            // Safe no-op
        }
        stopProgressPolling()
        _telemetry.value = _telemetry.value.copy(isPlaying = false)
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _telemetry.value.durationMs.coerceAtLeast(1L))
        try {
            mediaPlayer?.seekTo(clamped.toInt())
        } catch (_: IllegalStateException) {
            // Safe no-op
        }
        _telemetry.value = _telemetry.value.copy(positionMs = clamped)
    }

    fun setFadeMultiplier(multiplier: Float) {
        fadeMultiplier = multiplier.coerceIn(0f, 1f)
        applyEffectiveVolume()
    }

    fun applySettings(settings: VesperSettings) {
        currentSettings = settings
        applyEffectiveVolume()
        mediaPlayer?.let { mp ->
            if (runCatching { mp.isPlaying }.getOrDefault(false)) {
                applyPlaybackParams(mp)
            }
        }

        val eq = equalizer
        if (eq != null) {
            runCatching {
                eq.enabled = settings.eqEnabled
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val bandsCount = eq.numberOfBands.toInt().coerceAtMost(settings.eqBands.size)
                for (i in 0 until bandsCount) {
                    val norm = settings.eqBands[i].coerceIn(-1f, 1f)
                    val targetMb = if (norm >= 0f) {
                        (norm * maxMb).toInt()
                    } else {
                        (-norm * minMb).toInt()
                    }
                    eq.setBandLevel(i.toShort(), targetMb.coerceIn(minMb, maxMb).toShort())
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = settings.eqEnabled && settings.bassBoost > 0.01f
                if (bb.strengthSupported) {
                    bb.setStrength((settings.bassBoost.coerceIn(0f, 1f) * 1000f).toInt().toShort())
                }
            }
        }

        @Suppress("DEPRECATION")
        virtualizer?.let { virt ->
            runCatching {
                virt.enabled = settings.eqEnabled && settings.stereoWidth > 0.01f
                if (virt.strengthSupported) {
                    virt.setStrength((settings.stereoWidth.coerceIn(0f, 1f) * 1000f).toInt().toShort())
                }
            }
        }
    }

    private fun applyPlaybackParams(player: MediaPlayer) {
        runCatching {
            val speed = currentSettings.playbackSpeed.coerceIn(0.5f, 2.0f)
            val pitch = currentSettings.playbackPitch.coerceIn(0.75f, 1.5f)
            val params = PlaybackParams().apply {
                this.speed = speed
                this.pitch = pitch
            }
            player.playbackParams = params
        }
    }

    private fun applyEffectiveVolume() {
        val gain = if (currentSettings.eqEnabled) currentSettings.preampGain else 1f
        val vol = (gain * fadeMultiplier * incomingCrossfadeGain).coerceIn(0f, 1f)
        runCatching {
            mediaPlayer?.setVolume(vol, vol)
        }
    }

    private fun attachEffects(sessionId: Int) {
        releaseEffects()
        var eqOk = false
        var labels = DefaultBandLabels

        try {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            eqOk = true
            val count = eq.numberOfBands.toInt().coerceAtMost(5)
            if (count > 0) {
                labels = (0 until count).map { idx ->
                    val hz = eq.getCenterFreq(idx.toShort()) / 1000
                    if (hz >= 1000) {
                        val khz = hz / 1000.0
                        if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else "%.1f kHz".format(khz)
                    } else {
                        "$hz Hz"
                    }
                }.let { list ->
                    if (list.size == 5) list else DefaultBandLabels
                }
            }
        } catch (_: Exception) {
            equalizer = null
        }

        try {
            bassBoost = BassBoost(0, sessionId)
        } catch (_: Exception) {
            bassBoost = null
        }

        try {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(0, sessionId)
        } catch (_: Exception) {
            virtualizer = null
        }

        _telemetry.value = _telemetry.value.copy(
            hardwareEqAvailable = eqOk,
            bandLabels = labels
        )
    }

    private fun startProgressPolling() {
        stopProgressPolling()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrNull()
                    val dur = _telemetry.value.durationMs
                    if (pos != null) {
                        _telemetry.value = _telemetry.value.copy(positionMs = pos)
                        val crossfadeMs = currentSettings.crossfadeSeconds * 1000L
                        if (!hasTriggeredCrossfadeForCurrent &&
                            crossfadeMs > 0L &&
                            dur > crossfadeMs + 4000L &&
                            dur - pos <= crossfadeMs
                        ) {
                            hasTriggeredCrossfadeForCurrent = true
                            onCrossfadeTrigger()
                        }
                    }
                }
                delay(160L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    private fun releaseFadingOutPlayer() {
        val old = fadingOutPlayer
        fadingOutPlayer = null
        releasePlayer(old)
    }

    private fun releasePlayer(player: MediaPlayer?) {
        if (player == null) return
        runCatching { player.reset() }
        runCatching { player.release() }
    }

    fun release() {
        stopProgressPolling()
        crossfadeJob?.cancel()
        releaseEffects()
        releaseFadingOutPlayer()
        releasePlayer(mediaPlayer)
        mediaPlayer = null
    }
}
