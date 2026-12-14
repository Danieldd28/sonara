package com.sonara.app.playlist

import com.sonara.app.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class Playlist(val id: String, val name: String, val songs: List<Song> = emptyList())

class PlaylistStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Playlist.serializer())
    private val state = MutableStateFlow(read())
    val playlists: StateFlow<List<Playlist>> = state

    fun create(name: String): Playlist = Playlist(UUID.randomUUID().toString(), name.trim()).also { new -> update { it + new } }

    fun rename(id: String, name: String) = edit(id) { it.copy(name = name.trim()) }

    fun delete(id: String) = update { all -> all.filterNot { it.id == id } }

    fun add(id: String, songs: List<Song>) = edit(id) { it.copy(songs = it.songs + songs) }

    fun remove(id: String, index: Int) = edit(id) { it.copy(songs = it.songs.filterIndexed { i, _ -> i != index }) }

    fun move(id: String, from: Int, to: Int) = edit(id) { playlist ->
        if (from !in playlist.songs.indices || to !in playlist.songs.indices) return@edit playlist
        playlist.copy(songs = playlist.songs.toMutableList().apply { add(to, removeAt(from)) })
    }

    private fun edit(id: String, change: (Playlist) -> Playlist) = update { all -> all.map { if (it.id == id) change(it) else it } }

    private fun update(change: (List<Playlist>) -> List<Playlist>) {
        state.value = change(state.value).also(::write)
    }

    private fun read(): List<Playlist> =
        runCatching { json.decodeFromString(serializer, file.readText()) }.getOrDefault(emptyList())

    private fun write(all: List<Playlist>) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(json.encodeToString(serializer, all))
        temp.renameTo(file)
    }
}
