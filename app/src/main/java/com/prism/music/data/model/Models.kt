package com.prism.music.data.model

/** A single track in the on-device library, sourced from MediaStore. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val path: String,
    val year: Int,
    val track: Int,
    val dateAddedMs: Long,
) {
    /** content:// URI of the album artwork for this song's album (null when unknown). */
    val artUri: String? =
        if (albumId > 0) "content://media/external/audio/albumart/$albumId" else null
}

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val year: Int,
    val songCount: Int,
    val totalDurationMs: Long,
    val artUri: String?,
    val songs: List<Song>,
)

data class Artist(
    val id: Long,
    val name: String,
    val albumCount: Int,
    val songCount: Int,
)

data class Playlist(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
    val createdAt: Long,
)

/** One line of lyrics, timestamped when the source was synced (.lrc). */
data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
)

/** Snapshot of the whole on-device library, rebuilt after every MediaStore scan. */
data class Library(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val updatedAt: Long = 0L,
) {
    val isLoaded: Boolean get() = updatedAt > 0L

    fun albumById(id: Long): Album? = albums.firstOrNull { it.id == id }
    fun artistById(id: Long): Artist? = artists.firstOrNull { it.id == id }

    fun songsOfAlbum(albumId: Long): List<Song> =
        songs.filter { it.albumId == albumId }.sortedBy { it.track }

    fun songsOfArtist(artistId: Long): List<Song> =
        songs.filter { it.artistId == artistId }.sortedBy { it.track }

    fun albumsOfArtist(artistId: Long): List<Album> =
        albums.filter { it.artistId == artistId }
}
