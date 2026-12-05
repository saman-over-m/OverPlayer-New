package com.overplayer.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistOrderTest {
    @Test fun normalizeRemovesInvalidAndDuplicateIdsWithoutReordering() {
        assertEquals(listOf(4L, 2L, 8L), PlaylistOrder.normalize(listOf(4, 0, 2, 4, -1, 8)))
    }

    @Test fun appendAddsOnlyNewTracksAndPreservesExistingOrder() {
        assertEquals(listOf(5L, 3L, 9L, 1L), PlaylistOrder.append(listOf(5, 3, 9), listOf(3, 1, 0)))
    }

    @Test fun removeOnlyRemovesFromPlaylistSequence() {
        assertEquals(listOf(7L, 2L), PlaylistOrder.remove(listOf(7, 4, 2), 4))
    }

    @Test fun moveChangesOnlyRequestedPosition() {
        assertEquals(listOf(2L, 3L, 1L), PlaylistOrder.move(listOf(1, 2, 3), 0, 2))
        assertEquals(listOf(3L, 1L, 2L), PlaylistOrder.move(listOf(1, 2, 3), 2, 0))
    }

    @Test fun invalidMoveLeavesOrderUntouched() {
        val original = listOf(1L, 2L, 3L)
        assertEquals(original, PlaylistOrder.move(original, -1, 1))
        assertEquals(original, PlaylistOrder.move(original, 0, 3))
    }
}
