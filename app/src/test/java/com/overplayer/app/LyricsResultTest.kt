package com.overplayer.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsResultTest {
    @Test
    fun parsesLrcTimestampsAndMultipleTagsOnOneLine() {
        val lyrics = LyricsResult(
            track = "Track",
            artist = "Artist",
            plainLyrics = "First line\nSecond line",
            syncedLyrics = "[00:01.25][00:02.50]First line\n[01:03.5]Second line"
        )
        val lines = lyrics.lines()
        assertEquals(3, lines.size)
        assertEquals(1250L, lines[0].timeMs)
        assertEquals(2500L, lines[1].timeMs)
        assertEquals(63500L, lines[2].timeMs)
        assertEquals("First line", lines[0].text)
    }

    @Test
    fun parsesThreeDigitMillisecondsAndIgnoresMetadataLines() {
        val lyrics = LyricsResult(
            track = "Track",
            artist = "Artist",
            plainLyrics = "Line one\nLine two",
            syncedLyrics = "[ar:Artist]\n[00:01.125]Line one\n[00:02]Line two"
        )
        val lines = lyrics.lines()
        assertEquals(2, lines.size)
        assertEquals(1125L, lines[0].timeMs)
        assertEquals(2000L, lines[1].timeMs)
        assertEquals("Line one", lines[0].text)
    }


    @Test
    fun parsesEnhancedLrcWordTimestampsInOrder() {
        val lyrics = LyricsResult(
            track = "Track",
            artist = "Artist",
            plainLyrics = "One two three",
            syncedLyrics = "[00:01.00]One<00:01.40> two <00:01.80>three"
        )
        val line = lyrics.lines().single()
        assertEquals("One two three", line.text)
        assertEquals(3, line.words.size)
        assertEquals(1000L, line.words[0].timeMs)
        assertEquals("One", line.words[0].text)
        assertEquals(1400L, line.words[1].timeMs)
        assertEquals(" two ", line.words[1].text)
        assertEquals(1800L, line.words[2].timeMs)
        assertEquals("three", line.words[2].text)
    }


    @Test
    fun highlightsOnlyTheWordWhoseTimestampHasBeenReached() {
        val line = LyricsResult(
            track = "Track",
            artist = "Artist",
            plainLyrics = "One two three",
            syncedLyrics = "[00:01.00]One<00:01.40> two <00:01.80>three"
        ).lines().single()
        assertEquals(-1, line.activeWordIndex(999))
        assertEquals(0, line.activeWordIndex(1000))
        assertEquals(0, line.activeWordIndex(1399))
        assertEquals(1, line.activeWordIndex(1400))
        assertEquals(2, line.activeWordIndex(1800))
    }

    @Test
    fun doesNotInventWordTimestampsForOrdinaryLrc() {
        val lyrics = LyricsResult(
            track = "Track",
            artist = "Artist",
            plainLyrics = "A lyric line",
            syncedLyrics = "[00:10.00]A lyric line"
        )
        val line = lyrics.lines().single()
        assertEquals(10000L, line.timeMs)
        assertEquals("A lyric line", line.text)
        assertEquals(0, line.words.size)
    }

    @Test
    fun fallsBackToPlainTextWithoutInventingTimestamps() {
        val lyrics = LyricsResult("Track", "Artist", "One\nTwo", null)
        val lines = lyrics.lines()
        assertEquals(2, lines.size)
        assertNull(lines.first().timeMs)
        assertEquals("Two", lines.last().text)
    }
}
