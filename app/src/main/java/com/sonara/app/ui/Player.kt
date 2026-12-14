package com.sonara.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.sonara.app.lyrics.LyricLine
import com.sonara.app.lyrics.LyricsRepository
import com.sonara.app.model.PLAYER_ART_PX
import com.sonara.app.model.Song
import com.sonara.app.model.artworkAt
import com.sonara.app.model.durationMillis
import com.sonara.app.playback.PlaybackSpeed
import kotlinx.coroutines.delay

private enum class PlayerTab { QUEUE, LYRICS, SPEED }

@Composable
fun PlayerScreen(env: UiEnv) {
    val state by env.player.state.collectAsState()
    val song = state.current ?: return
    var tab by remember { mutableStateOf(PlayerTab.QUEUE) }
    val positionMs = rememberPositionMs(env)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Art(song.artworkAt(PLAYER_ART_PX), 240)
        Text(song.title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(song.artist, maxLines = 1)
        val durationMs = state.durationMs.takeIf { it > 0 } ?: song.durationMillis()
        Slider(positionMs.toFloat(), { env.player.seekTo(it.toLong()) }, valueRange = 0f..durationMs.coerceAtLeast(1).toFloat())
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            TextButton(env.player::toggleShuffle) { Text(if (state.isShuffled) "Shuffle on" else "Shuffle") }
            TextButton(env.player::previous) { Text("⏮") }
            TextButton(env.player::togglePlay) { Text(if (state.isPlaying) "⏸" else "▶") }
            TextButton(env.player::next) { Text("⏭") }
            TextButton(env.player::cycleRepeat) { Text(repeatLabel(state.repeatMode)) }
        }
        Row { PlayerTab.entries.forEach { TextButton({ tab = it }) { Text(it.name.lowercase()) } } }
        when (tab) {
            PlayerTab.QUEUE -> QueueList(env, state.queue, state.index)
            PlayerTab.LYRICS -> LyricsPane(env, song, positionMs)
            PlayerTab.SPEED -> SpeedPane(env, state.speed)
        }
    }
}

private fun repeatLabel(mode: Int) = when (mode) {
    Player.REPEAT_MODE_ONE -> "Repeat 1"
    Player.REPEAT_MODE_ALL -> "Repeat all"
    else -> "Repeat off"
}

@Composable
private fun rememberPositionMs(env: UiEnv): Long {
    var positionMs by remember { mutableLongStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            positionMs = env.player.positionMs
            delay(POSITION_POLL_MS)
        }
    }
    return positionMs
}

private const val POSITION_POLL_MS = 250L

@Composable
private fun QueueList(env: UiEnv, queue: List<Song>, index: Int) {
    LazyColumn {
        itemsIndexed(queue) { i, song ->
            ListItem(
                headlineContent = { Text(song.title, maxLines = 1, fontWeight = if (i == index) FontWeight.Bold else null) },
                supportingContent = { Text(song.artist, maxLines = 1) },
                trailingContent = {
                    Row {
                        TextButton({ env.queue.move(i, i - 1) }) { Text("▲") }
                        TextButton({ env.queue.move(i, i + 1) }) { Text("▼") }
                        TextButton({ env.queue.remove(i) }) { Text("✕") }
                    }
                },
                modifier = Modifier.clickable { env.player.skipTo(i) },
            )
        }
        item { TextButton(env.queue::clear) { Text("Clear queue") } }
    }
}

@Composable
private fun LyricsPane(env: UiEnv, song: Song, positionMs: Long) {
    val result by loadState(song.videoId) {
        runCatching {
            LyricsRepository.lyrics(song.videoId, song.title, song.artist, song.durationMillis(), song.albumName)
                ?: error("No lyrics found")
        }
    }
    Loaded(result) { lyrics ->
        val isSynced = lyrics.lines.any { it.timeMs > 0 }
        val active = if (isSynced) lyrics.lines.indexOfLast { it.timeMs <= positionMs } else -1
        LazyColumn {
            itemsIndexed(lyrics.lines) { i, line -> LyricRow(line, i == active, isSynced) { env.player.seekTo(line.timeMs) } }
        }
    }
}

@Composable
private fun LyricRow(line: LyricLine, isActive: Boolean, isSynced: Boolean, onSeek: () -> Unit) {
    Text(
        line.text,
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(enabled = isSynced, onClick = onSeek),
        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = if (isActive) FontWeight.Bold else null,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun SpeedPane(env: UiEnv, speed: Float) {
    Column {
        Text("%.2fx".format(speed), style = MaterialTheme.typography.headlineSmall)
        Slider(speed, env.player::setSpeed, valueRange = PlaybackSpeed.MIN..PlaybackSpeed.MAX)
        Row { PlaybackSpeed.PRESETS.forEach { TextButton({ env.player.setSpeed(it) }) { Text("${it}x") } } }
    }
}
