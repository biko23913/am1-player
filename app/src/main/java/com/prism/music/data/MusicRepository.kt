package com.prism.music.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.prism.music.data.model.Album
import com.prism.music.data.model.Artist
import com.prism.music.data.model.Library
import com.prism.music.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Scans the device music library through MediaStore and exposes it as a
 * [StateFlow]. All grouping (albums / artists) happens in memory, so no
 * database is required and rescans are cheap.
 */
class MusicRepository(private val context: Context) {

    private val _library = MutableStateFlow(Library())
    val library: StateFlow<Library> = _library.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    fun hasAudioPermission(): Boolean =
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    suspend fun rescan() = scan()

    suspend fun scan(): Library = withContext(Dispatchers.IO) {
        if (!hasAudioPermission()) return@withContext _library.value

        _scanning.value = true
        try {
            val songs = querySongs()
            val albums = songs.groupBy { it.albumId }
                .mapNotNull { (albumId, tracks) ->
                    val first = tracks.firstOrNull() ?: return@mapNotNull null
                    Album(
                        id = albumId,
                        title = first.album.ifBlank { "Unknown Album" },
                        artist = first.artist.ifBlank { "Unknown Artist" },
                        artistId = first.artistId,
                        year = tracks.map { it.year }.filter { it > 0 }.maxOrNull() ?: 0,
                        songCount = tracks.size,
                        totalDurationMs = tracks.sumOf { it.durationMs },
                        artUri = first.artUri,
                        songs = tracks.sortedBy { it.track },
                    )
                }
            val artists = songs.groupBy { it.artistId }
                .mapNotNull { (artistId, tracks) ->
                    val first = tracks.firstOrNull() ?: return@mapNotNull null
                    Artist(
                        id = artistId,
                        name = first.artist.ifBlank { "Unknown Artist" },
                        albumCount = tracks.map { it.albumId }.distinct().size,
                        songCount = tracks.size,
                    )
                }
                .sortedBy { it.name }
            _library.value = Library(
                songs = songs,
                albums = albums,
                artists = artists,
                updatedAt = System.currentTimeMillis(),
            )
        } finally {
            _scanning.value = false
        }
        _library.value
    }

    private fun querySongs(): List<Song> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DATE_ADDED,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= 30000"
        val result = mutableListOf<Song>()
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                null,
            )?.use { cursor ->
                val idxId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val idxTitle = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val idxArtist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val idxArtistId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
                val idxAlbum = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val idxAlbumId = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val idxDuration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val idxPath = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val idxYear = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val idxTrack = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val idxAdded = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val path = cursor.getString(idxPath) ?: continue
                    result += Song(
                        id = cursor.getLong(idxId),
                        title = cursor.getString(idxTitle) ?: "Unknown Title",
                        artist = cursor.getString(idxArtist) ?: "Unknown Artist",
                        artistId = cursor.getLong(idxArtistId),
                        album = cursor.getString(idxAlbum) ?: "Unknown Album",
                        albumId = cursor.getLong(idxAlbumId),
                        durationMs = cursor.getLong(idxDuration),
                        path = path,
                        year = cursor.getInt(idxYear),
                        track = cursor.getInt(idxTrack) % 1000, // strip disc number
                        dateAddedMs = cursor.getLong(idxAdded) * 1000L,
                    )
                }
            }
        }
        return result.sortedBy { it.title.lowercase() }
    }

    fun songById(id: Long): Song? = _library.value.songs.firstOrNull { it.id == id }

    fun albumArtUri(albumId: Long): Uri? =
        if (albumId > 0) ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"), albumId
        ) else null
}
