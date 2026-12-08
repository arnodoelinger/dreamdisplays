package com.dreamdisplays.core.capabilities

import com.dreamdisplays.core.protocol.common.packets.ClientHello

/**
 * Outbound channel for capability handshakes.
 */
interface CapabilityTransport {
    /**
     * Sends the v2 [ClientHello] to the server.
     */
    fun sendHello(hello: ClientHello)

    /**
     * Sends the v1 version probe that only v1-only servers answer.
     */
    fun sendLegacyProbe(modVersion: String)
}
