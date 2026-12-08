package com.prism.music.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.prism.music.data.model.Playlist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore(name = "prism_store")

/** User preferences (sort orders, adaptive accent, resume-on-launch). */
data class Settings(
    val adaptiveAccent: Boolean = true,
    val resumeOnLaunch: Boolean = true,
    val songSort: SongSort = SongSort.TITLE,
    val albumSort: AlbumSort = AlbumSort.ARTIST,
)

enum class SongSort(val label: String) {
    TITLE("Title"), ARTIST("Artist"), ALBUM("Album"), RECENT("Recently added"), DURATION("Duration")
}

enum class AlbumSort(val label: String) {
    TITLE("Title"), ARTIST("Artist"), YEAR("Year"), RECENT("Recently added")
}

class SettingsStore(private val context: Context) {

    private val keyAdaptive = booleanPreferencesKey("adaptive_accent")
    private val keyResume = booleanPreferencesKey("resume_on_launch")
    private val keySongSort = stringPreferencesKey("song_sort")
    private val keyAlbumSort = stringPreferencesKey("album_sort")

    private val _settings = MutableStateFlow(Settings())
    val settings: MutableStateFlow<Settings> = _settings

    private val loaded = MutableStateFlow(false)

    init {
        // Hydrate the in-memory snapshot once, synchronously enough for first frame.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            context.dataStore.data.collect { prefs ->
                if (loaded.value) return@collect
                _settings.value = Settings(
                    adaptiveAccent = prefs[keyAdaptive] ?: true,
                    resumeOnLaunch = prefs[keyResume] ?: true,
                    songSort = prefs[keySongSort]?.let { runCatching { SongSort.valueOf(it) }.getOrNull() }
                        ?: SongSort.TITLE,
                    albumSort = prefs[keyAlbumSort]?.let { runCatching { AlbumSort.valueOf(it) }.getOrNull() }
                        ?: AlbumSort.ARTIST,
                )
                loaded.value = true
            }
        }
    }

    suspend fun setAdaptiveAccent(value: Boolean) {
        _settings.value = _settings.value.copy(adaptiveAccent = value)
        context.dataStore.edit { it[keyAdaptive] = value }
    }

    suspend fun setResumeOnLaunch(value: Boolean) {
        _settings.value = _settings.value.copy(resumeOnLaunch = value)
        context.dataStore.edit { it[keyResume] = value }
    }

    suspend fun setSongSort(value: SongSort) {
        _settings.value = _settings.value.copy(songSort = value)
        context.dataStore.edit { it[keySongSort] = value.name }
    }

    suspend fun setAlbumSort(value: AlbumSort) {
        _settings.value = _settings.value.copy(albumSort = value)
        context.dataStore.edit { it[keyAlbumSort] = value.name }
    }
}

/** Persisted "user library" state: favorites, playlists, play stats, last queue. */
data class LastQueue(
    val songIds: List<Long>,
    val index: Int,
    val positionMs: Long,
)

class LibraryStore(private val context: Context) {

    private val keyFavorites = stringPreferencesKey("favorites")
    private val keyPlaylists = stringPreferencesKey("playlists")
    private val keyRecent = stringPreferencesKey("recently_played")
    private val keyCounts = stringPreferencesKey("play_counts")
    private val keyLastQueue = stringPreferencesKey("last_queue")

    private val mutex = Mutex()

    val favorites = MutableStateFlow<Set<Long>>(emptySet())
    val playlists = MutableStateFlow<List<Playlist>>(emptyList())
    /** [songId, playedAtMs] pairs, most recent first. */
    val recentlyPlayed = MutableStateFlow<List<Pair<Long, Long>>>(emptyList())
    val playCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val lastQueue = MutableStateFlow<LastQueue?>(null)

    private val loaded = MutableStateFlow(false)

    init {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            context.dataStore.data.collect { prefs ->
                if (loaded.value) return@collect
                favorites.value = prefs[keyFavorites]
                    ?.fromJsonArray()?.toSet() ?: emptySet()
                playlists.value = prefs[keyPlaylists]?.toPlaylists() ?: emptyList()
                recentlyPlayed.value = prefs[keyRecent]?.toRecent() ?: emptyList()
                playCounts.value = prefs[keyCounts]?.toCounts() ?: emptyMap()
                lastQueue.value = prefs[keyLastQueue]?.toLastQueue()
                loaded.value = true
            }
        }
    }

    suspend fun toggleFavorite(songId: Long) {
        val next = favorites.value.toMutableSet().apply {
            if (!add(songId)) remove(songId)
        }
        favorites.value = next
        mutex.withLock<Unit> { persist(keyFavorites, json = { JSONArray(next.toList() as Collection<*>) }) }
    }

    suspend fun createPlaylist(name: String, songIds: List<Long> = emptyList()): Playlist {
        val playlist = Playlist(
            id = System.currentTimeMillis(),
            name = name.ifBlank { "Playlist" },
            songIds = songIds,
            createdAt = System.currentTimeMillis(),
        )
        playlists.value = playlists.value + playlist
        persistPlaylists()
        return playlist
    }

    suspend fun renamePlaylist(id: Long, name: String) {
        playlists.value = playlists.value.map {
            if (it.id == id) it.copy(name = name) else it
        }
        persistPlaylists()
    }

    suspend fun deletePlaylist(id: Long) {
        playlists.value = playlists.value.filterNot { it.id == id }
        persistPlaylists()
    }

    suspend fun addToPlaylist(id: Long, songId: Long) {
        playlists.value = playlists.value.map {
            if (it.id == id && songId !in it.songIds) it.copy(songIds = it.songIds + songId) else it
        }
        persistPlaylists()
    }

    suspend fun removeFromPlaylist(id: Long, songId: Long) {
        playlists.value = playlists.value.map {
            if (it.id == id) it.copy(songIds = it.songIds - songId) else it
        }
        persistPlaylists()
    }

    suspend fun recordPlayed(songId: Long) {
        val now = System.currentTimeMillis()
        recentlyPlayed.value = listOf(songId to now) +
            recentlyPlayed.value.filterNot { it.first == songId }
        playCounts.value = playCounts.value.toMutableMap().apply {
            this[songId] = (this[songId] ?: 0) + 1
        }
        mutex.withLock<Unit> {
            persist(keyRecent, json = {
                JSONArray().apply {
                    recentlyPlayed.value.take(50).forEach { (id, ts) ->
                        put(JSONObject().put("id", id).put("ts", ts))
                    }
                }
            })
            persist(keyCounts, json = {
                JSONObject().apply {
                    playCounts.value.forEach { (id, n) -> put(id.toString(), n) }
                }
            })
        }
    }

    suspend fun saveLastQueue(queue: LastQueue) {
        lastQueue.value = queue
        mutex.withLock<Unit> {
            persist(keyLastQueue, json = {
                JSONObject()
                    .put("ids", JSONArray(queue.songIds as Collection<*>))
                    .put("index", queue.index)
                    .put("position", queue.positionMs)
            })
        }
    }

    private suspend fun persistPlaylists() {
        mutex.withLock<Unit> {
            persist(keyPlaylists, json = {
                JSONArray().apply {
                    playlists.value.forEach { p ->
                        put(
                            JSONObject()
                                .put("id", p.id)
                                .put("name", p.name)
                                .put("createdAt", p.createdAt)
                                .put("songIds", JSONArray(p.songIds as Collection<*>))
                        )
                    }
                }
            })
        }
    }

    private suspend fun persist(key: androidx.datastore.preferences.core.Preferences.Key<String>, json: () -> Any) {
        val text = json().toString()
        context.dataStore.edit { it[key] = text }
    }

}

// ---- org.json helpers ----

private fun String.fromJsonArray(): List<Long> = runCatching {
    val arr = JSONArray(this)
    (0 until arr.length()).mapNotNull { arr.optLong(it, -1L).takeIf { v -> v >= 0 } }
}.getOrDefault(emptyList())

private fun String.toPlaylists(): List<Playlist> = runCatching {
    val arr = JSONArray(this)
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        Playlist(
            id = o.optLong("id"),
            name = o.optString("name", "Playlist"),
            createdAt = o.optLong("createdAt"),
            songIds = o.optJSONArray("songIds")?.let { a ->
                (0 until a.length()).map { a.optLong(it) }
            } ?: emptyList(),
        )
    }
}.getOrDefault(emptyList())

private fun String.toRecent(): List<Pair<Long, Long>> = runCatching {
    val arr = JSONArray(this)
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        o.optLong("id") to o.optLong("ts")
    }
}.getOrDefault(emptyList())

private fun String.toCounts(): Map<Long, Int> = runCatching {
    val o = JSONObject(this)
    o.keys().asSequence().mapNotNull { k ->
        k.toLongOrNull()?.let { it to o.optInt(k) }
    }.toMap()
}.getOrDefault(emptyMap())

private fun String.toLastQueue(): LastQueue? = runCatching {
    val o = JSONObject(this)
    val ids = o.optJSONArray("ids")?.let { a -> (0 until a.length()).map { a.optLong(it) } } ?: return null
    LastQueue(
        songIds = ids,
        index = o.optInt("index", 0),
        positionMs = o.optLong("position", 0L),
    )
}.getOrNull()
