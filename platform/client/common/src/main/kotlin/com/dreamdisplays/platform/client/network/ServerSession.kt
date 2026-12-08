package com.dreamdisplays.platform.client.network

import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import com.dreamdisplays.platform.client.network.packet.Packets
import com.dreamdisplays.platform.client.network.protocol.ProtocolRouter
import com.dreamdisplays.platform.client.runtime.ClientState

/**
 * The connected server's identity and per-server flags, reset on every disconnect.
 */
object ServerSession : ClientSystem("server-session", Stage.NETWORK) {
    override fun onWorldJoin(serverId: String) {
        ClientState.current.connectedServerId = serverId
    }

    override fun onWorldLeave() {
        ClientState.current.isPremium = false
        ClientState.current.isAdmin = false
        ClientState.current.connectedServerId = null
        ProtocolRouter.reset()
        Packets.current.reset()
    }
}
