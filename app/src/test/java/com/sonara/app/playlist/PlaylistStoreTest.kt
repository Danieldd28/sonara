package com.sonara.app.playlist

import com.sonara.app.localfiles.LocalAudio
import com.sonara.app.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PlaylistStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private val file: File by lazy { File(folder.root, "playlists.json") }
    private fun song(id: String) = Song(id, "t$id", "artist", null)
    private fun titles(store: PlaylistStore, id: String) = store.playlists.value.first { it.id == id }.songs.map { it.videoId }

    @Test
    fun createRenameDelete() {
        val store = PlaylistStore(file)
        val playlist = store.create("  Road ")
        assertEquals("Road", store.playlists.value.single().name)
        store.rename(playlist.id, "Gym")
        assertEquals("Gym", store.playlists.value.single().name)
        store.delete(playlist.id)
        assertTrue(store.playlists.value.isEmpty())
    }

    @Test
    fun addRemoveAndMoveSongs() {
        val store = PlaylistStore(file)
        val id = store.create("p").id
        store.add(id, listOf(song("a"), song("b"), song("c")))
        store.move(id, 0, 2)
        assertEquals(listOf("b", "c", "a"), titles(store, id))
        store.move(id, 0, 9)
        assertEquals(listOf("b", "c", "a"), titles(store, id))
        store.remove(id, 1)
        assertEquals(listOf("b", "a"), titles(store, id))
    }

    @Test
    fun holdsYouTubeAndLocalSongsAndSurvivesReload() {
        val store = PlaylistStore(file)
        val id = store.create("mix").id
        val local = LocalAudio.songFromTags("content://media/1", "Local", null, null, 61_000, null)
        store.add(id, listOf(song("yt"), local))
        val reloaded = PlaylistStore(file).playlists.value.single()
        assertEquals(listOf("yt", local.videoId), reloaded.songs.map { it.videoId })
        assertEquals("content://media/1", reloaded.songs[1].localUri)
    }

    @Test
    fun missingOrCorruptFileStartsEmpty() {
        assertTrue(PlaylistStore(file).playlists.value.isEmpty())
        file.writeText("garbage")
        assertTrue(PlaylistStore(file).playlists.value.isEmpty())
    }
}
