package com.dreamdisplays.platform.client.storage

import com.dreamdisplays.core.storage.ClientSettingsStore
import com.dreamdisplays.core.storage.CustomVideoStore
import com.dreamdisplays.core.storage.WatchedVideoStore
import com.dreamdisplays.platform.client.managers.ClientStateManager
import com.dreamdisplays.util.json.JsonFileStore

/** Client stores, bound to their files under the game's config directory. */
object ClientStores {
    private val files = JsonFileStore()
    val watched = WatchedVideoStore(files, "watched-videos.json")
    val custom = CustomVideoStore(files, "custom-videos.json")
    val settings = ClientSettingsStore(files, "client-display-settings.json") {
        ClientStateManager.config.newDisplayQuality
    }
}
