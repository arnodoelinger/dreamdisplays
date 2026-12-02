package com.dreamdisplays.platform.client.managers

import com.dreamdisplays.platform.client.core.ClientServices

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.services.DisplaySystem
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.core.services.DisplayStorage
import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.Mod
import com.dreamdisplays.platform.client.capabilities.CapabilityNegotiationService
import com.dreamdisplays.platform.client.core.DreamServices
import com.dreamdisplays.platform.client.displays.DisplayRegistry
//? if >=1.20.5 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
//?} else
/*import com.dreamdisplays.platform.client.net.compat.CustomPacketPayload*/
import org.slf4j.LoggerFactory

/**
 * Single client-side dispatcher for incoming [DreamPacket]s and the
 * raw payload sender bound to the platform [Mod] implementation.
 */
object ClientPacketManager {
    private val logger = LoggerFactory.getLogger(javaClass)
    private lateinit var mod: Mod

    /** The latest applied [ServerHello]. */
    @Volatile
    var serverSnapshot: ServerHello = ServerHello(); private set

    /** Binds the platform [Mod] used to send packets. */
    fun bind(mod: Mod) {
        this.mod = mod
    }

    /** Sends a raw payload through the platform networking implementation. */
    fun send(packet: CustomPacketPayload) {
        mod.sendPacket(packet)
    }

    /** Applies an incoming packet to the client state; non-client-bound packets are ignored. */
    fun handle(packet: DreamPacket) {
        when (packet) {
            is ServerHello -> applyServerHello(packet)
            is SetDisplaysEnabled -> applyDisplaysEnabled(packet.enabled)
            is DisplayInfo -> DisplayLifecycleManager.handleInfoPacket(packet)
            is DisplaySync -> DisplayRegistry.screens[packet.id]?.let {
                it.updateData(packet)
                DisplayRegistry.recordScreen(it)
            }

            is WatchPartyState -> DisplayRegistry.screens[packet.id]?.let {
                it.updateWatchParty(packet)
                DisplayRegistry.recordScreen(it)
            }

            is FullscreenState -> FullscreenController.handle(packet)
            is RemotePlaybackToggle -> DisplayRegistry.screens[packet.id]?.setPaused(packet.paused)
            is DisplayDelete -> handleDelete(packet)
            is ClearCache -> handleClearCache(packet)
            else -> logger.debug("Ignoring non-client-bound packet {}.", packet::class.simpleName)
        }
    }

    private fun applyServerHello(packet: ServerHello) {
        serverSnapshot = packet
        ClientStateManager.isPremium = packet.isPremium
        ClientStateManager.isAdmin = packet.isAdmin
        ClientStateManager.isReportingEnabled = packet.isReportingEnabled
        DreamServices.registry.getOrNull(ClientServices.CAPABILITIES)
            ?.onServerCapabilities(packet)
        Initializer.sendPacket(SetDisplaysEnabled(ClientStateManager.displaysEnabled))
    }

    private fun applyDisplaysEnabled(enabled: Boolean) {
        ClientStateManager.displaysEnabled = enabled
        ClientStateManager.config.displaysEnabled = enabled
        ClientStateManager.config.save()
    }

    private fun handleDelete(packet: DisplayDelete) {
        DisplayRegistry.screens[packet.id]?.let { DisplayRegistry.unregisterScreen(it) }
        DisplayRegistry.unloadedScreens.remove(packet.id)
        DisplayStorage.removeDisplay(packet.id)
        logger.info("Display deleted and removed from saved data: ${packet.id}.")
    }

    private fun handleClearCache(packet: ClearCache) {
        packet.ids.forEach { uuid ->
            DisplayRegistry.screens[uuid]?.let { DisplayRegistry.unregisterScreen(it) }
            DisplayRegistry.unloadedScreens.remove(uuid)
            DreamServices.registry.getOrNull(ClientServices.DISPLAY_SYSTEM)?.removeDisplay(DisplayId(uuid))
            DisplayStorage.removeDisplay(uuid)
        }
    }

    /** Resets per-server negotiation state on disconnect. */
    fun reset() {
        serverSnapshot = ServerHello()
        FullscreenController.reset()
    }
}
