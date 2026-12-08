package com.prism.music.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.prism.music.AppContainer
import com.prism.music.data.model.Song
import com.prism.music.ui.components.AlbumCard
import com.prism.music.ui.components.Artwork
import com.prism.music.ui.components.EmptyState
import com.prism.music.ui.components.PillButton
import com.prism.music.ui.components.SectionHeader
import com.prism.music.ui.glass.pressScale
import com.prism.music.util.greeting
import com.prism.music.ui.navigation.Routes

/** "Listen Now" — recently played, jump back in, favorites, shelves. */
@Composable
fun HomeScreen(container: AppContainer, nav: (String) -> Unit) {
    val library by container.musicRepository.library.collectAsState()
    val recentlyPlayed by container.libraryStore.recentlyPlayed.collectAsState()
    val favorites by container.libraryStore.favorites.collectAsState()
    val connection = container.playerConnection
    val currentSong by connection.currentSong.collectAsState()
    val isPlaying by connection.isPlaying.collectAsState()

    val recentSongs = recentlyPlayed.mapNotNull { (id, _) ->
        library.songs.firstOrNull { it.id == id }
    }
    val jumpBackAlbums = recentlyPlayed.mapNotNull { (id, _) ->
        library.songs.firstOrNull { it.id == id }?.albumId
    }.distinct().mapNotNull { library.albumById(it) }
    val favoriteSongs = favorites.mapNotNull { id -> library.songs.firstOrNull { it.id == id } }
    val recentAlbums = library.albums.sortedByDescending { it.songs.maxOf { s -> s.dateAddedMs } }
    val artists = library.artists.take(12)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 170.dp),
    ) {
        item {
            Column(modifier = Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(
                    text = greeting(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = "Listen Now", style = MaterialTheme.typography.displayLarge)
            }
        }

        if (library.songs.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.MusicNote,
                    title = if (container.musicRepository.hasAudioPermission()) {
                        "No music found"
                    } else {
                        "Music access needed"
                    },
                    message = if (container.musicRepository.hasAudioPermission()) {
                        "We couldn't find any songs on this device yet. Add audio files to your Music folder and pull down to rescan in Settings."
                    } else {
                        "Prism needs permission to read your music library. Open Settings and grant the Music and audio permission."
                    },
                )
            }
        } else {
            if (recentSongs.isNotEmpty()) {
                item { SectionHeader("Recently Played") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recentSongs.size) { i ->
                            val song = recentSongs[i]
                            SongShelfCard(song = song, accent = MaterialTheme.colorScheme.primary) {
                                connection.playSongs(recentSongs, i, "Recently Played")
                            }
                        }
                    }
                }
            }

            if (jumpBackAlbums.isNotEmpty()) {
                item { SectionHeader("Jump Back In") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(jumpBackAlbums.size) { i ->
                            val album = jumpBackAlbums[i]
                            Column(modifier = Modifier.width(140.dp)) {
                                AlbumCard(album = album, onClick = { nav(Routes.album(album.id)) })
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PillButton(
                        text = "Shuffle All",
                        icon = Icons.Rounded.Shuffle,
                        accent = MaterialTheme.colorScheme.primary,
                    ) {
                        connection.shuffleAndPlay(library.songs, "Library")
                    }
                }
            }

            if (favoriteSongs.isNotEmpty()) {
                item { SectionHeader("Favorites") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(favoriteSongs.size) { i ->
                            val song = favoriteSongs[i]
                            SongShelfCard(song = song, accent = MaterialTheme.colorScheme.primary) {
                                connection.playSongs(favoriteSongs, i, "Favorites")
                            }
                        }
                    }
                }
            }

            if (recentAlbums.isNotEmpty()) {
                item { SectionHeader("Recently Added") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recentAlbums.size) { i ->
                            val album = recentAlbums[i]
                            Column(modifier = Modifier.width(150.dp)) {
                                AlbumCard(album = album, onClick = { nav(Routes.album(album.id)) })
                            }
                        }
                    }
                }
            }

            if (artists.isNotEmpty()) {
                item { SectionHeader("Artists") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(artists.size) { i ->
                            val artist = artists[i]
                            val interaction = remember { MutableInteractionSource() }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(84.dp)
                                    .pressScale(interaction)
                                    .clickable(interactionSource = interaction, indication = null) {
                                        nav(Routes.artist(artist.id))
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f),
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Big shelf card for a single song (artwork + title + artist). */
@Composable
private fun SongShelfCard(song: Song, accent: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .width(150.dp)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
    ) {
        Box(
            modifier = Modifier.shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color.Black.copy(alpha = 0.30f),
                spotColor = accent.copy(alpha = 0.25f),
            ),
        ) {
            Artwork(
                artUri = song.artUri,
                size = 150.dp,
                shape = RoundedCornerShape(14.dp),
            )
        }
        Text(
            text = song.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
