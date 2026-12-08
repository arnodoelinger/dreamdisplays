package com.dreamdisplays.core.server.storage

import com.dreamdisplays.core.storage.DisplayStorage
import com.dreamdisplays.shared.storage.DisplayData
import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.slf4j.LoggerFactory
import java.io.File
import java.util.HashMap
import java.util.UUID

/**
 * In-memory registry and JSON persistence for the server-authoritative [DisplayData]
 * of every display.
 */
class ServerDisplayStore(
    private val jsonFiles: JsonFileStore,
    private val writeFile: (serverId: String) -> File,
    private val readFile: (serverId: String) -> File,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val displayMapSerializer = MapSerializer(String.serializer(), DisplayData.serializer())

    /**
     * Loads the display registry for [serverId] from disk and marks it as the current server.
     */
    fun load(serverId: String) {
        val loaded: Map<String, DisplayData>? =
            jsonFiles.readVersioned(readFile(serverId), displayMapSerializer, SCHEMA_VERSION, logger)
        val displays = HashMap<UUID, DisplayData>()
        loaded?.forEach { (key, value) ->
            runCatching { displays[UUID.fromString(key)] = value }
                .onFailure { logger.error("Invalid UUID in server displays: $key.") }
        }
        DisplayStorage.load(serverId, displays)
        logger.info("Loaded ${displays.size} displays for server: $serverId.")
    }

    /**
     * Persists the display registry for [serverId] to disk.
     */
    fun save(serverId: String) {
        if (!jsonFiles.ensureDir(logger)) return
        val displays = DisplayStorage.snapshot(serverId)
        val toSave = displays.entries.associate { (k, v) -> k.toString() to v }
        jsonFiles.writeVersioned(writeFile(serverId), displayMapSerializer, toSave, SCHEMA_VERSION, logger)
    }

    /**
     * @return the cached [DisplayData] for [displayUuid] on the current server,
     * or `null` if absent.
     */
    fun getDisplayData(displayUuid: UUID): DisplayData? = DisplayStorage.getDisplayData(displayUuid)

    /**
     * Removes [displayUuid] from every server registry, persisting each registry
     * it was present in.
     */
    fun remove(displayUuid: UUID): Boolean {
        val removed = DisplayStorage.removeDisplay(displayUuid)
        if (removed) DisplayStorage.currentServerId()?.let(::save)
        return removed
    }

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
