package com.prism.music.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prism.music.AppContainer
import com.prism.music.data.AlbumSort
import com.prism.music.data.SongSort
import com.prism.music.data.model.Song
import com.prism.music.ui.components.AlbumCard
import com.prism.music.ui.components.Artwork
import com.prism.music.ui.components.EmptyState
import com.prism.music.ui.components.SongMenuHost
import com.prism.music.ui.components.SongRow
import com.prism.music.ui.components.ArtistRow
import com.prism.music.ui.glass.SegmentedControl
import kotlinx.coroutines.launch
import com.prism.music.ui.navigation.Routes

/** Library tab: segmented Songs / Albums / Artists / Playlists / Favorites. */
@Composable
fun LibraryScreen(container: AppContainer, nav: (String) -> Unit) {
    val library by container.musicRepository.library.collectAsState()
    val settings by container.settingsStore.settings.collectAsState()
    val favorites by container.libraryStore.favorites.collectAsState()
    val playlists by container.libraryStore.playlists.collectAsState()
    val connection = container.playerConnection
    val currentSong by connection.currentSong.collectAsState()
    val scope = rememberCoroutineScope()

    var segment by rememberSaveable { mutableIntStateOf(0) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var menuIndex by remember { mutableIntStateOf(0) }
    var showNewPlaylist by remember { mutableStateOf(false) }

    val sortedSongs = remember(library.songs, settings.songSort) {
        when (settings.songSort) {
            SongSort.TITLE -> library.songs.sortedBy { it.title.lowercase() }
            SongSort.ARTIST -> library.songs.sortedBy { it.artist.lowercase() }
            SongSort.ALBUM -> library.songs.sortedBy { it.album.lowercase() }
            SongSort.RECENT -> library.songs.sortedByDescending { it.dateAddedMs }
            SongSort.DURATION -> library.songs.sortedBy { it.durationMs }
        }
    }
    val sortedAlbums = remember(library.albums, settings.albumSort) {
        when (settings.albumSort) {
            AlbumSort.TITLE -> library.albums.sortedBy { it.title.lowercase() }
            AlbumSort.ARTIST -> library.albums.sortedBy { it.artist.lowercase() }
            AlbumSort.YEAR -> library.albums.sortedBy { it.year }
            AlbumSort.RECENT -> library.albums.sortedByDescending {
                it.songs.maxOf { s -> s.dateAddedMs }
            }
        }
    }
    val favoriteSongs = favorites.mapNotNull { id -> library.songs.firstOrNull { it.id == id } }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(text = "Library", style = MaterialTheme.typography.displayLarge)
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(12.dp))
            SegmentedControl(
                options = listOf("Songs", "Albums", "Artists", "Playlists", "Favs"),
                selected = segment,
                onSelect = { segment = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        when (segment) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(sortedSongs.size, key = { sortedSongs[it].id }) { i ->
                    val song = sortedSongs[i]
                    SongRow(
                        song = song,
                        isPlaying = currentSong?.id == song.id,
                        onClick = { connection.playSongs(sortedSongs, i, "Library") },
                        onMenu = {
                            menuSong = song
                            menuIndex = i
                        },
                    )
                }
            }
            1 -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                state = rememberLazyGridState(),
            ) {
                items(sortedAlbums.size, key = { sortedAlbums[it].id }) { i ->
                    val album = sortedAlbums[i]
                    AlbumCard(album = album, onClick = { nav(Routes.album(album.id)) })
                }
            }
            2 -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            ) {
                items(library.artists.size, key = { library.artists[it].id }) { i ->
                    val artist = library.artists[i]
                    ArtistRow(artist = artist, onClick = { nav(Routes.artist(artist.id)) })
                }
            }
            3 -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { showNewPlaylist = true },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .padding(0.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "New Playlist",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                items(playlists.size, key = { playlists[it].id }) { i ->
                    val playlist = playlists[i]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clickable { nav(Routes.playlist(playlist.id)) },
                    ) {
                        Artwork(artUri = null, size = 48.dp, shape = RoundedCornerShape(8.dp))
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${playlist.songIds.size} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (favoriteSongs.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.MusicNote,
                            title = "No favorites yet",
                            message = "Tap the ⋯ button on any song and choose Add to Favorites.",
                        )
                    }
                }
                items(favoriteSongs.size, key = { favoriteSongs[it].id }) { i ->
                    val song = favoriteSongs[i]
                    SongRow(
                        song = song,
                        isPlaying = currentSong?.id == song.id,
                        onClick = { connection.playSongs(favoriteSongs, i, "Favorites") },
                        onMenu = {
                            menuSong = song
                            menuIndex = i
                        },
                    )
                }
            }
        }
    }

    SongMenuHost(
        container = container,
        song = menuSong,
        songs = if (menuSong != null && menuSong in sortedSongs) sortedSongs else listOfNotNull(menuSong),
        index = if (menuSong in sortedSongs) menuIndex else 0,
        from = "Library",
        nav = nav,
        onDismiss = { menuSong = null },
    )

    if (showNewPlaylist) {
        var name by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNewPlaylist = false },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        scope.launch { container.libraryStore.createPlaylist(name.trim()) }
                        showNewPlaylist = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showNewPlaylist = false }) {
                    Text("Cancel")
                }
            },
            title = { Text("New playlist") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("Playlist name") },
                )
            },
        )
    }
}
