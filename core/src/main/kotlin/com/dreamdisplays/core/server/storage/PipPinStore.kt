package com.dreamdisplays.core.server.storage

import com.dreamdisplays.shared.playback.PipPinSession
import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.builtins.ListSerializer
import org.slf4j.LoggerFactory

/**
 * JSON persistence for player-to-display picture-in-picture pins.
 */
class PipPinStore(
    private val files: JsonFileStore,
    private val fileName: String,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val listSerializer = ListSerializer(PipPinSession.serializer())

    /**
     * Loads every persisted pin, or an empty list if none are saved yet.
     */
    fun load(): List<PipPinSession> =
        files.readVersioned(files.file(fileName), listSerializer, SCHEMA_VERSION, logger) ?: []

    /**
     * Overwrites the store with [records].
     */
    fun save(records: List<PipPinSession>) {
        if (!files.ensureDir(logger)) return
        files.writeVersioned(files.file(fileName), listSerializer, records, SCHEMA_VERSION, logger)
    }

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
