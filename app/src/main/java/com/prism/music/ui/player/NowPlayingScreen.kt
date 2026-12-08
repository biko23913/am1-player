package com.prism.music.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.prism.music.AppContainer
import com.prism.music.ui.components.Artwork
import com.prism.music.ui.glass.SegmentedControl
import com.prism.music.ui.glass.glassBackdrop
import com.prism.music.ui.glass.glassPanel
import androidx.compose.ui.draw.clip
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api

/**
 * The Now Playing sheet: blurred artwork backdrop, large art card,
 * transport controls, volume, synced lyrics and the Up Next queue.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable

fun NowPlayingScreen(
    container: AppContainer,
    isDark: Boolean,
    onDismiss: () -> Unit,
) {
    val connection = container.playerConnection
    val song by connection.currentSong.collectAsState()
    val queue by connection.queue.collectAsState()
    val currentIndex by connection.currentIndex.collectAsState()
    val position by connection.positionMs.collectAsState()
    val duration by connection.durationMs.collectAsState()
    val playingFrom by connection.playingFrom.collectAsState()
    val favorites by container.libraryStore.favorites.collectAsState()
    val scope = rememberCoroutineScope()

    val hazeState = rememberHazeState()
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Blurred artwork backdrop.
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = song?.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.4f
                        scaleY = 1.4f
                    }
                    .hazeSource(hazeState),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassBackdrop(hazeState, tint = Color.Black.copy(alpha = 0.30f)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f),
                            )
                        )
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            // Top bar.
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "PLAYING FROM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                    Text(
                        text = playingFrom.ifBlank { "Library" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(48.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Center: artwork or lyrics.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = {
                        (fadeIn(androidx.compose.animation.core.tween(260)) +
                            scaleIn(initialScale = 0.96f, animationSpec = androidx.compose.animation.core.tween(260))) togetherWith
                            (fadeOut(androidx.compose.animation.core.tween(260)) +
                                scaleOut(targetScale = 0.96f, animationSpec = androidx.compose.animation.core.tween(260)))
                    },
                    label = "artLyrics",
                ) { lyricsMode ->
                    if (lyricsMode) {
                        LyricsPane(
                            container = container,
                            song = song,
                            positionMs = position,
                            onSeek = { connection.seekToPosition(it) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        ArtworkCard(song?.artUri)
                    }
                }
            }

            // Title / artist / favorite.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "Nothing playing",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(),
                    )
                    Text(
                        text = song?.artist ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val songNow = song
                val isFavorite = songNow?.id != null && songNow.id in favorites
                val favScale = remember { Animatable(1f) }
                LaunchedEffect(isFavorite) {
                    favScale.snapTo(1.25f)
                    favScale.animateTo(
                        1f,
                        spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
                IconButton(
                    onClick = {
                        song?.let { scope.launch { container.libraryStore.toggleFavorite(it.id) } }
                    },
                    modifier = Modifier.graphicsLayer {
                        scaleX = favScale.value
                        scaleY = favScale.value
                    },
                ) {
                    AnimatedContent(
                        targetState = isFavorite,
                        transitionSpec = {
                            (fadeIn(androidx.compose.animation.core.tween(160)) +
                                scaleIn(initialScale = 0.7f, animationSpec = androidx.compose.animation.core.tween(160))) togetherWith
                                (fadeOut(androidx.compose.animation.core.tween(160)) +
                                    scaleOut(targetScale = 0.7f, animationSpec = androidx.compose.animation.core.tween(160)))
                        },
                        label = "favIcon",
                    ) { fav ->
                        Icon(
                            imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (fav) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PlayerSeekBar(
                position = position,
                duration = duration,
                onSeek = { connection.seekToPosition(it) },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(6.dp))

            TransportControls(connection = connection, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(6.dp))

            VolumeSlider(connection = connection, modifier = Modifier.fillMaxWidth())

            Spacer(modifier = Modifier.height(10.dp))

            // Up Next preview bar — translucent glass with a hairline edge.
            val nextTitle = queue.getOrNull(currentIndex + 1)?.title ?: "End of queue"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(
                        shape = RoundedCornerShape(16.dp),
                        tint = Color.White.copy(alpha = 0.10f),
                        borderColor = Color.White.copy(alpha = 0.14f),
                    )
                    .clickable { showQueueSheet = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Up Next · $nextTitle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    modifier = Modifier.weight(1f).basicMarquee(),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            SegmentedControl(
                options = listOf("Artwork", "Lyrics"),
                selected = if (showLyrics) 1 else 0,
                onSelect = { showLyrics = it == 1 },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(6.dp))
        }

        if (showQueueSheet) {
            ModalBottomSheet(
                onDismissRequest = { showQueueSheet = false },
                containerColor = Color(0xFF151517),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            ) {
                Text(
                    text = "Up Next",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                QueuePane(
                    connection = connection,
                    onSeekToIndex = {
                        connection.seekTo(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(430.dp)
                        .padding(horizontal = 12.dp),
                )
            }
        }
    }
}

/** Large centered artwork card with entrance scale + shadow. */
@Composable
private fun ArtworkCard(artUri: String?) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "artworkScale",
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        val accentShadow = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 40.dp,
                    shape = RoundedCornerShape(22.dp),
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = accentShadow.copy(alpha = 0.35f),
                ),
        ) {
            if (artUri != null) {
                AsyncImage(
                    model = artUri,
                    contentDescription = "Album artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp)),
                )
            } else {
                Artwork(artUri = null, size = androidx.compose.ui.unit.Dp.Unspecified)
            }
        }
    }
}