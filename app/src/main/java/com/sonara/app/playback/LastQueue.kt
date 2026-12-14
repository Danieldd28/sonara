package com.sonara.app.playback

import com.sonara.app.model.Song
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class LastQueue(val songs: List<Song>, val index: Int, val positionMs: Long)

class LastQueueStore(private val file: File) {

    fun save(queue: LastQueue) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(Json.encodeToString(queue))
        temp.renameTo(file)
    }

    fun load(): LastQueue? {
        val queue = runCatching { Json.decodeFromString<LastQueue>(file.readText()) }.getOrNull() ?: return null
        if (queue.songs.isEmpty()) return null
        return queue.copy(index = queue.index.coerceIn(queue.songs.indices), positionMs = queue.positionMs.coerceAtLeast(0))
    }
}
