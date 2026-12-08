package com.dreamdisplays.core.server.storage

import com.dreamdisplays.shared.playback.FullscreenSession
import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.builtins.ListSerializer
import org.slf4j.LoggerFactory

/**
 * JSON persistence for non-transient fullscreen broadcast sessions,
 * so they survive a server restart.
 */
class FullscreenSessionStore(
    private val files: JsonFileStore,
    private val fileName: String,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val listSerializer = ListSerializer(FullscreenSession.serializer())

    /**
     * Loads every persisted session record, or an empty list if
     * none are saved yet.
     */
    fun load(): List<FullscreenSession> =
        files.readVersioned(files.file(fileName), listSerializer, SCHEMA_VERSION, logger) ?: []

    /**
     * Overwrites the store with [records].
     */
    fun save(records: List<FullscreenSession>) {
        if (!files.ensureDir(logger)) return
        files.writeVersioned(files.file(fileName), listSerializer, records, SCHEMA_VERSION, logger)
    }

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
