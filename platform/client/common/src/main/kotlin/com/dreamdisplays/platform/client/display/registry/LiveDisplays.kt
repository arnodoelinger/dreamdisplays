package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.shared.storage.DisplayData
import java.util.UUID
import java.util.concurrent.ConcurrentMap

/**
 * Every display the client knows: loaded screens and the ones cached until
 * the player comes back in range.
 */
interface LiveDisplays {
    val screens: ConcurrentMap<UUID, DisplayScreen>
    val unloadedScreens: ConcurrentMap<UUID, DisplayData>

    /**
     * All loaded screens.
     */
    fun getScreens(): Collection<DisplayScreen>

    /**
     * The display with [uuid] as stored, loaded or cached, or `null` when unknown.
     */
    fun storedDisplay(uuid: UUID): StoredDisplay?

    /**
     * Loaded screens parked fully warm.
     */
    fun dormantScreens(): List<DisplayScreen>

    /**
     * Publishes [displayScreen]'s current snapshot to the display system.
     */
    fun recordScreen(displayScreen: DisplayScreen)

    /**
     * Adds [displayScreen], restoring its saved settings and position.
     */
    fun registerScreen(displayScreen: DisplayScreen)

    /**
     * Removes [displayScreen], caching world-anchored ones for re-load in range.
     */
    fun unregisterScreen(displayScreen: DisplayScreen)

    /**
     * Unloads every display for [reason].
     */
    fun unloadAll(reason: UnloadReason)

    /**
     * Keeps a carried-over display the new server announced again.
     */
    fun markReconfirmed(displayId: UUID)

    /**
     * Drops carried-over displays the new server never announced; once per tick.
     */
    fun tickReconfirm()

    /**
     * Saves [displayScreen] to disk.
     */
    fun saveScreenData(displayScreen: DisplayScreen)

    /**
     * Restores the snapshot saved for [serverId] in an earlier session.
     */
    fun loadScreensForServer(serverId: String)

    /**
     * Saves every loaded screen to disk.
     */
    fun saveAllScreens()

    companion object {
        val current: LiveDisplays get() = DreamServices.registry.get(ServiceKeys.LIVE_DISPLAYS)
    }
}
