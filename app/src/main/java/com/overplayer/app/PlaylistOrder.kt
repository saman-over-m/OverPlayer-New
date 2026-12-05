package com.overplayer.app

/** Pure playlist operations so ordering and duplicate handling can be unit-tested. */
object PlaylistOrder {
    fun normalize(ids: List<Long>): List<Long> = ids.filter { it > 0L }.distinct()

    fun append(existing: List<Long>, additions: List<Long>): List<Long> =
        normalize(existing + additions)

    fun remove(existing: List<Long>, id: Long): List<Long> = existing.filterNot { it == id }

    fun move(existing: List<Long>, fromIndex: Int, toIndex: Int): List<Long> {
        if (fromIndex !in existing.indices || toIndex !in existing.indices || fromIndex == toIndex) return existing
        return existing.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
    }
}
