package com.prism.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.prism.music.AppContainer
import com.prism.music.data.model.Song
import kotlinx.coroutines.launch
import com.prism.music.ui.navigation.Routes

/**
 * Shared controller for the song context sheet. Screens hold a
 * `var menuSong by remember { mutableStateOf<Song?>(null) }` and pass it here.
 */
@Composable
fun SongMenuHost(
    container: AppContainer,
    song: Song?,
    songs: List<Song>,
    index: Int,
    from: String,
    nav: (String) -> Unit,
    onDismiss: () -> Unit,
    removeFromPlaylist: (() -> Unit)? = null,
) {
    if (song == null) return
    val scope = rememberCoroutineScope()
    val favorites by container.libraryStore.favorites.collectAsState()
    val playlists by container.libraryStore.playlists.collectAsState()
    val connection = container.playerConnection

    SongMenuSheet(
        song = song,
        isFavorite = song.id in favorites,
        playlists = playlists,
        onDismiss = onDismiss,
        onPlay = { connection.playSongs(songs, index, from) },
        onPlayNext = { connection.playNext(song) },
        onAddToQueue = { connection.addToQueue(song) },
        onToggleFavorite = { scope.launch { container.libraryStore.toggleFavorite(song.id) } },
        onAddToPlaylist = { playlist ->
            scope.launch { container.libraryStore.addToPlaylist(playlist.id, song.id) }
        },
        onCreatePlaylist = { name ->
            scope.launch {
                val playlist = container.libraryStore.createPlaylist(name)
                container.libraryStore.addToPlaylist(playlist.id, song.id)
            }
        },
        onGoToAlbum = song.albumId.takeIf { it > 0 }?.let { { nav(Routes.album(it)) } },
        onGoToArtist = song.artistId.takeIf { it > 0 }?.let { { nav(Routes.artist(it)) } },
        removeFromPlaylist = removeFromPlaylist,
    )
}
