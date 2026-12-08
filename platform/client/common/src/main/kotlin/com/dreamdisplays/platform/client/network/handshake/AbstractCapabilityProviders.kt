package com.dreamdisplays.platform.client.network.handshake

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.platform.client.runtime.extension.AbstractExtensionPoint
import org.slf4j.LoggerFactory

/**
 * [CapabilityProviders] fold that skips a failing provider instead of failing
 * the handshake.
 */
abstract class AbstractCapabilityProviders : AbstractExtensionPoint<CapabilityProvider>(), CapabilityProviders {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun contribute(base: ClientHello): ClientHello = extensions.fold(base) { hello, provider ->
        runCatching { provider.contribute(hello) }
            .onFailure { logger.warn("Capability provider {} failed.", provider.javaClass.name, it) }
            .getOrDefault(hello)
    }
}
