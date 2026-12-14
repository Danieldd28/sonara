package com.sonara.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import com.sonara.app.playback.PlayerController
import com.sonara.app.playback.QueueOps
import com.sonara.app.model.Song
import com.sonara.app.playlist.PlaylistStore

class UiEnv(val player: PlayerController, val store: PlaylistStore) {
    val queue: QueueOps get() = player.queueOps

    @Composable
    fun songRow(song: Song, onClick: () -> Unit) {
        val playlists by store.playlists.collectAsState()
        SongRow(song, queue, playlists, { playlist, added -> store.add(playlist.id, listOf(added)) }, onClick)
    }
}

private sealed interface Route {
    data object Home : Route
    data object Search : Route
    data object Library : Route
    data class Detail(val browseId: String, val title: String) : Route
    data class Playlist(val id: String) : Route
}

@Composable
fun SonaraApp(env: UiEnv) {
    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    var isPlayerOpen by remember { mutableStateOf(false) }
    val playerState by env.player.state.collectAsState()
    BackHandler(isPlayerOpen) { isPlayerOpen = false }
    BackHandler(!isPlayerOpen && stack.size > 1) { stack.removeLast() }
    MaterialTheme(darkColorScheme()) {
        Scaffold(bottomBar = {
            Column {
                playerState.current?.let { MiniPlayer(env, it) { isPlayerOpen = true } }
                NavigationBar {
                    listOf(Route.Home, Route.Search, Route.Library).forEach { tab ->
                        NavigationBarItem(stack.first() == tab && stack.size == 1, { stack.clear(); stack.add(tab); isPlayerOpen = false }, {}, label = { Text(tab.toString().substringAfterLast('.')) })
                    }
                }
            }
        }) { padding ->
            Column(Modifier.padding(padding)) {
                if (isPlayerOpen) PlayerScreen(env) else RouteContent(env, stack.last(), stack)
            }
        }
    }
}

@Composable
private fun RouteContent(env: UiEnv, route: Route, stack: MutableList<Route>) {
    val openBrowse = { id: String, title: String -> stack.add(Route.Detail(id, title)); Unit }
    when (route) {
        Route.Home -> HomeScreen { item ->
            item.toSong()?.let { env.queue.playNow(listOf(it)) } ?: item.browseId?.let { openBrowse(it, item.title) }
        }
        Route.Search -> SearchScreen(env, openBrowse)
        Route.Library -> LibraryScreen(env) { stack.add(Route.Playlist(it)) }
        is Route.Detail -> DetailScreen(env, route.browseId, route.title, openBrowse)
        is Route.Playlist -> PlaylistScreen(env, route.id) { stack.removeLast() }
    }
}

@Composable
private fun MiniPlayer(env: UiEnv, song: Song, onOpen: () -> Unit) {
    val state by env.player.state.collectAsState()
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 12.dp)) {
        Text(song.title, Modifier.weight(1f).padding(top = 14.dp), maxLines = 1)
        TextButton(env.player::togglePlay) { Text(if (state.isPlaying) "⏸" else "▶") }
        TextButton(env.player::next) { Text("⏭") }
    }
}
