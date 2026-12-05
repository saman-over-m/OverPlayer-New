package com.overplayer.app

data class LyricWord(val timeMs: Long, val text: String)
data class LyricLine(val timeMs: Long?, val text: String, val words: List<LyricWord> = emptyList()) {
    /** Returns -1 before the first timed word; never guesses timing for ordinary LRC. */
    fun activeWordIndex(positionMs: Long): Int = words.indexOfLast { it.timeMs <= positionMs }
}

data class LyricsResult(
    val track: String,
    val artist: String,
    val plainLyrics: String,
    val syncedLyrics: String?,
    val source: String = "LRCLIB",
    val cached: Boolean = false
) {
    fun lines(): List<LyricLine> {
        val synced = syncedLyrics
        if (!synced.isNullOrBlank()) {
            val lineTag = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
            val wordTag = Regex("<(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?>")
            val parsed = synced.lineSequence().flatMap { rawLine ->
                val lineMatches = lineTag.findAll(rawLine).toList()
                if (lineMatches.isEmpty()) {
                    emptySequence()
                } else {
                    val firstTagEnd = lineMatches.last().range.last + 1
                    val lyricBody = rawLine.substring(firstTagEnd)
                    val wordMatches = wordTag.findAll(lyricBody).toList()
                    val plainText = wordTag.replace(lyricBody, "").trim()
                    lineMatches.asSequence().map { tag ->
                        val time = parseTime(tag.groupValues)
                        val words = if (wordMatches.isEmpty()) emptyList() else buildList {
                            var cursor = 0
                            var currentWordTime = time
                            wordMatches.forEach { match ->
                                val segment = lyricBody.substring(cursor, match.range.first)
                                if (segment.isNotEmpty()) add(LyricWord(currentWordTime, segment))
                                currentWordTime = parseTime(match.groupValues)
                                cursor = match.range.last + 1
                            }
                            val tail = lyricBody.substring(cursor)
                            if (tail.isNotEmpty()) add(LyricWord(currentWordTime, tail))
                        }
                        LyricLine(time, plainText, words)
                    }
                }
            }.toList().sortedBy { it.timeMs }
            if (parsed.isNotEmpty()) return parsed
        }
        return plainLyrics.lines().map { LyricLine(null, it) }.filter { it.text.isNotBlank() }
    }

    private fun parseTime(groups: List<String>): Long {
        val minutes = groups.getOrNull(1)?.toLongOrNull() ?: 0L
        val seconds = groups.getOrNull(2)?.toLongOrNull() ?: 0L
        val fraction = groups.getOrNull(3).orEmpty()
        val millis = when (fraction.length) {
            1 -> (fraction.toLongOrNull() ?: 0L) * 100L
            2 -> (fraction.toLongOrNull() ?: 0L) * 10L
            else -> fraction.take(3).toLongOrNull() ?: 0L
        }
        return (minutes * 60L + seconds) * 1000L + millis
    }
}
