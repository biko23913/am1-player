package com.prism.music

import android.app.Application
import android.content.Context
import com.prism.music.data.LibraryStore
import com.prism.music.data.MusicRepository
import com.prism.music.data.SettingsStore
import com.prism.music.data.lyrics.LyricsProvider
import com.prism.music.playback.PlayerConnection

/** Simple manual dependency container — one instance per process. */
class AppContainer(val app: Context) {
    val settingsStore by lazy { SettingsStore(app) }
    val libraryStore by lazy { LibraryStore(app) }
    val musicRepository by lazy { MusicRepository(app) }
    val lyricsProvider by lazy { LyricsProvider(app) }
    val playerConnection by lazy {
        PlayerConnection(app, musicRepository, libraryStore, settingsStore)
    }
}

class PrismApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
