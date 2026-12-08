package com.prism.music.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.collectAsState
import dev.chrisbanes.haze.HazeState
import com.prism.music.playback.PlayerConnection
import com.prism.music.ui.components.Artwork
import androidx.compose.foundation.layout.fillMaxHeight

/**
 * Floating frosted-glass mini player above the tab bar — artwork, title,
 * play/pause + skip, and a hairline progress bar along the bottom edge.
 */
@Composable
fun MiniPlayer(
    connection: PlayerConnection,
    isDark: Boolean,
    hazeState: HazeState,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song by connection.currentSong.collectAsState()
    val isPlaying by connection.isPlaying.collectAsState()
    val position by connection.positionMs.collectAsState()
    val duration by connection.durationMs.collectAsState()
    val accent = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val current = song ?: return

    Box(modifier = modifier.padding(horizontal = 12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .pressScale(interaction, amount = 0.98f)
                .clickable(interactionSource = interaction, indication = null) { onExpand() }
                .glassSurface(
                    state = hazeState,
                    shape = RoundedCornerShape(20.dp),
                    tint = glassTint(isDark),
                )
                .padding(horizontal = 10.dp),
        ) {
            Artwork(
                artUri = current.artUri,
                size = 42.dp,
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(11.dp),
                    ambientColor = Color.Black.copy(alpha = 0.30f),
                    spotColor = accent.copy(alpha = 0.30f),
                ),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = current.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = { connection.togglePlayPause() },
                interactionSource = playInteraction,
                modifier = Modifier.pressScale(playInteraction, amount = 0.82f),
            ) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.6f, animationSpec = tween(150))) togetherWith
                            (fadeOut(tween(150)) + scaleOut(targetScale = 0.6f, animationSpec = tween(150)))
                    },
                    label = "miniPlayPause",
                ) { playing ->
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            IconButton(
                onClick = { connection.seekNext() },
                interactionSource = nextInteraction,
                modifier = Modifier.pressScale(nextInteraction, amount = 0.85f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Specular highlight across the top edge of the pill.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                    ),
                ),
        )

        // Hairline progress along the bottom edge of the pill.
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(2.dp),
        ) {
            val progress by animateFloatAsState(
                targetValue = if (duration > 0) {
                    (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                } else 0f,
                animationSpec = tween(durationMillis = 320, easing = LinearEasing),
                label = "miniProgress",
            )
            if (duration > 0) {
                Box(
                    modifier = Modifier
                        .width((maxWidth * progress).coerceAtLeast(2.dp))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent),
                )
            }
        }
    }
}
