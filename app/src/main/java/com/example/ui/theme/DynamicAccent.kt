package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.AccentThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Color as AndroidColor

data class VesperAccentPalette(
    val accent: Color = VesperTeal,
    val accentBright: Color = VesperTealBright,
    val accentContainer: Color = VesperTealContainer,
    val onAccent: Color = TextOnTeal
)

val LocalVesperAccent = staticCompositionLocalOf { VesperAccentPalette() }

fun presetAccentPalette(mode: AccentThemeMode): VesperAccentPalette = when (mode) {
    AccentThemeMode.DYNAMIC_ART, AccentThemeMode.TEAL -> VesperAccentPalette(
        accent = Color(0xFF2EE6D6),
        accentBright = Color(0xFF6DF5E8),
        accentContainer = Color(0x332EE6D6),
        onAccent = Color(0xFF0A2429)
    )
    AccentThemeMode.CORAL -> VesperAccentPalette(
        accent = Color(0xFFFF7E79),
        accentBright = Color(0xFFFFB2AE),
        accentContainer = Color(0x33FF7E79),
        onAccent = Color(0xFF2F0D0E)
    )
    AccentThemeMode.AMBER -> VesperAccentPalette(
        accent = Color(0xFFFFB84D),
        accentBright = Color(0xFFFFD88A),
        accentContainer = Color(0x33FFB84D),
        onAccent = Color(0xFF2B1A00)
    )
    AccentThemeMode.VIOLET -> VesperAccentPalette(
        accent = Color(0xFFA78BFA),
        accentBright = Color(0xFFCDBDFD),
        accentContainer = Color(0x33A78BFA),
        onAccent = Color(0xFF1A1038)
    )
}

/**
 * Extracts a vibrant, high-contrast accent color from an album artwork URI or drawable resource
 * entirely offline with zero external library dependencies.
 */
object AlbumArtAccentExtractor {

    suspend fun extractPalette(
        context: Context,
        albumArtUri: String?,
        @DrawableRes fallbackArtRes: Int
    ): VesperAccentPalette = withContext(Dispatchers.Default) {
        val bitmap = decodeSmallBitmap(context, albumArtUri, fallbackArtRes)
            ?: return@withContext presetAccentPalette(AccentThemeMode.TEAL)

        try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 32, 32, true)
            val pixels = IntArray(32 * 32)
            scaled.getPixels(pixels, 0, 32, 0, 0, 32, 32)
            if (scaled != bitmap) scaled.recycle()

            val hsv = FloatArray(3)
            var bestScore = -1f
            var bestHue = 175f
            var bestSat = 0.72f
            val hueBuckets = FloatArray(36)
            val satSum = FloatArray(36)
            val countPerBucket = IntArray(36)

            for (px in pixels) {
                val alpha = AndroidColor.alpha(px)
                if (alpha < 180) continue
                AndroidColor.colorToHSV(px, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val value = hsv[2]
                // Skip overly dark, muddy, or washed-out pixels
                if (value < 0.22f || sat < 0.22f) continue

                val bucket = ((hue / 10f).toInt()).coerceIn(0, 35)
                val weight = sat * (0.4f + value * 0.6f)
                hueBuckets[bucket] += weight
                satSum[bucket] += sat
                countPerBucket[bucket]++
            }

            for (i in hueBuckets.indices) {
                if (hueBuckets[i] > bestScore && countPerBucket[i] > 0) {
                    bestScore = hueBuckets[i]
                    bestHue = i * 10f + 5f
                    bestSat = (satSum[i] / countPerBucket[i]).coerceIn(0.45f, 0.85f)
                }
            }

            if (bestScore <= 0f) {
                return@withContext presetAccentPalette(AccentThemeMode.TEAL)
            }

            val baseColor = Color(AndroidColor.HSVToColor(floatArrayOf(bestHue, bestSat, 0.92f)))
            val brightColor = Color(
                AndroidColor.HSVToColor(floatArrayOf(bestHue, (bestSat * 0.62f).coerceAtLeast(0.28f), 0.99f))
            )
            val containerColor = baseColor.copy(alpha = 0.22f)
            val luminance = (0.299f * baseColor.red + 0.587f * baseColor.green + 0.114f * baseColor.blue)
            val onAccent = if (luminance > 0.56f) Color(0xFF101324) else Color(0xFFF6F7FF)

            VesperAccentPalette(
                accent = baseColor,
                accentBright = brightColor,
                accentContainer = containerColor,
                onAccent = onAccent
            )
        } catch (_: Exception) {
            presetAccentPalette(AccentThemeMode.TEAL)
        } finally {
            runCatching { bitmap.recycle() }
        }
    }

    suspend fun loadNotificationArtwork(
        context: Context,
        albumArtUri: String?,
        @DrawableRes fallbackArtRes: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val decoded = decodeNotificationBitmap(context, albumArtUri, fallbackArtRes)
        decoded
    }

    private fun decodeSmallBitmap(
        context: Context,
        albumArtUri: String?,
        @DrawableRes fallbackArtRes: Int
    ): Bitmap? {
        if (!albumArtUri.isNullOrBlank()) {
            val fromUri = runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(Uri.parse(albumArtUri))?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }.getOrNull()
            if (fromUri != null) return fromUri
        }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            BitmapFactory.decodeResource(context.resources, fallbackArtRes, opts)
        }.getOrNull()
    }

    private fun decodeNotificationBitmap(
        context: Context,
        albumArtUri: String?,
        @DrawableRes fallbackArtRes: Int
    ): Bitmap? {
        if (!albumArtUri.isNullOrBlank()) {
            val fromUri = runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                context.contentResolver.openInputStream(Uri.parse(albumArtUri))?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }.getOrNull()
            if (fromUri != null) return fromUri
        }
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeResource(context.resources, fallbackArtRes, opts)
        }.getOrNull()
    }
}

fun VesperAccentPalette.toArgbInt(): Int = accent.toArgb()
