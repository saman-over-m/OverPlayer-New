package com.overplayer.app

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import android.database.Cursor
import android.net.Uri

/**
 * Device audio index backed by MediaStore. All calls must run off the main thread.
 * MediaStore IDs are used as stable row identities; copies in different folders are
 * intentionally retained as separate tracks rather than guessed to be duplicates.
 */
object AudioLibrary {
    private val collection: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

    fun load(context: Context): List<AudioTrack> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        val selection = buildString {
            append("${MediaStore.Audio.Media.IS_MUSIC} != 0")
            append(" AND ${MediaStore.Audio.Media.DURATION} > 0")
            append(" AND ${MediaStore.MediaColumns.IS_PENDING} = 0")
            append(" AND ${MediaStore.MediaColumns.IS_TRASHED} = 0")
        }
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC, ${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val result = ArrayList<AudioTrack>()
        val seenIds = HashSet<Long>()

        context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val folderCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val displayNameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                if (!seenIds.add(id)) continue
                val albumId = cursor.getLong(albumIdCol)
                val title = cursor.stringOr(titleCol, "Unknown title")
                val artist = cursor.getString(artistCol)?.takeUnless { it.isBlank() || it == "<unknown>" } ?: "Unknown artist"
                val folder = cursor.getString(folderCol).orEmpty().trim('/')
                result += AudioTrack(
                    id = id,
                    title = title,
                    artist = artist,
                    album = cursor.stringOr(albumCol, ""),
                    duration = cursor.getLong(durationCol).coerceAtLeast(0L),
                    albumId = albumId,
                    folderPath = folder,
                    albumArtUri = if (albumId > 0L) Uri.parse("content://media/external/audio/albumart/$albumId") else null,
                    uri = ContentUris.withAppendedId(collection, id),
                    displayName = cursor.stringOr(displayNameCol, title),
                    sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                    dateAddedSeconds = cursor.getLong(dateAddedCol).coerceAtLeast(0L),
                    mimeType = cursor.stringOr(mimeCol, "")
                )
            }
        }
        return result
    }

    private fun Cursor.stringOr(column: Int, fallback: String): String =
        getString(column)?.takeIf { it.isNotBlank() } ?: fallback
}
