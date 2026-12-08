package com.dreamdisplays.core.storage

import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.slf4j.LoggerFactory

/**
 * Local client-only record of watched video IDs, powers suggestions panel's recency
 * and uniqueness.
 *
 * The platform picks the directory and file name; this class only holds the rules.
 */
class WatchedVideoStore(
    private val files: JsonFileStore,
    private val fileName: String,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val idsSerializer = ListSerializer(String.serializer())
    private val watched = LinkedHashSet<String>()
    private val lock = Any()

    /**
     * Loads the watched-ID list from disk into memory,
     * replacing any current state.
     */
    fun load() {
        val loaded = files.readVersioned(files.file(fileName), idsSerializer, SCHEMA_VERSION, logger)
            ?: return
        synchronized(lock) {
            watched.clear()
            watched.addAll(loaded)
        }
    }

    /**
     * @return `true` if [videoId] has been marked watched.
     */
    fun isWatched(videoId: String): Boolean = synchronized(lock) { videoId in watched }

    /**
     * Marks [videoId] watched.
     */
    fun markWatched(videoId: String) {
        if (videoId.isBlank()) return
        val snapshot = synchronized(lock) {
            watched.remove(videoId)
            watched.add(videoId)
            while (watched.size > MAX_ENTRIES) {
                val oldest = watched.iterator()
                if (!oldest.hasNext()) break
                oldest.next()
                oldest.remove()
            }
            watched.toList()
        }
        save(snapshot)
    }

    private fun save(snapshot: List<String>) {
        if (!files.ensureDir(logger)) return
        files.writeVersioned(files.file(fileName), idsSerializer, snapshot, SCHEMA_VERSION, logger)
    }

    private companion object {
        const val SCHEMA_VERSION = 1
        const val MAX_ENTRIES = 2000
    }
}
