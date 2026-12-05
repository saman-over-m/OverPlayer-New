package com.overplayer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackStatsTest {
    @Test fun parsesLegacyCountsAndRecentIds() {
        assertEquals(mapOf(7L to 3, 8L to 1), PlaybackStats.parseCounts("7:3,broken,8:1,0:9,9:-2"))
        assertEquals(listOf(8L, 7L), PlaybackStats.parseRecentIds("8,7,8,-1,0"))
    }

    @Test fun recordsOnlyTheStartedTrackAndMovesItToFront() {
        val result = PlaybackStats.recordStart(mapOf(4L to 2), listOf(9L, 4L), 4L)
        assertEquals(3, result.counts[4L])
        assertEquals(listOf(4L, 9L), result.recentIds)
    }

    @Test fun mostPlayedSortUsesRecentPlayAsTieBreaker() {
        assertEquals(listOf(3L, 2L, 1L), PlaybackStats.sortMostPlayed(
            listOf(1L, 2L, 3L), mapOf(1L to 2, 2L to 5, 3L to 5), listOf(3L, 2L, 1L)
        ))
    }

    @Test fun countSaturatesInsteadOfOverflowing() {
        val result = PlaybackStats.recordStart(mapOf(12L to Int.MAX_VALUE), emptyList(), 12L)
        assertEquals(Int.MAX_VALUE, result.counts[12L])
    }

    @Test fun recentHistoryIsUniqueAndNewestFirst() {
        val result = PlaybackStats.recordStart(emptyMap(), listOf(4L, 3L, 4L, -2L), 3L)
        assertEquals(listOf(3L, 4L), result.recentIds)
    }

    @Test fun playbackGuardIgnoresPauseResumeAndControllerReattach() {
        val guard = PlaybackStartGuard("55")
        assertEquals(false, guard.shouldRecordStart("55", true))
        assertEquals(false, guard.shouldRecordStart("56", false))
        guard.onMediaItemTransition()
        assertEquals(true, guard.shouldRecordStart("56", true))
        assertEquals(false, guard.shouldRecordStart("56", true))
    }

    @Test fun playbackGuardAllowsRepeatOneAndReplayAfterEnd() {
        val guard = PlaybackStartGuard()
        assertEquals(true, guard.shouldRecordStart("8", true))
        guard.onMediaItemTransition()
        assertEquals(true, guard.shouldRecordStart("8", true))
        guard.onPlaybackEnded()
        assertEquals(true, guard.shouldRecordStart("8", true))
    }

    @Test fun ignoresInvalidTrackIdsAndCapsRecentHistory() {
        assertEquals(0, PlaybackStats.recordStart(emptyMap(), emptyList(), 0L).counts.size)
        val old = (1L..120L).toList()
        assertEquals(100, PlaybackStats.recordStart(emptyMap(), old, 121L).recentIds.size)
    }
}
