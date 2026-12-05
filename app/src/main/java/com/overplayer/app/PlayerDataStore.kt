package com.overplayer.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject


data class RecognitionRecord(
    val id: Long,
    val title: String,
    val details: String,
    val sharedText: String,
    val timestamp: Long
)

/** Small durable local store; no account or cloud service is required. */
class PlayerDataStore(context: Context) {
    private val prefs = context.getSharedPreferences("overplayer_library", Context.MODE_PRIVATE)
    // Import listening statistics from the earlier prototype preferences without losing them.
    private val legacyPrefs = context.getSharedPreferences("overplayer_preferences", Context.MODE_PRIVATE)

    fun playCounts(): Map<Long, Int> {
        val raw = if (prefs.contains("play_counts")) prefs.getString("play_counts", "")
            else legacyPrefs.getString("play_counts", "")
        return PlaybackStats.parseCounts(raw.orEmpty())
    }

    fun recentTrackIds(): List<Long> {
        val raw = if (prefs.contains("recent_ids")) prefs.getString("recent_ids", "")
            else legacyPrefs.getString("recent_ids", "")
        return PlaybackStats.parseRecentIds(raw.orEmpty())
    }

    fun lastCountedTrackId(): String? = prefs.getString("last_counted_track_id", null)

    fun setLastCountedTrackId(id: String?) {
        prefs.edit().putString("last_counted_track_id", id).apply()
    }

    /** Called only after the player reports actual playback, never when a track is merely queued. */
    fun recordPlaybackStart(id: Long, mediaId: String): PlaybackStats.Snapshot {
        if (id <= 0L) return PlaybackStats.Snapshot(playCounts(), recentTrackIds())
        val updated = PlaybackStats.recordStart(playCounts(), recentTrackIds(), id)
        // Persist the count and its de-duplication token in one editor transaction.
        prefs.edit()
            .putString("play_counts", PlaybackStats.serializeCounts(updated.counts))
            .putString("recent_ids", updated.recentIds.joinToString(","))
            .putString("last_counted_track_id", mediaId)
            .apply()
        return updated
    }

    fun favorites(): Set<Long> = prefs.getStringSet("favorites", emptySet())
        ?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()

    fun setFavorite(id: Long, favorite: Boolean) {
        val values = favorites().toMutableSet()
        if (favorite) values.add(id) else values.remove(id)
        prefs.edit().putStringSet("favorites", values.map { it.toString() }.toSet()).apply()
    }

    fun history(): List<Long> = prefs.getString("history", "[]")?.let { raw ->
        runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getLong(it) }
        }.getOrDefault(emptyList())
    } ?: emptyList()

    fun addHistory(id: Long) {
        val updated = (listOf(id) + history().filterNot { it == id }).take(100)
        prefs.edit().putString("history", JSONArray(updated).toString()).apply()
    }

    fun playlists(): Map<String, List<Long>> {
        val raw = prefs.getString("playlists", "{}") ?: "{}"
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = obj.optJSONArray(key) ?: JSONArray()
                    put(key, (0 until arr.length()).map { arr.getLong(it) })
                }
            }
        }.getOrDefault(emptyMap())
    }

    /** Saves a playlist while preserving the user's explicit song order. Duplicate IDs are removed. */
    fun savePlaylist(name: String, ids: List<Long>) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val all = playlists().toMutableMap()
        all[cleanName] = PlaylistOrder.normalize(ids)
        persistPlaylists(all)
    }

    fun addTracksToPlaylist(name: String, ids: List<Long>) {
        val existing = playlists()[name] ?: return
        savePlaylist(name, PlaylistOrder.append(existing, ids))
    }

    fun removeTrackFromPlaylist(name: String, trackId: Long) {
        val existing = playlists()[name] ?: return
        savePlaylist(name, PlaylistOrder.remove(existing, trackId))
    }

    /** Move a song one position; invalid moves leave the playlist unchanged. */
    fun moveTrackInPlaylist(name: String, fromIndex: Int, toIndex: Int) {
        val existing = playlists()[name] ?: return
        savePlaylist(name, PlaylistOrder.move(existing, fromIndex, toIndex))
    }

    /** Rename without overwriting an existing playlist. */
    fun renamePlaylist(oldName: String, newName: String): Boolean {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return false
        val all = playlists().toMutableMap()
        if (!all.containsKey(oldName) || (cleanName != oldName && all.containsKey(cleanName))) return false
        if (cleanName == oldName) return true
        val content = all.remove(oldName) ?: return false
        all[cleanName] = content
        persistPlaylists(all)
        return true
    }

    private fun persistPlaylists(all: Map<String, List<Long>>) {
        val obj = JSONObject()
        all.forEach { (key, values) -> obj.put(key, JSONArray(values)) }
        prefs.edit().putString("playlists", obj.toString()).apply()
    }

    fun deletePlaylist(name: String) {
        val all = playlists().toMutableMap().apply { remove(name) }
        persistPlaylists(all)
    }

    fun recognitionHistory(): List<RecognitionRecord> {
        val raw = prefs.getString("recognition_history", "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                RecognitionRecord(
                    id = item.optLong("id"),
                    title = item.optString("title", "Recognized track"),
                    details = item.optString("details", ""),
                    sharedText = item.optString("sharedText", ""),
                    timestamp = item.optLong("timestamp")
                )
            }.sortedByDescending { it.timestamp }
        }.getOrDefault(emptyList())
    }

    fun addRecognition(sharedText: String, subject: String? = null): RecognitionRecord {
        val cleaned = sharedText.trim()
        val lines = cleaned.lines().map { it.trim() }.filter { it.isNotBlank() }
        val title = subject?.trim()?.takeIf { it.isNotBlank() }
            ?: lines.firstOrNull { !it.startsWith("http", true) }
            ?: "Shared music recognition"
        val details = lines.dropWhile { it == title }.firstOrNull { !it.startsWith("http", true) } ?: "Shared from an external music-recognition app"
        val now = System.currentTimeMillis()
        val record = RecognitionRecord(now, title, details, cleaned, now)
        val updated = (listOf(record) + recognitionHistory()).take(200)
        val array = JSONArray()
        updated.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("details", item.details)
                put("sharedText", item.sharedText)
                put("timestamp", item.timestamp)
            })
        }
        prefs.edit().putString("recognition_history", array.toString()).apply()
        return record
    }

    fun clearRecognitionHistory() {
        prefs.edit().putString("recognition_history", "[]").apply()
    }

    fun getString(key: String, fallback: String) = prefs.getString(key, fallback) ?: fallback
    fun putString(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    fun getBoolean(key: String, fallback: Boolean = false) = prefs.getBoolean(key, fallback)
    fun putBoolean(key: String, value: Boolean) { prefs.edit().putBoolean(key, value).apply() }
}
