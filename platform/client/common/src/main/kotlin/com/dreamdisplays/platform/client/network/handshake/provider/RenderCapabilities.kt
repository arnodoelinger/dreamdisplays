package com.dreamdisplays.platform.client.network.handshake.provider

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.core.render.RenderBackend
import com.dreamdisplays.core.render.ShaderBackend
import com.dreamdisplays.core.render.TextureUploadPath
import com.dreamdisplays.platform.client.network.handshake.CapabilityProvider
import com.dreamdisplays.platform.client.render.backend.RenderBackendCompat
import com.dreamdisplays.platform.client.render.backend.ShaderPackCompat

/**
 * Render backend, shader pack backend and texture upload path.
 */
object RenderCapabilities : CapabilityProvider {
    override fun contribute(hello: ClientHello): ClientHello = hello.copy(
        renderBackend = probeString(RenderBackend.UNKNOWN.wire) { RenderBackendCompat.backend().wire },
        shaderBackend = probeString(ShaderBackend.UNKNOWN.wire) { ShaderPackCompat.shaderBackend().wire },
        textureUploadPath = probeString(TextureUploadPath.UNKNOWN.wire) { RenderBackendCompat.textureUploadPath().wire },
    )
}
