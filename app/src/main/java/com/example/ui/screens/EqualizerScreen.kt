package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DefaultEqPresets
import com.example.data.EqPreset
import com.example.ui.VesperUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillSlider
import com.example.ui.components.VerticalGlassPillSlider
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassFill
import com.example.ui.theme.LocalVesperAccent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EqualizerScreen(
    state: VesperUiState,
    bottomPadding: Dp,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onStereoWidthChange: (Float) -> Unit,
    onPreampGainChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onCrossfadeChange: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVesperAccent.current
    val eqEnabled = state.settings.eqEnabled
    val bands = state.settings.eqBands

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item("eq_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.eq_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.eq_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("eq_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_reset),
                        tint = TextSecondary
                    )
                }

                Switch(
                    checked = eqEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent,
                        uncheckedThumbColor = TextPrimary,
                        uncheckedTrackColor = GlassFill
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }
        }

        item("eq_presets") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DefaultEqPresets.forEach { preset ->
                    val active = state.settings.eqPresetName == preset.name
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) palette.accent else GlassFill,
                        border = BorderStroke(
                            1.dp,
                            if (active) palette.accentBright else GlassBorderLight
                        ),
                        onClick = { onSelectPreset(preset) },
                        modifier = Modifier.testTag("eq_preset_${preset.name.lowercase().replace(" ", "_")}")
                    ) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) palette.onAccent else TextPrimary,
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        item("eq_bands_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.settings.eqPresetName == "Custom") "Custom Curve" else state.settings.eqPresetName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (eqEnabled) palette.accentContainer else GlassFill
                        ) {
                            Text(
                                text = if (eqEnabled) "Active" else "Bypassed",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (eqEnabled) palette.accentBright else TextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        bands.forEach { norm ->
                            val db = (norm * 15f).toInt()
                            val label = if (db > 0) "+${db}dB" else "${db}dB"
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (eqEnabled) palette.accentBright else TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(56.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val padY = 14.dp.toPx()
                            val usableH = size.height - padY * 2f
                            val stepX = size.width / bands.size.toFloat()

                            listOf(0f, 0.5f, 1f).forEach { frac ->
                                val y = padY + usableH * frac
                                drawLine(
                                    color = Color.White.copy(alpha = if (frac == 0.5f) 0.16f else 0.08f),
                                    start = Offset(12.dp.toPx(), y),
                                    end = Offset(size.width - 12.dp.toPx(), y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val points = bands.mapIndexed { idx, v ->
                                val norm = ((v + 1f) / 2f).coerceIn(0f, 1f)
                                Offset(
                                    x = stepX * idx + stepX / 2f,
                                    y = padY + usableH * (1f - norm)
                                )
                            }
                            if (points.size >= 2) {
                                val curve = Path().apply {
                                    moveTo(points.first().x, points.first().y)
                                    for (i in 0 until points.lastIndex) {
                                        val curr = points[i]
                                        val next = points[i + 1]
                                        val midX = (curr.x + next.x) / 2f
                                        cubicTo(midX, curr.y, midX, next.y, next.x, next.y)
                                    }
                                }
                                drawPath(
                                    path = curve,
                                    brush = Brush.horizontalGradient(
                                        listOf(
                                            palette.accent.copy(alpha = if (eqEnabled) 0.55f else 0.18f),
                                            palette.accentBright.copy(alpha = if (eqEnabled) 0.65f else 0.2f),
                                            palette.accent.copy(alpha = if (eqEnabled) 0.55f else 0.18f)
                                        )
                                    ),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bands.forEachIndexed { idx, value ->
                                VerticalGlassPillSlider(
                                    value = value,
                                    enabled = eqEnabled,
                                    label = state.bandLabels.getOrElse(idx) { "Band ${idx + 1}" },
                                    onValueChange = { onBandChange(idx, it) },
                                    modifier = Modifier
                                        .height(220.dp)
                                        .testTag("eq_band_$idx")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        state.bandLabels.forEach { freq ->
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(56.dp)
                            )
                        }
                    }
                }
            }
        }

        // Spatial & Gain Effects
        item("eq_effects_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    EffectSliderRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = stringResource(R.string.eq_bass_boost),
                        value = state.settings.bassBoost,
                        valueText = "${(state.settings.bassBoost * 100).toInt()}%",
                        onValueChange = onBassBoostChange,
                        testTag = "eq_bass_slider"
                    )

                    EffectSliderRow(
                        icon = Icons.Rounded.SurroundSound,
                        title = stringResource(R.string.eq_virtualizer),
                        value = state.settings.stereoWidth,
                        valueText = "${(state.settings.stereoWidth * 100).toInt()}%",
                        onValueChange = onStereoWidthChange,
                        testTag = "eq_width_slider"
                    )

                    EffectSliderRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = stringResource(R.string.eq_preamp),
                        value = state.settings.preampGain,
                        valueRange = 0.1f..1f,
                        valueText = "${(state.settings.preampGain * 100).toInt()}%",
                        onValueChange = onPreampGainChange,
                        testTag = "eq_gain_slider"
                    )
                }
            }
        }

        // Speed, Pitch & Gapless Crossfade controls
        item("playback_tuning_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Playback & Transitions",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )

                    EffectSliderRow(
                        icon = Icons.Rounded.Speed,
                        title = "Playback Speed",
                        value = state.settings.playbackSpeed,
                        valueRange = 0.5f..2.0f,
                        valueText = "%.2fx".format(state.settings.playbackSpeed),
                        onValueChange = onSpeedChange,
                        testTag = "playback_speed_slider"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            val selected = kotlin.math.abs(state.settings.playbackSpeed - speed) < 0.03f
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.accent else GlassFill,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.accentBright else GlassBorderLight
                                ),
                                onClick = { onSpeedChange(speed) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (speed == 1.0f) "1x" else "${speed}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.onAccent else TextPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }

                    EffectSliderRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "Pitch Shift",
                        value = state.settings.playbackPitch,
                        valueRange = 0.75f..1.5f,
                        valueText = "%.2fx".format(state.settings.playbackPitch),
                        onValueChange = onPitchChange,
                        testTag = "playback_pitch_slider"
                    )

                    EffectSliderRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Gapless / Crossfade",
                        value = state.settings.crossfadeSeconds.toFloat(),
                        valueRange = 0f..8f,
                        valueText = if (state.settings.crossfadeSeconds == 0) "Gapless" else "${state.settings.crossfadeSeconds}s fade",
                        onValueChange = { onCrossfadeChange(it.toInt()) },
                        testTag = "crossfade_slider"
                    )
                }
            }
        }

        if (!state.hardwareEqAvailable) {
            item("eq_note") {
                Text(
                    text = "This device uses software gain control when hardware audio effects are unavailable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun EffectSliderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: Float,
    valueText: String,
    onValueChange: (Float) -> Unit,
    testTag: String,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val palette = LocalVesperAccent.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accentBright,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentBright
            )
        }
        GlassPillSlider(
            value = value,
            valueRange = valueRange,
            onValueChange = onValueChange,
            trackHeight = 8.dp,
            thumbRadius = 8.dp,
            contentDesc = title,
            modifier = Modifier.testTag(testTag)
        )
    }
}
