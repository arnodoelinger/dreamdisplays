package com.dreamdisplays.platform.client.core.modules

import com.dreamdisplays.platform.client.core.ClientServices

import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.core.capabilities.DefaultCapabilityNegotiationService
import com.dreamdisplays.platform.client.capabilities.ProtocolCapabilityTransport
import com.dreamdisplays.platform.client.capabilities.MinecraftClientCapabilityDetector

/** Installs local capability detection and server capability negotiation services. */
object ClientCapabilityModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:client_capability"

    override fun install(context: ModuleContext) {
        val detector = MinecraftClientCapabilityDetector
        val services = context.services
        services.register(ClientServices.CAPABILITY_DETECTOR, detector)
        services.register(ClientServices.CAPABILITIES, DefaultCapabilityNegotiationService(detector, ProtocolCapabilityTransport))
    }
}
