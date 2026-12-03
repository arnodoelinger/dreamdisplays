package com.dreamdisplays.platform.client.capabilities

import com.dreamdisplays.core.capabilities.CapabilityTransport
import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.platform.client.net.ProtocolRouter
import com.dreamdisplays.platform.client.net.legacy.LegacyDetector

/** [CapabilityTransport] over the platform's v2 router and v1 legacy probe. */
object ProtocolCapabilityTransport : CapabilityTransport {
    override fun sendHello(hello: ClientHello) = ProtocolRouter.sendV2(hello)

    override fun sendLegacyProbe(modVersion: String) = LegacyDetector.sendProbe(modVersion)
}
