package com.sonara.app.playback

import android.net.Uri
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.sonara.app.model.NOTIFICATION_ART_PX
import com.sonara.app.model.Song
import com.sonara.app.model.artworkAt
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val SONG_KEY = "song"
const val STREAM_SCHEME = "sonara"
const val STREAM_ID_PARAM = "v"

fun Song.toMediaItem(): MediaItem {
    val uri = localUri ?: "$STREAM_SCHEME://stream?$STREAM_ID_PARAM=$videoId"
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(albumName)
        .setArtworkUri(thumbnailUrl?.artworkAt(NOTIFICATION_ART_PX)?.let(Uri::parse))
        .setExtras(bundleOf(SONG_KEY to Json.encodeToString(this)))
        .build()
    return MediaItem.Builder().setMediaId(videoId).setUri(uri).setMediaMetadata(metadata).build()
}

fun MediaItem.toSong(): Song =
    mediaMetadata.extras?.getString(SONG_KEY)?.let { runCatching { Json.decodeFromString<Song>(it) }.getOrNull() }
        ?: Song(mediaId, mediaMetadata.title?.toString().orEmpty(), mediaMetadata.artist?.toString().orEmpty(), null, localUri = localConfiguration?.uri?.toString())
