package com.sonara.app.playback

import com.sonara.app.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueOpsTest {
    private class FakeTarget(override var currentIndex: Int = 0) : QueueTarget {
        override var songs: List<Song> = emptyList()
        override fun replace(songs: List<Song>, startIndex: Int) { this.songs = songs; currentIndex = startIndex }
        override fun insert(index: Int, songs: List<Song>) { this.songs = this.songs.toMutableList().apply { addAll(index, songs) } }
        override fun move(from: Int, to: Int) { songs = songs.toMutableList().apply { add(to, removeAt(from)) } }
        override fun remove(index: Int) { songs = songs.filterIndexed { i, _ -> i != index } }
        override fun clear() { songs = emptyList() }
    }

    private fun song(id: String) = Song(id, id, "artist", null)
    private fun ids(target: FakeTarget) = target.songs.map { it.videoId }

    @Test
    fun playNowReplacesQueueAndClampsStartIndex() {
        val target = FakeTarget()
        QueueOps(target).playNow(listOf(song("a"), song("b")), startIndex = 9)
        assertEquals(listOf("a", "b"), ids(target))
        assertEquals(1, target.currentIndex)
    }

    @Test
    fun playNowIgnoresEmptyList() {
        val target = FakeTarget().apply { songs = listOf(song("a")) }
        QueueOps(target).playNow(emptyList())
        assertEquals(listOf("a"), ids(target))
    }

    @Test
    fun playNextInsertsAfterCurrent() {
        val target = FakeTarget(currentIndex = 0).apply { songs = listOf(song("a"), song("b")) }
        QueueOps(target).playNext(listOf(song("x")))
        assertEquals(listOf("a", "x", "b"), ids(target))
    }

    @Test
    fun enqueueAppendsAndStartsPlayingWhenQueueIsEmpty() {
        val target = FakeTarget()
        val ops = QueueOps(target)
        ops.enqueue(listOf(song("a")))
        ops.enqueue(listOf(song("b")))
        assertEquals(listOf("a", "b"), ids(target))
        assertEquals(0, target.currentIndex)
    }

    @Test
    fun moveRejectsOutOfRangeAndNoOpMoves() {
        val target = FakeTarget().apply { songs = listOf(song("a"), song("b"), song("c")) }
        val ops = QueueOps(target)
        ops.move(0, 5)
        ops.move(1, 1)
        assertEquals(listOf("a", "b", "c"), ids(target))
        ops.move(0, 2)
        assertEquals(listOf("b", "c", "a"), ids(target))
    }

    @Test
    fun removeAndClear() {
        val target = FakeTarget().apply { songs = listOf(song("a"), song("b")) }
        val ops = QueueOps(target)
        ops.remove(7)
        ops.remove(0)
        assertEquals(listOf("b"), ids(target))
        ops.clear()
        assertTrue(target.songs.isEmpty())
    }
}
