package com.prism.music.data.lyrics

import com.prism.music.data.model.LyricLine
import com.prism.music.data.model.Lyrics

/**
 * Parser for .lrc synced-lyrics files.
 *
 * Supports:
 *  - multiple timestamps per line            [00:12.00][00:45.30] text
 *  - fractional parts of 2 or 3 digits       [01:23.45] / [01:23.456]
 *  - a global offset tag                     [offset:+500] (shifts all times)
 */
object LrcParser {

    private val timeTagRegex = Regex("""\[(\d{1,2}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val offsetTagRegex = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)

    /**
     * Parses [raw] .lrc text. Returns null when the text contains no usable
     * timestamped lines (i.e. it is not a synced-lyrics file).
     */
    fun parse(raw: String): Lyrics? {
        val offsetMatch = offsetTagRegex.find(raw)
        val offsetMs = offsetMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        val lines = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val tags = timeTagRegex.findAll(line).toList()
            if (tags.isEmpty()) return@forEach
            val text = line.replace(timeTagRegex, "").trim()
            if (text.isEmpty()) return@forEach
            tags.forEach { tag ->
                val minutes = tag.groupValues[1].toLong()
                val seconds = tag.groupValues[2].toLong()
                val fraction = tag.groupValues[3]
                val fractionMs = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100L
                    2 -> fraction.toLong() * 10L
                    else -> fraction.take(3).toLong()
                }
                val timeMs = minutes * 60_000L + seconds * 1_000L + fractionMs
                lines += LyricLine(timeMs = timeMs - offsetMs, text = text)
            }
        }
        if (lines.isEmpty()) return null
        return Lyrics(lines = lines.sortedBy { it.timeMs }, synced = true)
    }

    /** Parses unsynced lyrics (plain text, one line per row). */
    fun parseUnsynced(raw: String): Lyrics {
        val lines = raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { LyricLine(timeMs = 0L, text = it) }
            .toList()
        return Lyrics(lines = lines, synced = false)
    }

    /** Index of the lyric line that should be highlighted at [positionMs], or -1. */
    fun activeLineIndex(lyrics: Lyrics, positionMs: Long): Int {
        var index = -1
        lyrics.lines.forEachIndexed { i, line ->
            if (line.timeMs <= positionMs) index = i else return@forEachIndexed
        }
        return index
    }
}
