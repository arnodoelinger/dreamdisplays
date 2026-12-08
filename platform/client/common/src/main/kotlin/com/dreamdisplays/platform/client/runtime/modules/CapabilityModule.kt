package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.core.capabilities.DefaultCapabilityNegotiationService
import com.dreamdisplays.platform.client.network.handshake.HandshakeChannel
import com.dreamdisplays.platform.client.network.handshake.LocalCapabilities

/**
 * Installs local capability detection and server capability negotiation
 * services.
 */
object CapabilityModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:client_capability"

    override fun install(context: ModuleContext) {
        val detector = LocalCapabilities
        val services = context.services
        services.register(ServiceKeys.CAPABILITIES, DefaultCapabilityNegotiationService(detector, HandshakeChannel))
    }
}
