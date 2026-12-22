package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.VesperUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillSlider
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassFill
import com.example.ui.theme.LocalVesperAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SleepTimerScreen(
    state: VesperUiState,
    bottomPadding: Dp,
    onStartMinutes: (Int) -> Unit,
    onStartEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onToggleFadeOut: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVesperAccent.current
    val timer = state.sleepTimer
    var selectedMinutes by remember { mutableFloatStateOf(20f) }

    val presets = listOf(5, 10, 15, 30, 45, 60)

    val dialProgress = when {
        timer.isActive && timer.endOfTrack -> 1f
        timer.isActive && timer.totalSeconds > 0 -> {
            (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
        }
        else -> (selectedMinutes / 60f).coerceIn(0.05f, 1f)
    }

    val centerReadout = when {
        timer.isActive && timer.endOfTrack -> "End Track"
        timer.isActive -> {
            val mins = timer.remainingSeconds / 60
            val secs = timer.remainingSeconds % 60
            "%02d:%02d".format(mins, secs)
        }
        else -> "${selectedMinutes.toInt()} min"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item("sleep_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.sleep_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.sleep_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Frosted circular countdown dial
        item("sleep_dial") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(204.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 14.dp.toPx()
                            val inset = stroke / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

                            // Track ring
                            drawArc(
                                color = Color.White.copy(alpha = 0.11f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )

                            // Active luminous teal sweep arc
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(palette.accent, palette.accentBright, palette.accent)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * dialProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = palette.accentBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = centerReadout,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (timer.isActive) "Active countdown" else "Ready to start",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (timer.isActive) palette.accentBright else TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Custom duration pill slider
                    GlassPillSlider(
                        value = selectedMinutes,
                        valueRange = 1f..90f,
                        onValueChange = { selectedMinutes = it },
                        trackHeight = 8.dp,
                        thumbRadius = 9.dp,
                        contentDesc = "Sleep timer minutes",
                        modifier = Modifier.testTag("sleep_duration_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1 min", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${selectedMinutes.toInt()} min", style = MaterialTheme.typography.labelSmall, color = palette.accentBright)
                        Text("90 min", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (timer.isActive) {
                        OutlinedButton(
                            onClick = onCancelTimer,
                            border = BorderStroke(1.dp, ErrorSoft.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ErrorSoft.copy(alpha = 0.14f),
                                contentColor = ErrorSoft
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("sleep_cancel_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_stop_timer), style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        Button(
                            onClick = { onStartMinutes(selectedMinutes.toInt()) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("sleep_start_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Start ${selectedMinutes.toInt()}-min timer",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Quick preset chips
        item("sleep_presets") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Quick presets",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.take(3).forEach { mins ->
                            PresetChip(
                                label = "$mins min",
                                selected = !timer.isActive && selectedMinutes.toInt() == mins,
                                onClick = {
                                    selectedMinutes = mins.toFloat()
                                    onStartMinutes(mins)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.drop(3).forEach { mins ->
                            PresetChip(
                                label = "$mins min",
                                selected = !timer.isActive && selectedMinutes.toInt() == mins,
                                onClick = {
                                    selectedMinutes = mins.toFloat()
                                    onStartMinutes(mins)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Options card
        item("sleep_options") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeDown,
                            contentDescription = null,
                            tint = palette.accentBright
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.sleep_fade_out),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Lowers volume gently during final 10 seconds",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = state.settings.sleepFadeOut,
                            onCheckedChange = onToggleFadeOut,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent,
                                uncheckedThumbColor = TextPrimary,
                                uncheckedTrackColor = GlassFill
                            ),
                            modifier = Modifier.testTag("sleep_fade_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = onStartEndOfTrack,
                        border = BorderStroke(1.dp, GlassBorderLight),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GlassFill,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sleep_end_of_track_button")
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.sleep_end_of_track), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVesperAccent.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) palette.accent else GlassFill,
        border = BorderStroke(1.dp, if (selected) palette.accentBright else GlassBorderLight),
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) palette.onAccent else TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }
}
