package com.prism.music.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prism.music.AppContainer
import com.prism.music.data.model.Playlist
import com.prism.music.data.model.Song
import com.prism.music.ui.components.AlbumCard
import com.prism.music.ui.components.Artwork
import com.prism.music.ui.components.EmptyState
import com.prism.music.ui.components.PillButton
import com.prism.music.ui.components.SongMenuHost
import com.prism.music.ui.components.SongRow
import kotlinx.coroutines.launch
import com.prism.music.ui.navigation.Routes

// ---------------------------------------------------------------- Album

@Composable
fun AlbumDetailScreen(
    container: AppContainer,
    albumId: Long,
    onBack: () -> Unit,
    nav: (String) -> Unit,
) {
    val library by container.musicRepository.library.collectAsState()
    val album = library.albumById(albumId)
    DetailScaffold(onBack = onBack) {
        if (album == null) {
            EmptyState(
                icon = Icons.Rounded.MusicNote,
                title = "Album not found",
                message = "This album is no longer in your library. Try rescanning.",
            )
        } else {
            AlbumContent(container = container, album = album, nav = nav)
        }
    }
}

@Composable
private fun AlbumContent(container: AppContainer, album: com.prism.music.data.model.Album, nav: (String) -> Unit) {
    val connection = container.playerConnection
    val currentSong by connection.currentSong.collectAsState()
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val songs = album.songs

    LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
        item {
            // Atmospheric wash behind the album header, tinted by the accent.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                Color.Transparent,
                            )
                        )
                    ),
            ) {
                HeaderContent(
                    title = album.title,
                    subtitle = album.artist,
                    caption = buildString {
                        if (album.year > 0) append("${album.year} · ")
                        append("${album.songCount} songs")
                    },
                    artUri = album.artUri,
                ) {
                    PillButton(
                        text = "Play",
                        icon = Icons.Rounded.PlayArrow,
                        accent = MaterialTheme.colorScheme.primary,
                    ) { connection.playSongs(songs, 0, "Album • ${album.title}") }
                    Spacer(modifier = Modifier.width(12.dp))
                    PillButton(
                        text = "Shuffle",
                        icon = Icons.Rounded.Shuffle,
                        accent = MaterialTheme.colorScheme.primary,
                        filled = false,
                    ) { connection.shuffleAndPlay(songs, "Album • ${album.title}") }
                }
            }
        }
        items(songs.size, key = { "al_${songs[it].id}" }) { i ->
            val song = songs[i]
            SongRow(
                song = song,
                isPlaying = currentSong?.id == song.id,
                onClick = { connection.playSongs(songs, i, "Album • ${album.title}") },
                onMenu = { menuSong = song },
            )
        }
    }

    SongMenuHost(
        container = container,
        song = menuSong,
        songs = songs,
        index = songs.indexOfFirst { it == menuSong }.coerceAtLeast(0),
        from = "Album • ${album.title}",
        nav = nav,
        onDismiss = { menuSong = null },
    )
}

// ---------------------------------------------------------------- Artist

@Composable
fun ArtistDetailScreen(
    container: AppContainer,
    artistId: Long,
    onBack: () -> Unit,
    nav: (String) -> Unit,
) {
    val library by container.musicRepository.library.collectAsState()
    val playCounts by container.libraryStore.playCounts.collectAsState()
    val artist = library.artistById(artistId)
    DetailScaffold(onBack = onBack) {
        if (artist == null) {
            EmptyState(
                icon = Icons.Rounded.MusicNote,
                title = "Artist not found",
                message = "This artist is no longer in your library. Try rescanning.",
            )
        } else {
            ArtistContent(
                container = container,
                artistName = artist.name,
                albumCount = artist.albumCount,
                songCount = artist.songCount,
                songs = library.songsOfArtist(artistId).sortedByDescending { playCounts[it.id] ?: 0 },
                albums = library.albumsOfArtist(artistId),
                nav = nav,
            )
        }
    }
}

@Composable
private fun ArtistContent(
    container: AppContainer,
    artistName: String,
    albumCount: Int,
    songCount: Int,
    songs: List<Song>,
    albums: List<com.prism.music.data.model.Album>,
    nav: (String) -> Unit,
) {
    val connection = container.playerConnection
    val currentSong by connection.currentSong.collectAsState()
    var menuSong by remember { mutableStateOf<Song?>(null) }

    LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                            )
                        )
                    ),
            ) {
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                    Text(
                        text = artistName,
                        style = MaterialTheme.typography.displayLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$albumCount albums · $songCount songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                PillButton(
                    text = "Shuffle",
                    icon = Icons.Rounded.Shuffle,
                    accent = MaterialTheme.colorScheme.primary,
                ) { connection.shuffleAndPlay(songs, "Artist • $artistName") }
            }
        }
        items(songs.size, key = { "ar_${songs[it].id}" }) { i ->
            val song = songs[i]
            SongRow(
                song = song,
                isPlaying = currentSong?.id == song.id,
                onClick = { connection.playSongs(songs, i, "Artist • $artistName") },
                onMenu = { menuSong = song },
            )
        }
        if (albums.isNotEmpty()) {
            item {
                Text(
                    text = "Albums",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(albums.size) { i ->
                        val album = albums[i]
                        Column(modifier = Modifier.width(140.dp)) {
                            AlbumCard(album = album, onClick = { nav(Routes.album(album.id)) })
                        }
                    }
                }
            }
        }
    }

    SongMenuHost(
        container = container,
        song = menuSong,
        songs = songs,
        index = songs.indexOfFirst { it == menuSong }.coerceAtLeast(0),
        from = "Artist • $artistName",
        nav = {},
        onDismiss = { menuSong = null },
    )
}

// ---------------------------------------------------------------- Playlist

@Composable
fun PlaylistDetailScreen(
    container: AppContainer,
    playlistId: Long,
    onBack: () -> Unit,
) {
    val library by container.musicRepository.library.collectAsState()
    val favorites by container.libraryStore.favorites.collectAsState()
    val playlists by container.libraryStore.playlists.collectAsState()
    val scope = rememberCoroutineScope()

    val isFavorites = playlistId == Routes.FAVORITES_ID
    val playlist: Playlist? = playlists.firstOrNull { it.id == playlistId }
    val songs: List<Song> = if (isFavorites) {
        library.songs.filter { it.id in favorites }
    } else {
        playlist?.songIds?.mapNotNull { id -> library.songs.firstOrNull { it.id == id } } ?: emptyList()
    }
    val name = if (isFavorites) "Favorites" else (playlist?.name ?: "Playlist")

    var showPlaylistMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val connection = container.playerConnection
    val currentSong by connection.currentSong.collectAsState()

    DetailScaffold(onBack = onBack) {
        if (!isFavorites && playlist == null) {
            EmptyState(
                icon = Icons.Rounded.MusicNote,
                title = "Playlist not found",
                message = "This playlist was deleted.",
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 170.dp)) {
                item {
                    HeaderContent(
                        title = name,
                        subtitle = if (isFavorites) "Your loved songs" else "Playlist",
                        caption = "${songs.size} songs",
                        artUri = null,
                        showPlaylistMenu = !isFavorites,
                        onPlaylistMenu = { showPlaylistMenu = true },
                    ) {
                        PillButton(
                            text = "Play",
                            icon = Icons.Rounded.PlayArrow,
                            accent = MaterialTheme.colorScheme.primary,
                        ) { connection.playSongs(songs, 0, "Playlist • $name") }
                        Spacer(modifier = Modifier.width(12.dp))
                        PillButton(
                            text = "Shuffle",
                            icon = Icons.Rounded.Shuffle,
                            accent = MaterialTheme.colorScheme.primary,
                            filled = false,
                        ) { connection.shuffleAndPlay(songs, "Playlist • $name") }
                    }
                }
                if (songs.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.MusicNote,
                            title = if (isFavorites) "No favorites yet" else "Empty playlist",
                            message = if (isFavorites) {
                                "Tap the ⋯ button on any song and choose Add to Favorites."
                            } else {
                                "Add songs from their ⋯ menu → Add to playlist…"
                            },
                        )
                    }
                } else {
                    items(songs.size, key = { "pl_${playlist?.id ?: 0}_${songs[it].id}" }) { i ->
                        val song = songs[i]
                        SongRow(
                            song = song,
                            isPlaying = currentSong?.id == song.id,
                            onClick = { connection.playSongs(songs, i, "Playlist • $name") },
                            onMenu = { menuSong = song },
                        )
                    }
                }
            }
        }
    }

    SongMenuHost(
        container = container,
        song = menuSong,
        songs = songs,
        index = songs.indexOfFirst { it == menuSong }.coerceAtLeast(0),
        from = "Playlist • $name",
        nav = {},
        onDismiss = { menuSong = null },
        removeFromPlaylist = if (!isFavorites && playlist != null) {
            { menuSong?.let { song -> scope.launch { container.libraryStore.removeFromPlaylist(playlist.id, song.id) } } }
        } else null,
    )

    if (showPlaylistMenu && playlist != null) {
        AlertDialog(
            onDismissRequest = { showPlaylistMenu = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPlaylistMenu = false }) { Text("Cancel") }
            },
            title = { Text(playlist.name) },
            text = {
                Column {
                    Text(
                        text = "Rename",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPlaylistMenu = false
                                showRenameDialog = true
                            }
                            .padding(vertical = 10.dp),
                    )
                    Text(
                        text = "Delete playlist",
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPlaylistMenu = false
                                showDeleteDialog = true
                            }
                            .padding(vertical = 10.dp),
                    )
                }
            },
        )
    }

    if (showRenameDialog && playlist != null) {
        var newName by remember { mutableStateOf(playlist.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            container.libraryStore.renamePlaylist(playlist.id, newName.trim())
                        }
                        showRenameDialog = false
                    },
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            },
            title = { Text("Rename playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                )
            },
        )
    }

    if (showDeleteDialog && playlist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { container.libraryStore.deletePlaylist(playlist.id) }
                    showDeleteDialog = false
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
            title = { Text("Delete \"${playlist.name}\"?") },
            text = { Text("The playlist will be removed. Your songs stay in the library.") },
        )
    }
}

// ---------------------------------------------------------------- shared

/** Back button + content body shared by all detail screens. */
@Composable
private fun DetailScaffold(onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Box(modifier = Modifier.weight(1f)) { content() }
    }
}

/** Big artwork header with title/subtitle/caption and action pill row. */
@Composable
private fun HeaderContent(
    title: String,
    subtitle: String,
    caption: String,
    artUri: String?,
    showPlaylistMenu: Boolean = false,
    onPlaylistMenu: (() -> Unit)? = null,
    actions: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(
            artUri = artUri,
            size = 130.dp,
            shape = RoundedCornerShape(14.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showPlaylistMenu) {
            IconButton(onClick = { onPlaylistMenu?.invoke() }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Playlist options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        actions()
    }
}
