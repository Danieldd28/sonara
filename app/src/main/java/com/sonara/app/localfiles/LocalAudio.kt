package com.sonara.app.localfiles

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import com.sonara.app.model.Song

object LocalAudio {
    const val ID_PREFIX = "local:"
    private const val UNKNOWN_ARTIST = "Unknown artist"

    fun songFromTags(uri: String, title: String?, artist: String?, album: String?, durationMs: Long?, fileName: String?): Song =
        Song(
            videoId = ID_PREFIX + uri,
            title = title?.takeIf { it.isNotBlank() } ?: fileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "Unknown title",
            artist = artist?.takeIf { it.isNotBlank() } ?: UNKNOWN_ARTIST,
            thumbnailUrl = null,
            durationText = durationMs?.takeIf { it > 0 }?.let(::formatDuration),
            albumName = album?.takeIf { it.isNotBlank() },
            localUri = uri,
        )

    fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
    }

    fun read(context: Context, uri: Uri): Song? = runCatching {
        MediaMetadataRetriever().use { retriever ->
            retriever.setDataSource(context, uri)
            fun tag(key: Int) = retriever.extractMetadata(key)
            songFromTags(
                uri.toString(),
                tag(MediaMetadataRetriever.METADATA_KEY_TITLE),
                tag(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                tag(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                tag(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull(),
                uri.lastPathSegment?.substringAfterLast('/'),
            )
        }
    }.getOrNull()

    fun scan(context: Context): List<Song> {
        val columns = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION,
        )
        val cursor = context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, columns,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE",
        ) ?: return emptyList()
        return cursor.use {
            buildList {
                while (it.moveToNext()) {
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it.getLong(0))
                    add(songFromTags(uri.toString(), it.getString(1), it.getString(2), it.getString(3), it.getLong(4), null))
                }
            }
        }
    }
}
