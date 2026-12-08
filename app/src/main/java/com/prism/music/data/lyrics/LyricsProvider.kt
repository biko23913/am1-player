package com.prism.music.data.lyrics

import android.content.Context
import com.prism.music.data.model.Lyrics
import com.prism.music.data.model.Song
import java.io.File

/**
 * Resolves lyrics for a song from .lrc (synced) or .txt (plain) files.
 *
 * Lookup order:
 *  1. A sibling file next to the audio file:  Artist - Song.lrc
 *  2. A "Lyrics" folder next to the audio file
 *  3. The app-private folder Android/data/com.prism.music/files/Lyrics/
 *     (always writable by the user via a file manager — useful on Android 11+
 *      where shared-storage path access is restricted)
 */
class LyricsProvider(private val context: Context) {

    suspend fun load(song: Song): Lyrics? {
        val baseName = song.path.substringAfterLast('/')
            .substringBeforeLast('.', "")

        val candidates = mutableListOf<File>()
        val parent = File(song.path).parentFile
        if (parent != null && parent.exists()) {
            candidates += File(parent, "$baseName.lrc")
            candidates += File(parent, "$baseName.txt")
            File(parent, "Lyrics").takeIf { it.isDirectory }?.let { dir ->
                dir.listFiles { f -> f.nameWithoutExtension.equals(baseName, true) }
                    ?.forEach { candidates += it }
            }
        }
        context.getExternalFilesDir(null)?.let { root ->
            File(root, "Lyrics").takeIf { it.isDirectory }?.let { dir ->
                dir.listFiles { f -> f.nameWithoutExtension.equals(baseName, true) }
                    ?.forEach { candidates += it }
            }
        }

        for (file in candidates.distinctBy { it.absolutePath }) {
            if (!file.isFile || !file.canRead()) continue
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: continue
            LrcParser.parse(raw)?.let { return it }
            if (file.extension.equals("txt", true) && raw.isNotBlank()) {
                return LrcParser.parseUnsynced(raw)
            }
        }
        return null
    }
}
