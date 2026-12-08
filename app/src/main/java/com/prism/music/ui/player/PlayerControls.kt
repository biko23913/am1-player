package com.prism.music.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.prism.music.playback.PlayerConnection
import com.prism.music.ui.glass.GlassSlider
import com.prism.music.ui.glass.pressScale
import com.prism.music.util.formatDuration
import androidx.media3.common.Player
import androidx.compose.foundation.layout.padding

/** Seek bar with elapsed / remaining labels and Apple-style scrub knob. */
@Composable
fun PlayerSeekBar(
    position: Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scrubValue by remember { mutableStateOf<Float?>(null) }
    val shown = scrubValue ?: if (duration > 0) {
        (position.toFloat() / duration).coerceIn(0f, 1f)
    } else 0f

    Column(modifier = modifier) {
        GlassSlider(
            value = shown,
            onValueChange = { scrubValue = it },
            onDragEnd = {
                scrubValue?.let { v -> onSeek((v * duration).toLong()) }
                scrubValue = null
            },
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Playback position" },
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            val elapsed = if (scrubValue != null) (shown * duration).toLong() else position
            Text(
                text = formatDuration(elapsed),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.6f),
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "-" + formatDuration((duration - position).coerceAtLeast(0L)),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.6f),
            )
        }
    }
}

/** Shuffle / previous / play-pause / next / repeat transport row. */
@Composable
fun TransportControls(
    connection: PlayerConnection,
    modifier: Modifier = Modifier,
) {
    val isPlaying by connection.isPlaying.collectAsState()
    val shuffleEnabled by connection.shuffleEnabled.collectAsState()
    val repeatMode by connection.repeatMode.collectAsState()
    val accent = MaterialTheme.colorScheme.primary
    val idle = Color.White.copy(alpha = 0.55f)
    val main = Color.White

    val shuffleInteraction = remember { MutableInteractionSource() }
    val prevInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val repeatInteraction = remember { MutableInteractionSource() }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
        modifier = modifier.fillMaxWidth(),
    ) {
        IconButton(
            onClick = { connection.toggleShuffle() },
            interactionSource = shuffleInteraction,
            modifier = Modifier.pressScale(shuffleInteraction, amount = 0.86f),
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = if (shuffleEnabled) accent else idle,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(
            onClick = { connection.seekPrevious() },
            interactionSource = prevInteraction,
            modifier = Modifier.pressScale(prevInteraction, amount = 0.86f),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = main,
                modifier = Modifier.size(40.dp),
            )
        }
        IconButton(
            onClick = { connection.togglePlayPause() },
            interactionSource = playInteraction,
            modifier = Modifier
                .size(76.dp)
                .pressScale(playInteraction, amount = 0.92f)
                .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(androidx.compose.animation.core.tween(160)) +
                        androidx.compose.animation.scaleIn(
                            initialScale = 0.6f,
                            animationSpec = androidx.compose.animation.core.tween(160),
                        )) togetherWith
                        (fadeOut(androidx.compose.animation.core.tween(160)) +
                        androidx.compose.animation.scaleOut(
                            targetScale = 0.6f,
                            animationSpec = androidx.compose.animation.core.tween(160),
                        ))
                },
                label = "playPause",
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = main,
                    modifier = Modifier.size(58.dp),
                )
            }
        }
        IconButton(
            onClick = { connection.seekNext() },
            interactionSource = nextInteraction,
            modifier = Modifier.pressScale(nextInteraction, amount = 0.86f),
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = main,
                modifier = Modifier.size(40.dp),
            )
        }
        IconButton(
            onClick = { connection.cycleRepeat() },
            interactionSource = repeatInteraction,
            modifier = Modifier.pressScale(repeatInteraction, amount = 0.86f),
        ) {
            Icon(
                imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                },
                contentDescription = "Repeat",
                tint = if (repeatMode != Player.REPEAT_MODE_OFF) accent else idle,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** Player-relative volume slider (0..1) with speaker glyphs. */
@Composable
fun VolumeSlider(
    connection: PlayerConnection,
    modifier: Modifier = Modifier,
) {
    val controller by connection.controller.collectAsState()
    var volume by remember(controller != null) {
        mutableFloatStateOf(controller?.volume ?: 1f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(horizontal = 8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.VolumeDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp),
        )
        GlassSlider(
            value = volume,
            onValueChange = {
                volume = it
                connection.setVolume(it)
            },
            showKnob = false,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .semantics { contentDescription = "Volume" },
        )
        Icon(
            imageVector = Icons.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp),
        )
    }
}
