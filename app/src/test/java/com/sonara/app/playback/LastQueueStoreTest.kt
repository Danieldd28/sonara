package com.sonara.app.playback

import com.sonara.app.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LastQueueStoreTest {
    @get:Rule val folder = TemporaryFolder()

    private fun song(id: String) = Song(id, "t$id", "artist", null)

    @Test
    fun roundTripsQueue() {
        val store = LastQueueStore(folder.newFile("q.json"))
        store.save(LastQueue(listOf(song("a"), song("b")), 1, 4200))
        val loaded = store.load()!!
        assertEquals(listOf("a", "b"), loaded.songs.map { it.videoId })
        assertEquals(1, loaded.index)
        assertEquals(4200, loaded.positionMs)
    }

    @Test
    fun corruptFileLoadsAsNull() {
        val file = folder.newFile("q.json").apply { writeText("{not json") }
        assertNull(LastQueueStore(file).load())
    }

    @Test
    fun outOfRangeIndexAndNegativePositionAreCoerced() {
        val store = LastQueueStore(folder.newFile("q.json"))
        store.save(LastQueue(listOf(song("a")), 9, -5))
        val loaded = store.load()!!
        assertEquals(0, loaded.index)
        assertEquals(0, loaded.positionMs)
    }

    @Test
    fun emptyQueueLoadsAsNull() {
        val store = LastQueueStore(folder.newFile("q.json"))
        store.save(LastQueue(emptyList(), 0, 0))
        assertNull(store.load())
    }
}
