package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Offline parser for synchronized `.lrc` lyrics files and plain unsynced lyrics.
 * Supports multiple timestamps per line, `[mm:ss.xx]`, `[mm:ss.xxx]`, and `[offset:ms]`.
 */
object LrcParser {

    private val timestampRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetRegex = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)

    fun parse(trackId: String, raw: String): TrackLyrics {
        val cleaned = raw.replace("\r\n", "\n").replace("\r", "\n")
        val offsetMs = offsetRegex.find(cleaned)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L

        val syncedLines = mutableListOf<LyricLine>()
        val plainLines = mutableListOf<String>()

        for (rawLine in cleaned.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val matches = timestampRegex.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val text = timestampRegex.replace(line, "").trim()
                if (text.isEmpty()) continue
                for (match in matches) {
                    val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                    val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = match.groupValues.getOrNull(3).orEmpty()
                    val millis = when (fracStr.length) {
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        3 -> fracStr.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val totalMs = ((minutes * 60L + seconds) * 1000L + millis - offsetMs).coerceAtLeast(0L)
                    syncedLines.add(LyricLine(totalMs, text))
                }
            } else if (!line.startsWith("[") || !line.endsWith("]")) {
                plainLines.add(line)
            }
        }

        return if (syncedLines.isNotEmpty()) {
            TrackLyrics(
                trackId = trackId,
                rawLrc = cleaned,
                lines = syncedLines.sortedBy { it.timestampMs },
                isSynced = true
            )
        } else {
            TrackLyrics(
                trackId = trackId,
                rawLrc = cleaned,
                lines = plainLines.mapIndexed { idx, txt -> LyricLine(idx * 4000L, txt) },
                isSynced = false
            )
        }
    }

    suspend fun readTextFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun activeLineIndex(lyrics: TrackLyrics, positionMs: Long): Int {
        if (!lyrics.isSynced || lyrics.lines.isEmpty()) return -1
        var active = 0
        for (i in lyrics.lines.indices) {
            if (positionMs >= lyrics.lines[i].timestampMs) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    fun builtInPreviewLrc(trackId: String): String? = when (trackId) {
        "preview_prism_drift" -> """
            [00:00.00] Soft indigo light settles on the glass
            [00:04.20] Warm chords drifting through the quiet room
            [00:08.50] Refracting teal across the midnight wall
            [00:13.00] No signal needed, just the soundscape left
            [00:17.80] Breathe out slow as shimmer fades to calm
            [00:21.50] Floating back into the prism drift
        """.trimIndent()

        "preview_midnight_tide" -> """
            [00:00.00] Silver horizon beneath a quiet moon
            [00:04.40] Gentle swells humming in deep low tones
            [00:08.90] Every ripple mirrors indigo sky
            [00:13.40] Let the noise of daylight slip away
            [00:18.00] Only water, glass, and steady warmth
            [00:21.60] Carried forward on the midnight tide
        """.trimIndent()

        "preview_aurora_veil" -> """
            [00:00.00] Emerald ribbons bend across the dark
            [00:04.10] Crystalline harmonics rising clear
            [00:08.40] Behind the frosted arch the night glows bright
            [00:12.90] Echoes circling in stereo air
            [00:17.50] Stillness woven into glowing sound
            [00:21.30] Resting softly in the aurora veil
        """.trimIndent()

        else -> null
    }
}
