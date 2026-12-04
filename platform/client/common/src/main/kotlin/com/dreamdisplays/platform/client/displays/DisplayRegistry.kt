@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.displays

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.platform.client.runtime.ClientServices

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.core.display.DisplaySystem
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.shared.storage.DisplayData
import com.dreamdisplays.core.storage.DisplayStorage
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.render.conform.ConformingWorldMesh
import com.dreamdisplays.platform.client.storage.ClientStores
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/** Central registry of all live [DisplayScreen]. */
object DisplayRegistry {
    private val displaySystem: DisplaySystem? get() = DreamServices.registry.getOrNull(ClientServices.DISPLAY_SYSTEM)
    private val awaitingReconfirm = ConcurrentHashMap<UUID, Long>()

    private const val RECONFIRM_GRACE_MS = 12_000L

    val screens = ConcurrentHashMap<UUID, DisplayScreen>()
    val unloadedScreens = ConcurrentHashMap<UUID, DisplayData>()

    /** @return a snapshot of all currently registered screens. */
    fun getScreens(): Collection<DisplayScreen> = screens.values

    /**
     * The display with [uuid] as stored, loaded or cached for later,
     * or `null` when the client does not know it.
     */
    fun storedDisplay(uuid: UUID): StoredDisplay? = screens[uuid]?.stored ?: unloadedScreens[uuid]?.toStoredDisplay()

    /**
     * Snapshot of screens currently parked fully warm,
     * used by the adaptive warm-park budget.
     */
    fun dormantScreens(): List<DisplayScreen> = screens.values.filter { it.isDormant }

    /** Publishes the current screen snapshot into the application display system. */
    fun recordScreen(displayScreen: DisplayScreen) {
        if (!screens.containsKey(displayScreen.uuid)) return
        displaySystem?.recordDisplay(displayScreen.toDisplay())
    }

    /** Registers a new display screen. */
    fun registerScreen(displayScreen: DisplayScreen) {
        screens[displayScreen.uuid]?.unregister()

        val clientSettings = ClientStores.settings.getSettings(
            displayScreen.uuid,
            DisplayScreen.defaultVolume(),
        )
        displayScreen.volume = clientSettings.volume
        displayScreen.quality = VideoQuality.parse(clientSettings.quality)
        displayScreen.muted = clientSettings.muted
        displayScreen.acousticsEnabled = clientSettings.acousticsEnabled
        // Disk-persisted fallback (survives a full game restart); overridden below by the
        // same-session cache when present, which is fresher.
        displayScreen.savedTimeNanos = clientSettings.savedTimeNanos

        DisplayStorage.getDisplayData(displayScreen.uuid)?.let { saved ->
            displayScreen.savedTimeNanos = saved.currentTimeNanos
        }

        screens[displayScreen.uuid] = displayScreen
        recordScreen(displayScreen)
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.registerSource(displayScreen.uuid)
    }

    /**
     * Unregisters a display; caches world-anchored ones for distance-triggered
     * re-load.
     */
    fun unregisterScreen(displayScreen: DisplayScreen) {
        ConformingWorldMesh.forget(displayScreen.uuid)
        if (displayScreen.virtual) {
            ClientStores.settings.remove(displayScreen.uuid)
        } else {
            unloadedScreens[displayScreen.uuid] = displayScreen.toFullDisplayData()
            ClientStores.settings.setSavedTimeNanos(displayScreen.uuid, displayScreen.currentTimeNanos)
        }
        screens.remove(displayScreen.uuid)
        displayScreen.unregister()
        displaySystem?.removeDisplay(DisplayId(displayScreen.uuid))
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.unregisterSource(displayScreen.uuid)
    }

    /** Unregisters all display screens. */
    fun unloadAll() {
        val acoustics = DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)
        screens.values.forEach { it.unregister(); acoustics?.unregisterSource(it.uuid) }
        screens.clear()
        unloadedScreens.clear()
        awaitingReconfirm.clear()
        displaySystem?.clearDisplays()
    }

    /** Level-change teardown. */
    fun unloadAllForServerSwitch(newBackend: Boolean) {
        val now = System.currentTimeMillis()
        val carried = mutableSetOf<UUID>()
        for (screen in screens.values.toList()) {
            if (screen.isPopoutActive) {
                carried += screen.uuid
                awaitingReconfirm[screen.uuid] = now + RECONFIRM_GRACE_MS
            } else {
                // Per-display removal, never displaySystem.clearDisplays(): that one wipes every
                // display it knows about, and the removal event closes the very popout being carried.
                unregisterScreen(screen)
            }
        }
        if (newBackend) unloadedScreens.clear() else unloadedScreens.keys.removeAll(carried)
        awaitingReconfirm.keys.retainAll(carried)
    }

    /**
     * Marks a display as having been re-confirmed by the new server,
     * so it will not be unregistered after the grace period.
     */
    fun markReconfirmed(displayId: UUID) {
        awaitingReconfirm.remove(displayId)
    }

    /**
     * Drops carried-over displays the new server never re-announced.
     *
     * Called once per client tick.
     */
    fun tickReconfirm() {
        if (awaitingReconfirm.isEmpty()) return
        val now = System.currentTimeMillis()
        for ((displayId, deadline) in awaitingReconfirm.entries.toList()) {
            if (deadline > now) continue
            awaitingReconfirm.remove(displayId)
            screens[displayId]?.let { unregisterScreen(it) }
        }
    }

    /** Saves the display screen data to disk. */
    fun saveScreenData(displayScreen: DisplayScreen) {
        DisplayStorage.saveDisplayData(displayScreen.uuid, displayScreen.toFullDisplayData())
        ClientStores.settings.setSavedTimeNanos(displayScreen.uuid, displayScreen.currentTimeNanos)
    }

    /**
     * Restores the display snapshot cached for [serverId] (e.g. saved timecodes)
     * from a prior session.
     */
    fun loadScreensForServer(serverId: String) {
        DisplayStorage.load(serverId, DisplayStorage.snapshot(serverId))
    }

    /** Saves all display screens to disk. */
    fun saveAllScreens() {
        screens.values.forEach { saveScreenData(it) }
    }
}
