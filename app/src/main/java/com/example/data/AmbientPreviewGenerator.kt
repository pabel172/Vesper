package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class AmbientPreviewGenerator(private val context: Context) {

    private data class PreviewSpec(
        val id: String,
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val artRes: Int,
        val durationSec: Int,
        val chords: List<DoubleArray>, // Frequencies in Hz per chord segment
        val shimmerHz: Double
    )

    private val specs = listOf(
        PreviewSpec(
            id = "preview_prism_drift",
            fileName = "prism_drift.wav",
            title = "Prism Drift",
            artist = "Vesper Studio",
            album = "Glass Horizons",
            artRes = R.drawable.img_album_nebula,
            durationSec = 24,
            chords = listOf(
                doubleArrayOf(130.81, 196.00, 246.94, 293.66), // Cmaj9
                doubleArrayOf(110.00, 164.81, 220.00, 261.63), // Am7
                doubleArrayOf(87.31, 130.81, 164.81, 220.00),  // Fmaj7
                doubleArrayOf(98.00, 146.83, 196.00, 246.94)   // G6
            ),
            shimmerHz = 523.25
        ),
        PreviewSpec(
            id = "preview_midnight_tide",
            fileName = "midnight_tide.wav",
            title = "Midnight Tide",
            artist = "Vesper Studio",
            album = "Nocturne Glass",
            artRes = R.drawable.img_album_midnight,
            durationSec = 24,
            chords = listOf(
                doubleArrayOf(116.54, 174.61, 220.00, 261.63), // Bbmaj7
                doubleArrayOf(98.00, 146.83, 196.00, 233.08),  // Gm7
                doubleArrayOf(130.81, 196.00, 233.08, 293.66), // Cm9
                doubleArrayOf(87.31, 130.81, 174.61, 220.00)   // Fmaj7
            ),
            shimmerHz = 440.00
        ),
        PreviewSpec(
            id = "preview_aurora_veil",
            fileName = "aurora_veil.wav",
            title = "Aurora Veil",
            artist = "Vesper Studio",
            album = "Polar Echoes",
            artRes = R.drawable.img_album_aurora,
            durationSec = 24,
            chords = listOf(
                doubleArrayOf(146.83, 220.00, 261.63, 329.63), // Dm9
                doubleArrayOf(110.00, 164.81, 207.65, 246.94), // A/E lush
                doubleArrayOf(123.47, 185.00, 220.00, 293.66), // Bm7
                doubleArrayOf(130.81, 196.00, 246.94, 329.63)  // Cmaj7
            ),
            shimmerHz = 659.25
        )
    )

    suspend fun ensurePreviewTracks(): List<Track> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "ambient_previews").apply { mkdirs() }
        specs.mapIndexed { idx, spec ->
            val file = File(dir, spec.fileName)
            if (!file.exists() || file.length() < 10_000L) {
                synthesizeAmbientWav(file, spec)
            }
            Track(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                folderName = "Ambient Previews",
                folderPath = dir.absolutePath,
                durationMs = spec.durationSec * 1000L,
                uriString = Uri.fromFile(file).toString(),
                albumArtUri = null,
                fallbackArtRes = spec.artRes,
                sizeBytes = file.length(),
                dateAdded = System.currentTimeMillis() - (idx * 1000L),
                source = TrackSource.AMBIENT_PREVIEW
            )
        }
    }

    private fun synthesizeAmbientWav(target: File, spec: PreviewSpec) {
        val sampleRate = 22050
        val channels = 2
        val totalSamples = sampleRate * spec.durationSec
        val chordSamples = totalSamples / spec.chords.size
        val dataSize = totalSamples * channels * 2
        val byteRate = sampleRate * channels * 2

        BufferedOutputStream(FileOutputStream(target), 32 * 1024).use { out ->
            // RIFF WAV header
            out.write("RIFF".toByteArray())
            writeIntLE(out, 36 + dataSize)
            out.write("WAVE".toByteArray())
            out.write("fmt ".toByteArray())
            writeIntLE(out, 16)
            writeShortLE(out, 1) // PCM
            writeShortLE(out, channels.toShort())
            writeIntLE(out, sampleRate)
            writeIntLE(out, byteRate)
            writeShortLE(out, (channels * 2).toShort())
            writeShortLE(out, 16) // Bits per sample
            out.write("data".toByteArray())
            writeIntLE(out, dataSize)

            val twoPi = 2.0 * PI
            val buf = ByteArray(4096)
            var bufIdx = 0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val chordIndex = (i / chordSamples).coerceIn(0, spec.chords.lastIndex)
                val nextChordIndex = (chordIndex + 1) % spec.chords.size
                val posInChord = (i % chordSamples).toDouble() / chordSamples

                // Smooth cosine crossfade in the final 25% of each chord
                val blend = if (posInChord > 0.75) {
                    val p = (posInChord - 0.75) / 0.25
                    0.5 - 0.5 * cos(p * PI)
                } else 0.0

                val currChord = spec.chords[chordIndex]
                val nextChord = spec.chords[nextChordIndex]

                var left = 0.0
                var right = 0.0

                for (n in currChord.indices) {
                    val f1 = currChord[n]
                    val f2 = nextChord[n]
                    val detune = 0.997 + (n * 0.002)
                    val lfo = 0.78 + 0.22 * sin(twoPi * (0.11 + n * 0.03) * t)

                    val s1L = sin(twoPi * f1 * t) + 0.28 * sin(twoPi * f1 * 2.0 * t + 0.4)
                    val s1R = sin(twoPi * (f1 * detune) * t + 0.3) + 0.28 * sin(twoPi * (f1 * 2.0 * detune) * t)

                    val s2L = sin(twoPi * f2 * t) + 0.28 * sin(twoPi * f2 * 2.0 * t + 0.4)
                    val s2R = sin(twoPi * (f2 * detune) * t + 0.3) + 0.28 * sin(twoPi * (f2 * 2.0 * detune) * t)

                    val voiceL = (s1L * (1.0 - blend) + s2L * blend) * lfo
                    val voiceR = (s1R * (1.0 - blend) + s2R * blend) * lfo

                    left += voiceL
                    right += voiceR
                }

                // Gentle crystalline shimmer pulse
                val shimmerEnv = (0.5 + 0.5 * sin(twoPi * 0.25 * t - PI / 2)) *
                    (0.5 + 0.5 * sin(twoPi * 0.0625 * t))
                val shimmer = sin(twoPi * spec.shimmerHz * t) * 0.08 * shimmerEnv
                left += shimmer * (0.6 + 0.4 * sin(twoPi * 0.19 * t))
                right += shimmer * (0.6 + 0.4 * cos(twoPi * 0.19 * t))

                // Soft warm sub-bass foundation
                val subFreq = (currChord[0] * 0.5) * (1.0 - blend) + (nextChord[0] * 0.5) * blend
                val sub = sin(twoPi * subFreq * t) * 0.24
                left += sub
                right += sub

                // Gentle global fade-in & fade-out for seamless loop boundaries
                val fadeEnv = when {
                    i < sampleRate -> i.toDouble() / sampleRate
                    i > totalSamples - sampleRate -> (totalSamples - i).toDouble() / sampleRate
                    else -> 1.0
                }

                val sampleL = ((left / 4.2) * fadeEnv * 0.72).coerceIn(-0.98, 0.98)
                val sampleR = ((right / 4.2) * fadeEnv * 0.72).coerceIn(-0.98, 0.98)

                val pcmL = (sampleL * Short.MAX_VALUE).toInt().toShort()
                val pcmR = (sampleR * Short.MAX_VALUE).toInt().toShort()

                buf[bufIdx++] = (pcmL.toInt() and 0xFF).toByte()
                buf[bufIdx++] = ((pcmL.toInt() shr 8) and 0xFF).toByte()
                buf[bufIdx++] = (pcmR.toInt() and 0xFF).toByte()
                buf[bufIdx++] = ((pcmR.toInt() shr 8) and 0xFF).toByte()

                if (bufIdx >= buf.size) {
                    out.write(buf, 0, bufIdx)
                    bufIdx = 0
                }
            }

            if (bufIdx > 0) out.write(buf, 0, bufIdx)
        }
    }

    private fun writeIntLE(out: BufferedOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
        out.write((value shr 16) and 0xFF)
        out.write((value shr 24) and 0xFF)
    }

    private fun writeShortLE(out: BufferedOutputStream, value: Short) {
        val v = value.toInt()
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }
}
