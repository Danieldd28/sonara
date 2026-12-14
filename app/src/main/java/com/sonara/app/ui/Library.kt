package com.sonara.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sonara.app.localfiles.LocalAudio
import com.sonara.app.model.Song

private val AUDIO_PERMISSION =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun LibraryScreen(env: UiEnv, openPlaylist: (String) -> Unit) {
    var showLocal by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(8.dp)) {
            TextButton({ showLocal = false }) { Text("Playlists") }
            TextButton({ showLocal = true }) { Text("Local files") }
        }
        if (showLocal) LocalFiles(env) else Playlists(env, openPlaylist)
    }
}

@Composable
private fun LocalFiles(env: UiEnv) {
    val context = LocalContext.current
    var songs by remember { mutableStateOf(emptyList<Song>()) }
    val scan = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) songs = LocalAudio.scan(context)
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val song = uri?.let { LocalAudio.read(context, it) } ?: return@rememberLauncherForActivityResult
        songs = songs + song
    }
    Row(Modifier.padding(horizontal = 8.dp)) {
        Button({ scan.launch(AUDIO_PERMISSION) }) { Text("Scan device") }
        Button({ pick.launch(arrayOf("audio/*")) }, Modifier.padding(start = 8.dp)) { Text("Pick file") }
    }
    LazyColumn {
        itemsIndexed(songs) { index, song -> env.songRow(song) { env.queue.playNow(songs, index) } }
    }
}

@Composable
private fun Playlists(env: UiEnv, openPlaylist: (String) -> Unit) {
    val playlists by env.store.playlists.collectAsState()
    var creating by remember { mutableStateOf(false) }
    Button({ creating = true }, Modifier.padding(horizontal = 8.dp)) { Text("New playlist") }
    LazyColumn {
        itemsIndexed(playlists) { _, playlist ->
            ListItem(
                headlineContent = { Text(playlist.name) },
                supportingContent = { Text("${playlist.songs.size} songs") },
                modifier = Modifier.clickable { openPlaylist(playlist.id) },
            )
        }
    }
    if (creating) NameDialog("New playlist", "", { creating = false }) { env.store.create(it) }
}

@Composable
fun PlaylistScreen(env: UiEnv, id: String, onDeleted: () -> Unit) {
    val playlist = env.store.playlists.collectAsState().value.firstOrNull { it.id == id } ?: return
    var renaming by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        Text(playlist.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp))
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button({ env.queue.playNow(playlist.songs) }, enabled = playlist.songs.isNotEmpty()) { Text("Play") }
            TextButton({ renaming = true }) { Text("Rename") }
            TextButton({ env.store.delete(id); onDeleted() }) { Text("Delete") }
        }
        LazyColumn {
            itemsIndexed(playlist.songs) { index, song ->
                ListItem(
                    headlineContent = { Text(song.title, maxLines = 1) },
                    supportingContent = { Text(song.artist, maxLines = 1) },
                    trailingContent = {
                        Row {
                            TextButton({ env.store.move(id, index, index - 1) }) { Text("▲") }
                            TextButton({ env.store.move(id, index, index + 1) }) { Text("▼") }
                            TextButton({ env.store.remove(id, index) }) { Text("✕") }
                        }
                    },
                    modifier = Modifier.clickable { env.queue.playNow(playlist.songs, index) },
                )
            }
        }
    }
    if (renaming) NameDialog("Rename playlist", playlist.name, { renaming = false }) { env.store.rename(id, it) }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(name, { name = it }, singleLine = true) },
        confirmButton = { TextButton({ onConfirm(name); onDismiss() }, enabled = name.isNotBlank()) { Text("OK") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
