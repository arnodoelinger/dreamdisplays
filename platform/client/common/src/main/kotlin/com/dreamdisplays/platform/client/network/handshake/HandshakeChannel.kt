package com.dreamdisplays.platform.client.network.handshake

import com.dreamdisplays.platform.client.network.protocol.ProtocolRouter
import com.dreamdisplays.core.capabilities.CapabilityTransport
import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.platform.client.network.legacy.LegacyServers

/**
 * [CapabilityTransport] over the platform's v2 router and v1 legacy probe.
 */
object HandshakeChannel : CapabilityTransport {
    override fun sendHello(hello: ClientHello) = ProtocolRouter.sendV2(hello)

    override fun sendLegacyProbe(modVersion: String) = LegacyServers.sendProbe(modVersion)
}
