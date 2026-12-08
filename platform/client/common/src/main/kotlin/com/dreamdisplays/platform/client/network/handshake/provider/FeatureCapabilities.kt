package com.dreamdisplays.platform.client.network.handshake.provider

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.platform.client.network.handshake.CapabilityProvider
import com.dreamdisplays.platform.client.network.handshake.LocalCapabilities

/**
 * Popout, PiP, audio, texture size and codec support.
 */
object FeatureCapabilities : CapabilityProvider {
    override fun contribute(hello: ClientHello): ClientHello = hello.copy(
        supportsPopout = LocalCapabilities.supportsPopout,
        supportsHighResolution = LocalCapabilities.maxTextureSize >= 4096,
        maxTextureSize = LocalCapabilities.maxTextureSize,
        supportedCodecs = LocalCapabilities.supportedCodecs.map { it.wire },
        supportsPip = true,
        supportsAudio = true,
    )
}
