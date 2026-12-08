package com.prism.music.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prism.music.AppContainer
import com.prism.music.data.lyrics.LrcParser
import com.prism.music.data.model.Lyrics
import com.prism.music.data.model.Song

/**
 * Lyrics panel for the Now Playing screen. Synced lyrics highlight the
 * current line (tap a line to seek); plain text lyrics scroll freely.
 */
@Composable
fun LyricsPane(
    container: AppContainer,
    song: Song?,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lyrics by remember(song?.id) { mutableStateOf<Lyrics?>(null) }
    var loading by remember(song?.id) { mutableStateOf(song != null) }

    LaunchedEffect(song?.id) {
        if (song == null) {
            lyrics = null
            loading = false
        } else {
            loading = true
            lyrics = container.lyricsProvider.load(song)
            loading = false
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val currentLyrics = lyrics
        when {
            song == null -> {}
            loading -> CircularProgressIndicator(color = Color.White)
            currentLyrics == null -> NoLyricsCard(song)
            currentLyrics.synced -> SyncedLyrics(
                lyrics = currentLyrics,
                positionMs = positionMs,
                onSeek = onSeek,
                modifier = Modifier.fillMaxSize(),
            )
            else -> PlainLyrics(lyrics = currentLyrics, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun NoLyricsCard(song: Song) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(32.dp)
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .padding(24.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = "No lyrics found",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = "Add \"${song.title}.lrc\" next to the audio file to get synced lyrics.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun SyncedLyrics(
    lyrics: Lyrics,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val activeIndex = LrcParser.activeLineIndex(lyrics, positionMs)

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            runCatching { listState.animateScrollToItem(activeIndex) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(lyrics.lines.size) { i ->
            val line = lyrics.lines[i]
            val isActive = i == activeIndex
            val scale by animateFloatAsState(
                targetValue = if (isActive) 1f else 0.88f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "lyricScale",
            )
            val alpha by animateFloatAsState(
                targetValue = if (isActive) 1f else 0.34f,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "lyricAlpha",
            )
            val fontSize by animateFloatAsState(
                targetValue = if (isActive) 25f else 20f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "lyricSize",
            )
            Text(
                text = line.text,
                color = Color.White.copy(alpha = alpha),
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.25f).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(line.timeMs) }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

@Composable
private fun PlainLyrics(lyrics: Lyrics, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        lyrics.lines.forEach { line ->
            Text(
                text = line.text,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            )
        }
    }
}
