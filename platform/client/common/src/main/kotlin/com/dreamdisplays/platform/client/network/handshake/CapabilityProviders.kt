package com.dreamdisplays.platform.client.network.handshake

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.runtime.extension.ExtensionPoint

/**
 * The [CapabilityProvider]s that build the handshake [ClientHello], applied
 * in order.
 */
interface CapabilityProviders : ExtensionPoint<CapabilityProvider> {
    /**
     * Runs every provider over [base].
     */
    fun contribute(base: ClientHello = ClientHello()): ClientHello

    companion object {
        val current: CapabilityProviders get() = DreamServices.registry.get(ServiceKeys.CAPABILITY_PROVIDERS)
    }
}
