package com.sonara.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sonara.app.model.ROW_ART_PX
import com.sonara.app.model.Song
import com.sonara.app.model.UiState
import com.sonara.app.model.artworkAt
import com.sonara.app.playback.QueueOps
import com.sonara.app.playlist.Playlist

@Composable
fun <T> loadState(key: Any?, block: suspend () -> Result<T>): State<UiState<T>> =
    produceState<UiState<T>>(UiState.Loading, key) {
        value = block().fold({ UiState.Success(it) }, { UiState.Error(it.message ?: "Error") })
    }

@Composable
fun <T> Loaded(state: UiState<T>, content: @Composable (T) -> Unit) {
    when (state) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text(state.message, color = MaterialTheme.colorScheme.error) }
        is UiState.Success -> content(state.data)
    }
}

@Composable
fun Art(url: String?, size: Int = 48) {
    AsyncImage(url, null, Modifier.size(size.dp).clip(RoundedCornerShape(6.dp)))
}

@Composable
fun SongRow(
    song: Song,
    queue: QueueOps,
    playlists: List<Playlist>,
    onAddToPlaylist: (Playlist, Song) -> Unit,
    onClick: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(song.title, maxLines = 1) },
        supportingContent = { Text(song.artist, maxLines = 1) },
        leadingContent = { Art(song.artworkAt(ROW_ART_PX)) },
        trailingContent = {
            TextButton({ menuOpen = true }) { Text("⋮") }
            DropdownMenu(menuOpen, { menuOpen = false }) {
                DropdownMenuItem({ Text("Play next") }, { queue.playNext(listOf(song)); menuOpen = false })
                DropdownMenuItem({ Text("Add to queue") }, { queue.enqueue(listOf(song)); menuOpen = false })
                playlists.forEach { playlist ->
                    DropdownMenuItem({ Text("Add to ${playlist.name}") }, { onAddToPlaylist(playlist, song); menuOpen = false })
                }
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
