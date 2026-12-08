package com.dreamdisplays.platform.client.network.packet.handler

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.protocol.common.packets.ClearCache
import com.dreamdisplays.core.protocol.common.packets.DisplayDelete
import com.dreamdisplays.core.storage.DisplayStorage
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.network.packet.PacketHandler
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import org.slf4j.LoggerFactory
import java.util.UUID

/**
 * Built-in handlers that drop displays from memory and saved data.
 */
object DisplayRemovalHandlers {
    private val logger = LoggerFactory.getLogger(javaClass)

    val Delete = PacketHandler<DisplayDelete> { packet ->
        forget(packet.id)
        logger.info("Display deleted and removed from saved data: ${packet.id}.")
    }

    val Clear = PacketHandler<ClearCache> { packet ->
        packet.ids.forEach { uuid ->
            forget(uuid)
            DreamServices.registry.getOrNull(ServiceKeys.DISPLAY_SYSTEM)?.removeDisplay(DisplayId(uuid))
        }
    }

    private fun forget(uuid: UUID) {
        val displays = LiveDisplays.current
        displays.screens[uuid]?.let { displays.unregisterScreen(it) }
        displays.unloadedScreens.remove(uuid)
        DisplayStorage.removeDisplay(uuid)
    }
}
