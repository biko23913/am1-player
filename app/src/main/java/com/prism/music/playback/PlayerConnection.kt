package com.prism.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.prism.music.data.LibraryStore
import com.prism.music.data.LastQueue
import com.prism.music.data.MusicRepository
import com.prism.music.data.SettingsStore
import com.prism.music.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * App-side handle on the playback [MediaController]. Exposes queue and
 * playback state as Compose-friendly [StateFlow]s.
 */
class PlayerConnection(
    private val context: Context,
    private val repository: MusicRepository,
    private val libraryStore: LibraryStore,
    private val settingsStore: SettingsStore,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val songById = ConcurrentHashMap<String, Song>()
    private var errorCount = 0
    private var restored = AtomicBoolean(false)

    private val controllerFuture = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, PlaybackService::class.java)),
    ).buildAsync()

    private val _controller = MutableStateFlow<MediaController?>(null)
    val controller: StateFlow<MediaController?> = _controller.asStateFlow()

    val isPlaying = MutableStateFlow(false)
    val currentSong = MutableStateFlow<Song?>(null)
    val queue = MutableStateFlow<List<Song>>(emptyList())
    val currentIndex = MutableStateFlow(-1)
    val positionMs = MutableStateFlow(0L)
    val durationMs = MutableStateFlow(0L)
    val shuffleEnabled = MutableStateFlow(false)
    val repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val playingFrom = MutableStateFlow("")

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            refresh(player)
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                positionMs.value = player.currentPosition.coerceAtLeast(0L)
                errorCount = 0
                currentSong.value?.let { song ->
                    scope.launch { libraryStore.recordPlayed(song.id) }
                }
            }
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !player.isPlaying) {
                scope.launch { saveState() }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Broken file in the queue — skip past it instead of stalling.
            if (errorCount < 5 && (_controller.value?.mediaItemCount ?: 0) > 1) {
                errorCount++
                seekNext()
            }
        }
    }

    init {
        controllerFuture.addListener({
            scope.launch(Dispatchers.Main) {
                runCatching { controllerFuture.get() }.onSuccess { c ->
                    _controller.value = c
                    c.addListener(listener)
                    refresh(c)
                }
            }
        }, Executor { it.run() })

        scope.launch(Dispatchers.Main) {
            while (true) {
                _controller.value?.let { c ->
                    if (c.isPlaying) {
                        positionMs.value = c.currentPosition.coerceAtLeast(0L)
                        durationMs.value = c.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
                    }
                }
                delay(300L)
            }
        }
    }

    private fun refresh(player: Player) {
        isPlaying.value = player.isPlaying
        shuffleEnabled.value = player.shuffleModeEnabled
        repeatMode.value = player.repeatMode
        durationMs.value = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
        currentIndex.value = player.currentMediaItemIndex
        positionMs.value = player.currentPosition.coerceAtLeast(0L)
        val id = player.currentMediaItem?.mediaId
        currentSong.value = id?.let { songById[it] }
        val list = ArrayList<Song>(player.mediaItemCount)
        for (i in 0 until player.mediaItemCount) {
            val item = player.getMediaItemAt(i)
            list += songById[item.mediaId] ?: songFromMetadata(item)
        }
        queue.value = list
    }

    // ---------------------------------------------------------------- queue

    fun playSongs(songs: List<Song>, startIndex: Int = 0, from: String) {
        val controller = _controller.value ?: return
        val trimmed = songs.ifEmpty { return }
        trimmed.forEach { songById[it.id.toString()] = it }
        playingFrom.value = from
        controller.setMediaItems(
            trimmed.map { mediaItem(it) },
            startIndex.coerceIn(0, trimmed.lastIndex),
            0L,
        )
        controller.prepare()
        controller.play()
    }

    fun shuffleAndPlay(songs: List<Song>, from: String) {
        val controller = _controller.value ?: return
        if (songs.isEmpty()) return
        controller.shuffleModeEnabled = true
        playSongs(songs, startIndex = (0 until songs.size).random(), from = from)
    }

    fun playNext(song: Song) {
        val controller = _controller.value ?: return
        songById[song.id.toString()] = song
        controller.addMediaItem(controller.currentMediaItemIndex + 1, mediaItem(song))
    }

    fun addToQueue(song: Song) {
        val controller = _controller.value ?: return
        songById[song.id.toString()] = song
        controller.addMediaItem(mediaItem(song))
    }

    fun removeFromQueue(index: Int) {
        _controller.value?.removeMediaItem(index)
    }

    // ------------------------------------------------------------ transport

    fun togglePlayPause() {
        val controller = _controller.value ?: return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun seekNext() {
        _controller.value?.seekToNextMediaItem()
    }

    fun seekPrevious() {
        val controller = _controller.value ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
    }

    fun seekTo(index: Int) {
        _controller.value?.seekTo(index, 0L)
    }

    fun seekToPosition(positionMs: Long) {
        _controller.value?.seekTo(positionMs)
    }

    fun toggleShuffle() {
        val controller = _controller.value ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val controller = _controller.value ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setVolume(value: Float) {
        _controller.value?.volume = value.coerceIn(0f, 1f)
    }

    // ------------------------------------------------------------- persistence

    suspend fun tryRestore() {
        if (!restored.compareAndSet(false, true)) return
        if (!settingsStore.settings.value.resumeOnLaunch) return
        val saved = libraryStore.lastQueue.value ?: return
        val songs = saved.songIds.mapNotNull { repository.songById(it) }
        if (songs.isEmpty()) return
        val controller = _controller.value ?: return
        songs.forEach { songById[it.id.toString()] = it }
        playingFrom.value = "Library"
        controller.setMediaItems(
            songs.map { mediaItem(it) },
            saved.index.coerceIn(0, songs.lastIndex),
            saved.positionMs.coerceIn(0L, (songs.getOrNull(saved.index)?.durationMs ?: 0L)),
        )
        controller.prepare()
        refresh(controller)
    }

    private suspend fun saveState() {
        val controller = _controller.value ?: return
        if (controller.mediaItemCount == 0) return
        val ids = (0 until controller.mediaItemCount)
            .mapNotNull { controller.getMediaItemAt(it).mediaId.toLongOrNull() }
        libraryStore.saveLastQueue(
            LastQueue(
                songIds = ids,
                index = controller.currentMediaItemIndex,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
            )
        )
    }

    // ------------------------------------------------------------------ helpers

    private fun mediaItem(song: Song): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(Uri.fromFile(File(song.path)))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(song.artUri?.let { Uri.parse(it) })
                    .build()
            )
            .build()

    private fun songFromMetadata(item: MediaItem): Song {
        val meta = item.mediaMetadata
        return Song(
            id = item.mediaId.toLongOrNull() ?: -1L,
            title = meta.title?.toString() ?: "Unknown Title",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            artistId = -1L,
            album = meta.albumTitle?.toString() ?: "",
            albumId = -1L,
            durationMs = 0L,
            path = "",
            year = 0,
            track = 0,
            dateAddedMs = 0L,
        )
    }
}
