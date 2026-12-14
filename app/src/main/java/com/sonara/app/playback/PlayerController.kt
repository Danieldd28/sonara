package com.sonara.app.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.sonara.app.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class PlayerState(
    val queue: List<Song> = emptyList(),
    val index: Int = -1,
    val isPlaying: Boolean = false,
    val isShuffled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val speed: Float = PlaybackSpeed.DEFAULT,
    val durationMs: Long = 0,
) {
    val current: Song? get() = queue.getOrNull(index)
}

class PlayerController(private val context: Context) : QueueTarget {
    private var controller: MediaController? = null
    private var pendingReplace: Pair<List<Song>, Int>? = null
    private val mutableState = MutableStateFlow(PlayerState(speed = PlaybackSpeed.load(context)))
    val state: StateFlow<PlayerState> = mutableState
    val queueOps = QueueOps(this)

    init {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            controller = future.get().also { it.addListener(listener) }
            refresh(rebuildQueue = true)
            pendingReplace?.let { (songs, start) -> replace(songs, start) }
            pendingReplace = null
        }, ContextCompat.getMainExecutor(context))
    }

    private val listener = object : Player.Listener {
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) = refresh(rebuildQueue = true)
        override fun onEvents(player: Player, events: Player.Events) = refresh(rebuildQueue = false)
    }

    private fun refresh(rebuildQueue: Boolean) {
        val player = controller ?: return
        mutableState.value = mutableState.value.copy(
            queue = if (rebuildQueue) (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toSong() } else mutableState.value.queue,
            index = player.currentMediaItemIndex.takeIf { player.mediaItemCount > 0 } ?: -1,
            isPlaying = player.isPlaying,
            isShuffled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            speed = player.playbackParameters.speed,
            durationMs = player.duration.coerceAtLeast(0),
        )
    }

    val positionMs: Long get() = controller?.currentPosition ?: 0

    override val songs: List<Song> get() = mutableState.value.queue
    override val currentIndex: Int get() = mutableState.value.index

    override fun replace(songs: List<Song>, startIndex: Int) {
        val player = controller ?: run { pendingReplace = songs to startIndex; return }
        player.setMediaItems(songs.map(Song::toMediaItem), startIndex, 0)
        player.prepare()
        player.play()
    }

    override fun insert(index: Int, songs: List<Song>) { controller?.addMediaItems(index, songs.map(Song::toMediaItem)) }
    override fun move(from: Int, to: Int) { controller?.moveMediaItem(from, to) }
    override fun remove(index: Int) { controller?.removeMediaItem(index) }
    override fun clear() { controller?.clearMediaItems() }

    fun togglePlay() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seekTo(positionMs: Long) { controller?.seekTo(positionMs) }
    fun skipTo(index: Int) { controller?.seekTo(index, 0) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }

    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSpeed(speed: Float) {
        val snapped = PlaybackSpeed.snap(speed)
        PlaybackSpeed.save(context, snapped)
        controller?.setPlaybackSpeed(snapped)
        mutableState.value = mutableState.value.copy(speed = snapped)
    }

    fun release() { controller?.release() }
}
