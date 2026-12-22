package com.example.ui.components

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.GlassSheenBottom
import com.example.ui.theme.GlassSheenTop
import com.example.ui.theme.VesperDeepNight
import com.example.ui.theme.VesperIndigo
import com.example.ui.theme.VesperPurple
import com.example.ui.theme.VesperTeal
import com.example.ui.theme.VesperTealBright
import com.example.ui.theme.VesperTealContainer

/**
 * Full-bleed deep purple-to-indigo backdrop enriched with softly blurred album art.
 * Uses real RenderEffect blur on Android 12+ and layered frosted tint scrims on older APIs.
 */
@Composable
fun VesperBackdrop(
    albumArtUri: String?,
    @DrawableRes fallbackArtRes: Int?,
    blurStrength: Dp = 44.dp,
    artAlpha: Float = 0.42f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VesperPurple, VesperIndigo, VesperDeepNight)
                )
            )
    ) {
        if (fallbackArtRes != null || albumArtUri != null) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(blurStrength)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
                    .alpha(artAlpha)
            ) {
                AlbumArtImage(
                    albumArtUri = albumArtUri,
                    fallbackArtRes = fallbackArtRes ?: R.drawable.img_album_nebula,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Ambient specular glow orbs for genuine frosted glass depth on all API levels
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VesperTeal.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF6B5CE7).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.35f),
                    radius = size.maxDimension * 0.58f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VesperDeepNight.copy(alpha = 0.58f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.92f),
                    radius = size.maxDimension * 0.72f
                )
            )
        }

        // Soft top-to-bottom legibility scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VesperDeepNight.copy(alpha = 0.34f),
                            VesperPurple.copy(alpha = 0.28f),
                            VesperDeepNight.copy(alpha = 0.76f)
                        )
                    )
                )
        )

        content()
    }
}

/**
 * Translucent frosted glass card with diagonal specular sheen and crisp 1dp border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    fillColor: Color = GlassFill,
    borderColor: Color = GlassBorderLight,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = VesperTeal.copy(alpha = 0.35f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .background(
                Brush.linearGradient(
                    colors = listOf(GlassSheenTop.copy(alpha = 0.16f), GlassSheenBottom),
                    start = Offset.Zero,
                    end = Offset(500f, 500f)
                )
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
            .then(clickMod),
        content = content
    )
}

@Composable
fun OfflineBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = VesperTealContainer,
        border = BorderStroke(1.dp, VesperTeal.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = VesperTealBright,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.badge_offline),
                style = MaterialTheme.typography.labelSmall,
                color = VesperTealBright
            )
        }
    }
}

@Composable
fun AlbumArtImage(
    albumArtUri: String?,
    @DrawableRes fallbackArtRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (!albumArtUri.isNullOrBlank()) {
        val context = LocalContext.current
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(albumArtUri)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            placeholder = painterResource(fallbackArtRes),
            error = painterResource(fallbackArtRes),
            fallback = painterResource(fallbackArtRes),
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackArtRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun WaveformBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = VesperTeal
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(460, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            tween(380, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            tween(540, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bar3"
    )

    val h1 = if (isPlaying) bar1 else 0.32f
    val h2 = if (isPlaying) bar2 else 0.56f
    val h3 = if (isPlaying) bar3 else 0.40f

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(h1, h2, h3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(fraction.coerceIn(0.2f, 1f))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * Custom frosted pill-shaped horizontal slider used for Now Playing scrubber,
 * Bass Boost, Stereo Width, Output Gain, and Sleep Timer duration.
 */
@Composable
fun GlassPillSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    trackHeight: Dp = 8.dp,
    thumbRadius: Dp = 8.dp,
    activeColor: Color = VesperTeal,
    contentDesc: String = "Slider",
    onValueChangeFinished: (() -> Unit)? = null
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .semantics { contentDescription = contentDesc }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + ratio * span)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragEnd = { onValueChangeFinished?.invoke() },
                    onDragCancel = { onValueChangeFinished?.invoke() }
                ) { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + ratio * span)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val h = trackHeight.toPx()
            val radius = h / 2f
            val pad = thumbRadius.toPx()
            val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
            val thumbX = pad + usableWidth * fraction

            // Frosted inactive pill track
            drawRoundRect(
                color = GlassFillSubtle.copy(alpha = 0.2f),
                topLeft = Offset(pad, cy - radius),
                size = Size(usableWidth, h),
                cornerRadius = CornerRadius(radius, radius)
            )
            // Subtle glass rim on track
            drawRoundRect(
                color = GlassBorderSubtle,
                topLeft = Offset(pad, cy - radius),
                size = Size(usableWidth, h),
                cornerRadius = CornerRadius(radius, radius),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
            // Active luminous teal fill
            if (fraction > 0.005f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(activeColor.copy(alpha = 0.78f), VesperTealBright)
                    ),
                    topLeft = Offset(pad, cy - radius),
                    size = Size((usableWidth * fraction).coerceAtLeast(h), h),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
            // Soft outer glow halo around thumb
            drawCircle(
                color = activeColor.copy(alpha = 0.26f),
                radius = thumbRadius.toPx() * 1.6f,
                center = Offset(thumbX, cy)
            )
            // Frosted crisp pill thumb
            drawCircle(
                color = Color.White,
                radius = thumbRadius.toPx(),
                center = Offset(thumbX, cy)
            )
            drawCircle(
                color = activeColor,
                radius = thumbRadius.toPx() * 0.45f,
                center = Offset(thumbX, cy)
            )
        }
    }
}

/**
 * Custom vertical frosted pill slider for the 5-band Equalizer screen.
 */
@Composable
fun VerticalGlassPillSlider(
    value: Float, // -1f..1f
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = "Band"
) {
    val norm = ((value + 1f) / 2f).coerceIn(0f, 1f)
    val accent = if (enabled) VesperTeal else Color.White.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .width(48.dp)
            .semantics { contentDescription = label }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val ratio = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onValueChange((ratio * 2f - 1f).coerceIn(-1f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val ratio = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    onValueChange((ratio * 2f - 1f).coerceIn(-1f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val padY = 14.dp.toPx()
            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
            val trackW = 14.dp.toPx()
            val corner = trackW / 2f
            val centerY = padY + usableH / 2f
            val thumbY = padY + usableH * (1f - norm)

            // Frosted vertical pill slot
            drawRoundRect(
                color = Color.White.copy(alpha = 0.11f),
                topLeft = Offset(cx - trackW / 2f, padY),
                size = Size(trackW, usableH),
                cornerRadius = CornerRadius(corner, corner)
            )
            drawRoundRect(
                color = GlassBorderSubtle,
                topLeft = Offset(cx - trackW / 2f, padY),
                size = Size(trackW, usableH),
                cornerRadius = CornerRadius(corner, corner),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )

            // Zero-dB center tick
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx - trackW * 0.9f, centerY),
                end = Offset(cx + trackW * 0.9f, centerY),
                strokeWidth = 1.2.dp.toPx()
            )

            // Filled teal bar from 0 dB center to thumb
            val barTop = minOf(centerY, thumbY)
            val barHeight = kotlin.math.abs(centerY - thumbY).coerceAtLeast(4.dp.toPx())
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(accent, accent.copy(alpha = 0.6f))
                ),
                topLeft = Offset(cx - (trackW - 4.dp.toPx()) / 2f, barTop),
                size = Size(trackW - 4.dp.toPx(), barHeight),
                cornerRadius = CornerRadius(corner, corner)
            )

            // Thumb glow & frosted pill handle
            if (enabled) {
                drawCircle(
                    color = VesperTeal.copy(alpha = 0.25f),
                    radius = 15.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
            }
            drawRoundRect(
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.65f),
                topLeft = Offset(cx - 12.dp.toPx(), thumbY - 7.dp.toPx()),
                size = Size(24.dp.toPx(), 14.dp.toPx()),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            )
            drawCircle(
                color = accent,
                radius = 3.dp.toPx(),
                center = Offset(cx, thumbY)
            )
        }
    }
}
