package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MainDestination
import com.example.data.Track
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassPanelBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VesperDeepNight
import com.example.ui.theme.VesperPurple
import com.example.ui.theme.VesperTeal
import com.example.ui.theme.VesperTealBright
import com.example.ui.theme.VesperTealContainer

@Composable
fun FrostedMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isFavorite: Boolean,
    progressFraction: Float,
    sleepActive: Boolean,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(shape)
            .border(1.dp, GlassBorderLight, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = VesperTeal.copy(alpha = 0.3f)),
                onClick = onExpand
            )
            .testTag("mini_player")
    ) {
        // Blurred album art carried over into the mini-player surface
        val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(26.dp)
        } else Modifier

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(VesperPurple.copy(alpha = 0.72f))
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurMod)
                    .alpha(0.38f)
            ) {
                AlbumArtImage(
                    albumArtUri = track.albumArtUri,
                    fallbackArtRes = track.fallbackArtRes,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().fillMaxHeight()
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                VesperDeepNight.copy(alpha = 0.56f),
                                GlassPanelBg.copy(alpha = 0.58f),
                                VesperDeepNight.copy(alpha = 0.60f)
                            )
                        )
                    )
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            // Slim teal progress line hugging the top glass rim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(VesperTeal, VesperTealBright)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    albumArtUri = track.albumArtUri,
                    fallbackArtRes = track.fallbackArtRes,
                    contentDescription = stringResource(R.string.cd_album_art),
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(13.dp))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (sleepActive) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = VesperTealBright,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("mini_player_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.action_favorite),
                        tint = if (isFavorite) VesperTeal else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_player_play_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(VesperTealContainer)
                            .border(1.dp, VesperTeal.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                            tint = VesperTealBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private data class NavItemSpec(
    val destination: MainDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val navItems = listOf(
    NavItemSpec(
        MainDestination.LIBRARY,
        R.string.nav_library,
        Icons.Rounded.LibraryMusic,
        Icons.Outlined.LibraryMusic,
        "nav_library"
    ),
    NavItemSpec(
        MainDestination.SCANNER,
        R.string.nav_folders,
        Icons.Rounded.FolderOpen,
        Icons.Outlined.FolderOpen,
        "nav_scanner"
    ),
    NavItemSpec(
        MainDestination.EQUALIZER,
        R.string.nav_equalizer,
        Icons.Rounded.GraphicEq,
        Icons.Outlined.GraphicEq,
        "nav_equalizer"
    ),
    NavItemSpec(
        MainDestination.SLEEP,
        R.string.nav_sleep,
        Icons.Rounded.Bedtime,
        Icons.Outlined.Bedtime,
        "nav_sleep"
    )
)

@Composable
fun FrostedBottomNavBar(
    current: MainDestination,
    sleepActive: Boolean,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        VesperDeepNight.copy(alpha = 0.0f),
                        VesperDeepNight.copy(alpha = 0.85f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            fillColor = GlassPanelBg.copy(alpha = 0.68f),
            borderColor = GlassBorderLight
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val selected = current == item.destination
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) VesperTealBright else TextSecondary,
                        animationSpec = tween(200),
                        label = "nav_color"
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) VesperTealContainer else Color.Transparent,
                        animationSpec = tween(200),
                        label = "nav_bg"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(bgColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = VesperTeal.copy(alpha = 0.3f)),
                                onClick = { onSelect(item.destination) }
                            )
                            .padding(vertical = 8.dp)
                            .testTag(item.tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = stringResource(item.labelRes),
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (item.destination == MainDestination.SLEEP && sleepActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(VesperTeal)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FrostedNavRail(
    current: MainDestination,
    sleepActive: Boolean,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxHeight()
            .width(84.dp)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        shape = RoundedCornerShape(28.dp),
        fillColor = GlassPanelBg.copy(alpha = 0.65f),
        borderColor = GlassBorderLight
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            navItems.forEach { item ->
                val selected = current == item.destination
                val tint = if (selected) VesperTealBright else TextSecondary
                val bg = if (selected) VesperTealContainer else Color.Transparent

                Box(
                    modifier = Modifier
                        .size(width = 60.dp, height = 58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = VesperTeal.copy(alpha = 0.3f)),
                            onClick = { onSelect(item.destination) }
                        )
                        .testTag(item.tag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = stringResource(item.labelRes),
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            if (item.destination == MainDestination.SLEEP && sleepActive) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(VesperTeal)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(item.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
