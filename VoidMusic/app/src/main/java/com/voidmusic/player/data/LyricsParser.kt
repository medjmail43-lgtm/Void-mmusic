package com.voidmusic.player.data

import com.voidmusic.player.domain.model.LyricLine
import com.voidmusic.player.domain.model.SongLyrics

object LyricsParser {

    private val lrcLineRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    fun parse(rawText: String, source: String): SongLyrics? {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return null

        val rawLines = cleaned.lines()
        val syncedLines = mutableListOf<LyricLine>()

        for (line in rawLines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val matches = lrcLineRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val lyricText = trimmed.replace(Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]"""), "").trim()
                if (lyricText.isNotEmpty()) {
                    for (match in matches) {
                        val min = match.groupValues[1].toLongOrNull() ?: 0L
                        val sec = match.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = match.groupValues[3]
                        val ms = when (fracStr.length) {
                            0 -> 0L
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            else -> (fracStr.take(3).toLongOrNull() ?: 0L)
                        }
                        val timestampMs = min * 60_000L + sec * 1_000L + ms
                        syncedLines.add(LyricLine(timestampMs = timestampMs, text = lyricText))
                    }
                }
            }
        }

        if (syncedLines.isNotEmpty()) {
            return SongLyrics(
                isSynced = true,
                lines = syncedLines.sortedBy { it.timestampMs ?: 0L },
                source = source
            )
        }

        val plainLines = rawLines
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[ar:") && !it.startsWith("[ti:") && !it.startsWith("[al:") }
            .map { LyricLine(timestampMs = null, text = it) }

        if (plainLines.isEmpty()) return null
        return SongLyrics(isSynced = false, lines = plainLines, source = source)
    }
}
