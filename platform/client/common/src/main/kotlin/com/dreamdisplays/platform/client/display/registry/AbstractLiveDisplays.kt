package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.platform.client.display.placement.toStoredDisplay
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.shared.storage.DisplayData
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentMap

/**
 * [LiveDisplays] state and read-only queries; subclasses decide how displays
 * come and go.
 */
abstract class AbstractLiveDisplays : LiveDisplays {
    override val screens: ConcurrentMap<UUID, DisplayScreen> = ConcurrentHashMap()
    override val unloadedScreens: ConcurrentMap<UUID, DisplayData> = ConcurrentHashMap()

    override fun getScreens(): Collection<DisplayScreen> = screens.values

    override fun storedDisplay(uuid: UUID): StoredDisplay? =
        screens[uuid]?.stored ?: unloadedScreens[uuid]?.toStoredDisplay()

    override fun dormantScreens(): List<DisplayScreen> = screens.values.filter { it.isDormant }

    override fun saveAllScreens() {
        screens.values.forEach(::saveScreenData)
    }
}
