package com.dreamdisplays.core.server.storage

import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.shared.policy.MediaUrlPolicy
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory

/**
 * Stores a display's video Queue.
 */
object QueueCodec {
    private val logger = LoggerFactory.getLogger(QueueCodec::class.java)
    private val serializer = ListSerializer(QueueEntry.serializer())

    /**
     * Absolute ceiling independent of the configurable per-server [max_queue_size]
     * (`ServerConfigModel.DisplayConfig`), so a corrupt or hand-edited column can never be
     * replayed back bigger than this, whatever the current config says.
     */
    const val HARD_CAP = 200

    /**
     * The column value for [entries], or `null` when there is nothing to store.
     */
    fun encode(entries: List<QueueEntry>): String? {
        if (entries.isEmpty()) return null
        return Json.encodeToString(serializer, entries.take(HARD_CAP))
    }

    /**
     * The queue in [column]; anything unreadable, oversized, or over [HARD_CAP] entries is
     * dropped rather than failing the whole display's load.
     */
    fun decode(column: String?): MutableList<QueueEntry> {
        if (column.isNullOrBlank()) return mutableListOf()
        return runCatching { Json.decodeFromString(serializer, column) }
            .onFailure { logger.warn("Dropping unreadable display queue.", it) }
            .getOrNull()
            ?.filter { it.url.length <= MediaUrlPolicy.MAX_URL_LENGTH && it.lang.length <= MediaUrlPolicy.MAX_LANG_LENGTH }
            ?.take(HARD_CAP)
            ?.toMutableList()
            ?: mutableListOf()
    }
}
