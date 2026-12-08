package com.dreamdisplays.platform.server.storage

import com.dreamdisplays.core.server.storage.FullscreenSessionStore
import com.dreamdisplays.core.server.storage.PipPinStore
import com.dreamdisplays.core.server.storage.ServerDisplayStore
import com.dreamdisplays.util.json.JsonFileStore

/**
 * Server JSON stores, bound to their files under the server's data directory.
 */
object ServerStores {
    private val files = JsonFileStore()
    val displays = ServerDisplayStore(
        jsonFiles = files,
        writeFile = { serverId -> ServerDisplayFiles.writeFile(files, serverId) },
        readFile = { serverId -> ServerDisplayFiles.readFile(files, serverId) },
    )
    val fullscreen = FullscreenSessionStore(files, "fullscreen-sessions.json")
    val pipPins = PipPinStore(files, "pip-pins.json")
}
