package com.prism.music.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.prism.music.AppContainer
import com.prism.music.data.model.Song
import com.prism.music.ui.components.AlbumCard
import com.prism.music.ui.components.ArtistRow
import com.prism.music.ui.components.EmptyState
import com.prism.music.ui.components.SongMenuHost
import com.prism.music.ui.components.SongRow
import com.prism.music.ui.components.SectionHeader
import com.prism.music.ui.navigation.Routes

/** Search tab with live filtering across songs, albums and artists. */
@Composable
fun SearchScreen(container: AppContainer, nav: (String) -> Unit) {
    val library by container.musicRepository.library.collectAsState()
    val connection = container.playerConnection
    val currentSong by connection.currentSong.collectAsState()

    var query by remember { mutableStateOf("") }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var menuIndex by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    val q = query.trim().lowercase()
    val matchedSongs = remember(library.songs, q) {
        if (q.isEmpty()) emptyList() else library.songs.filter { song ->
            song.title.lowercase().contains(q) ||
                song.artist.lowercase().contains(q) ||
                song.album.lowercase().contains(q)
        }
    }
    val matchedAlbums = remember(library.albums, q) {
        if (q.isEmpty()) emptyList() else library.albums.filter { album ->
            album.title.lowercase().contains(q) || album.artist.lowercase().contains(q)
        }
    }
    val matchedArtists = remember(library.artists, q) {
        if (q.isEmpty()) emptyList() else library.artists.filter { it.name.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 170.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(text = "Search", style = MaterialTheme.typography.displayLarge)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Artists, songs, albums") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillParentMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
            LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
        }

        if (q.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Search your library",
                    message = "Find songs, albums and artists stored on this device.",
                )
            }
        } else {
            if (matchedSongs.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.MusicNote,
                        title = "No results",
                        message = "Nothing matched \"$query\" in your library.",
                    )
                }
            } else {
                if (matchedAlbums.isNotEmpty()) {
                    item { SectionHeader("Albums") }
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            matchedAlbums.take(6).forEach { album ->
                                Column(modifier = Modifier.width(120.dp)) {
                                    AlbumCard(
                                        album = album,
                                        onClick = { nav(Routes.album(album.id)) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (matchedArtists.isNotEmpty()) {
                    item { SectionHeader("Artists") }
                    items(matchedArtists.size, key = { "a" + matchedArtists[it].id }) { i ->
                        val artist = matchedArtists[i]
                        ArtistRow(
                            artist = artist,
                            onClick = { nav(Routes.artist(artist.id)) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                if (matchedSongs.isNotEmpty()) {
                    item { SectionHeader("Songs") }
                    items(matchedSongs.size, key = { "s" + matchedSongs[it].id }) { i ->
                        val song = matchedSongs[i]
                        SongRow(
                            song = song,
                            isPlaying = currentSong?.id == song.id,
                            onClick = { connection.playSongs(matchedSongs, i, "Search") },
                            onMenu = {
                                menuSong = song
                                menuIndex = i
                            },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
            }
        }
    }

    SongMenuHost(
        container = container,
        song = menuSong,
        songs = if (menuSong != null && matchedSongs.contains(menuSong)) matchedSongs else listOfNotNull(menuSong),
        index = if (matchedSongs.contains(menuSong)) menuIndex else 0,
        from = "Search",
        nav = nav,
        onDismiss = { menuSong = null },
    )
}
