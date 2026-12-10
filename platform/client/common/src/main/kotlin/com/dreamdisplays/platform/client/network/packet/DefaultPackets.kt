package com.dreamdisplays.platform.client.network.packet

import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.ClearCache
import com.dreamdisplays.core.protocol.common.packets.DisplayDelete
import com.dreamdisplays.core.protocol.common.packets.DisplayInfo
import com.dreamdisplays.core.protocol.common.packets.DisplaySync
import com.dreamdisplays.core.protocol.common.packets.FullscreenState
import com.dreamdisplays.core.protocol.common.packets.RemotePlaybackToggle
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.core.protocol.common.packets.SetDisplaysEnabled
import com.dreamdisplays.core.protocol.common.packets.WatchPartyState
import com.dreamdisplays.platform.client.display.registry.DisplayLoader
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenSessions
import com.dreamdisplays.platform.client.network.packet.handler.DisplayRemovalHandlers
import com.dreamdisplays.platform.client.network.packet.handler.DisplayUpdateHandlers
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.ui.AdminScreen

/**
 * [Packets] with the built-in handlers for every client-bound packet.
 */
class DefaultPackets : AbstractPackets() {
    init {
        on<ServerHello> { serverSnapshot = it; ClientState.current.applyServerHello(it) }
        on<SetDisplaysEnabled> { ClientState.current.applyDisplaysEnabled(it.enabled) }
        on<DisplayInfo> { DisplayLoader.current.handleInfoPacket(it) }
        on<DisplaySync>(DisplayUpdateHandlers.Sync)
        on<WatchPartyState>(DisplayUpdateHandlers.WatchParty)
        on<RemotePlaybackToggle>(DisplayUpdateHandlers.RemoteToggle)
        on<FullscreenState> { FullscreenSessions.current.handle(it) }
        on<DisplayDelete>(DisplayRemovalHandlers.Delete)
        on<ClearCache>(DisplayRemovalHandlers.Clear)
        on<AdminDisplayList> { AdminScreen.handle(it) }
    }

    override fun reset() {
        super.reset()
        FullscreenSessions.current.reset()
    }
}
