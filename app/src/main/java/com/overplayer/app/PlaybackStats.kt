package com.overplayer.app

/** Pure, deterministic listening-statistics logic. */
object PlaybackStats {
    data class Snapshot(val counts: Map<Long, Int>, val recentIds: List<Long>)

    fun parseCounts(raw: String): Map<Long, Int> = raw.split(",").mapNotNull { entry ->
        val parts = entry.split(":")
        if (parts.size != 2) return@mapNotNull null
        val id = parts[0].toLongOrNull() ?: return@mapNotNull null
        val count = parts[1].toIntOrNull() ?: return@mapNotNull null
        if (id <= 0L || count <= 0) null else id to count
    }.toMap()

    fun parseRecentIds(raw: String): List<Long> = raw.split(",")
        .mapNotNull { it.toLongOrNull() }
        .filter { it > 0L }
        .distinct()
        .take(100)

    fun recordStart(counts: Map<Long, Int>, recentIds: List<Long>, id: Long): Snapshot {
        if (id <= 0L) return Snapshot(counts, recentIds)
        val nextCounts = counts.toMutableMap()
        val previous = (nextCounts[id] ?: 0).coerceAtLeast(0)
        nextCounts[id] = (previous.toLong() + 1L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val nextRecent = (listOf(id) + recentIds.filter { it > 0L && it != id }).distinct().take(100)
        return Snapshot(nextCounts, nextRecent)
    }

    fun serializeCounts(counts: Map<Long, Int>): String = counts.entries
        .filter { it.key > 0L && it.value > 0 }
        .sortedBy { it.key }
        .joinToString(",") { "${it.key}:${it.value}" }

    /** Higher play count first; ties are resolved by most recent play. */
    fun sortMostPlayed(ids: List<Long>, counts: Map<Long, Int>, recentIds: List<Long>): List<Long> {
        val recentRank = recentIds.withIndex().associate { it.value to it.index }
        return ids.sortedWith(compareByDescending<Long> { counts[it] ?: 0 }
            .thenBy { recentRank[it] ?: Int.MAX_VALUE })
    }
}


/** Prevents duplicate play-count increments across pause/resume and controller reattachment. */
class PlaybackStartGuard(initialCountedTrackId: String? = null) {
    private var lastCountedTrackId: String? = initialCountedTrackId

    fun shouldRecordStart(mediaId: String?, isPlaying: Boolean): Boolean {
        if (!isPlaying || mediaId.isNullOrBlank() || mediaId == lastCountedTrackId) return false
        lastCountedTrackId = mediaId
        return true
    }

    /** A player-reported media transition is a new listening turn, including repeat-one. */
    fun onMediaItemTransition() { lastCountedTrackId = null }

    /** A completed item can be deliberately replayed from its beginning later. */
    fun onPlaybackEnded() { lastCountedTrackId = null }
}
