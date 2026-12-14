package com.sonara.app.playback

import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.sonara.app.innertube.Http
import com.sonara.app.innertube.StreamResolver
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSession
    private lateinit var lastQueue: LastQueueStore

    override fun onCreate() {
        super.onCreate()
        lastQueue = LastQueueStore(File(filesDir, "last_queue.json"))
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory()))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.setPlaybackSpeed(PlaybackSpeed.load(this))
        restoreLastQueue()
        player.addListener(listener)
        session = MediaSession.Builder(this, player).build()
    }

    private fun dataSourceFactory() = ResolvingDataSource.Factory(
        DefaultDataSource.Factory(this, OkHttpDataSource.Factory(Http.transportClient)),
        ::resolve,
    )

    private fun resolve(spec: DataSpec): DataSpec {
        if (spec.uri.scheme != STREAM_SCHEME) return spec
        val videoId = spec.uri.getQueryParameter(STREAM_ID_PARAM).orEmpty()
        val url = runBlocking { withTimeout(RESOLVE_TIMEOUT_MS) { StreamResolver.resolve(videoId) } }
        return spec.buildUpon().setUri(Uri.parse(url)).setHttpRequestHeaders(StreamResolver.mediaHeadersFor(url)).build()
    }

    private fun restoreLastQueue() {
        val queue = lastQueue.load() ?: return
        player.setMediaItems(queue.songs.map { it.toMediaItem() }, queue.index, queue.positionMs)
    }

    private fun saveLastQueue() {
        val songs = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toSong() }
        if (songs.isEmpty()) return
        lastQueue.save(LastQueue(songs, player.currentMediaItemIndex.coerceAtLeast(0), player.currentPosition))
    }

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) = saveLastQueue()
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) = saveLastQueue()
        override fun onIsPlayingChanged(isPlaying: Boolean) { if (!isPlaying) saveLastQueue() }
        override fun onPlayerError(error: PlaybackException) {
            val refused = error.cause as? HttpDataSource.InvalidResponseCodeException ?: return
            StreamResolver.onPlaybackRefused(refused.dataSpec.uri.toString(), refused.responseCode)
            player.prepare()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        saveLastQueue()
        if (!player.playWhenReady) stopSelf()
    }

    override fun onDestroy() {
        saveLastQueue()
        session.release()
        player.release()
        super.onDestroy()
    }

    private companion object {
        const val RESOLVE_TIMEOUT_MS = 20_000L
    }
}
