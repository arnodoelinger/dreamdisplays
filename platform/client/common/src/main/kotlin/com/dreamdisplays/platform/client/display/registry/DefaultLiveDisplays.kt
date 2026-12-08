@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.core.display.DisplaySystem
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.storage.DisplayStorage
import com.dreamdisplays.platform.client.display.mapping.toDisplay
import com.dreamdisplays.platform.client.display.mapping.toFullDisplayData
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.render.conform.ConformingWorldMesh
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.runtime.Stores
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * [LiveDisplays] backed by the display system, the acoustics engine and
 * the display stores.
 */
class DefaultLiveDisplays : AbstractLiveDisplays() {
    private val displaySystem: DisplaySystem? get() = DreamServices.registry.getOrNull(ServiceKeys.DISPLAY_SYSTEM)
    private val awaitingReconfirm = ConcurrentHashMap<UUID, Long>()

    override fun recordScreen(displayScreen: DisplayScreen) {
        if (!screens.containsKey(displayScreen.uuid)) return
        displaySystem?.recordDisplay(displayScreen.toDisplay())
    }

    override fun registerScreen(displayScreen: DisplayScreen) {
        screens[displayScreen.uuid]?.unregister()

        val clientSettings = Stores.settings.getSettings(
            displayScreen.uuid,
            DisplayScreen.defaultVolume(),
        )
        displayScreen.volume = clientSettings.volume
        displayScreen.quality = VideoQuality.parse(clientSettings.quality)
        displayScreen.muted = clientSettings.muted
        displayScreen.acousticsEnabled = clientSettings.acousticsEnabled
        displayScreen.savedTimeNanos = clientSettings.savedTimeNanos

        DisplayStorage.getDisplayData(displayScreen.uuid)?.let { saved ->
            displayScreen.savedTimeNanos = saved.currentTimeNanos
        }

        screens[displayScreen.uuid] = displayScreen
        recordScreen(displayScreen)
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.registerSource(displayScreen.uuid)
    }

    override fun unregisterScreen(displayScreen: DisplayScreen) {
        ConformingWorldMesh.forget(displayScreen.uuid)
        if (displayScreen.virtual) {
            Stores.settings.remove(displayScreen.uuid)
        } else {
            unloadedScreens[displayScreen.uuid] = displayScreen.toFullDisplayData()
            Stores.settings.setSavedTimeNanos(displayScreen.uuid, displayScreen.currentTimeNanos)
        }
        screens.remove(displayScreen.uuid)
        displayScreen.unregister()
        displaySystem?.removeDisplay(DisplayId(displayScreen.uuid))
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.unregisterSource(displayScreen.uuid)
    }

    override fun unloadAll(reason: UnloadReason) {
        if (reason.carriesPopouts) unloadCarryingPopouts(dropCache = reason == UnloadReason.SERVER_SWITCH)
        else unloadEverything()
    }

    override fun markReconfirmed(displayId: UUID) {
        awaitingReconfirm.remove(displayId)
    }

    override fun tickReconfirm() {
        if (awaitingReconfirm.isEmpty()) return
        val now = System.currentTimeMillis()
        for ((displayId, deadline) in awaitingReconfirm.entries.toList()) {
            if (deadline > now) continue
            awaitingReconfirm.remove(displayId)
            screens[displayId]?.let { unregisterScreen(it) }
        }
    }

    override fun saveScreenData(displayScreen: DisplayScreen) {
        DisplayStorage.saveDisplayData(displayScreen.uuid, displayScreen.toFullDisplayData())
        Stores.settings.setSavedTimeNanos(displayScreen.uuid, displayScreen.currentTimeNanos)
    }

    override fun loadScreensForServer(serverId: String) {
        DisplayStorage.load(serverId, DisplayStorage.snapshot(serverId))
    }

    private fun unloadEverything() {
        val acoustics = DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)
        screens.values.forEach { it.unregister(); acoustics?.unregisterSource(it.uuid) }
        screens.clear()
        unloadedScreens.clear()
        awaitingReconfirm.clear()
        displaySystem?.clearDisplays()
    }

    private fun unloadCarryingPopouts(dropCache: Boolean) {
        val now = System.currentTimeMillis()
        val carried = mutableSetOf<UUID>()
        for (screen in screens.values.toList()) {
            if (screen.displayMode.isPoppedOut) {
                carried += screen.uuid
                awaitingReconfirm[screen.uuid] = now + RECONFIRM_GRACE_MS
            } else {
                unregisterScreen(screen)
            }
        }
        if (dropCache) unloadedScreens.clear() else unloadedScreens.keys.removeAll(carried)
        awaitingReconfirm.keys.retainAll(carried)
    }

    private companion object {
        const val RECONFIRM_GRACE_MS = 12_000L
    }
}
