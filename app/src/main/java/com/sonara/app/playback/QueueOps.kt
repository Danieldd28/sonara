package com.sonara.app.playback

import com.sonara.app.model.Song

interface QueueTarget {
    val songs: List<Song>
    val currentIndex: Int
    fun replace(songs: List<Song>, startIndex: Int)
    fun insert(index: Int, songs: List<Song>)
    fun move(from: Int, to: Int)
    fun remove(index: Int)
    fun clear()
}

class QueueOps(private val target: QueueTarget) {

    fun playNow(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        target.replace(songs, startIndex.coerceIn(songs.indices))
    }

    fun playNext(songs: List<Song>) {
        if (songs.isEmpty()) return
        if (target.songs.isEmpty()) return playNow(songs)
        target.insert(target.currentIndex + 1, songs)
    }

    fun enqueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        if (target.songs.isEmpty()) return playNow(songs)
        target.insert(target.songs.size, songs)
    }

    fun move(from: Int, to: Int) {
        val last = target.songs.lastIndex
        if (from !in 0..last || to !in 0..last || from == to) return
        target.move(from, to)
    }

    fun remove(index: Int) {
        if (index in target.songs.indices) target.remove(index)
    }

    fun clear() = target.clear()
}
