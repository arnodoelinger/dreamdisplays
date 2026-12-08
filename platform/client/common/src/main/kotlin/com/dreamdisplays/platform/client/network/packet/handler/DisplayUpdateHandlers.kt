package com.dreamdisplays.platform.client.network.packet.handler

import com.dreamdisplays.core.protocol.common.packets.DisplaySync
import com.dreamdisplays.core.protocol.common.packets.RemotePlaybackToggle
import com.dreamdisplays.core.protocol.common.packets.WatchPartyState
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.network.packet.PacketHandler

/**
 * Built-in handlers that update a loaded display in place.
 */
object DisplayUpdateHandlers {
    val Sync = PacketHandler<DisplaySync> { packet ->
        val displays = LiveDisplays.current
        displays.screens[packet.id]?.let {
            it.updateData(packet)
            displays.recordScreen(it)
        }
    }

    val WatchParty = PacketHandler<WatchPartyState> { packet ->
        val displays = LiveDisplays.current
        displays.screens[packet.id]?.let {
            it.updateWatchParty(packet)
            displays.recordScreen(it)
        }
    }

    val RemoteToggle = PacketHandler<RemotePlaybackToggle> { packet ->
        LiveDisplays.current.screens[packet.id]?.setPaused(packet.paused)
    }
}
