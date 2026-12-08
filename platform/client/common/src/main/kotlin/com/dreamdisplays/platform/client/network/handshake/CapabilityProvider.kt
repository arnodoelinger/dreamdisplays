package com.dreamdisplays.platform.client.network.handshake

import com.dreamdisplays.core.protocol.common.packets.ClientHello

/**
 * Fills its part of the [ClientHello] the client sends in the handshake.
 */
fun interface CapabilityProvider {
    /**
     * @return [hello] with this provider's fields set.
     */
    fun contribute(hello: ClientHello): ClientHello
}
