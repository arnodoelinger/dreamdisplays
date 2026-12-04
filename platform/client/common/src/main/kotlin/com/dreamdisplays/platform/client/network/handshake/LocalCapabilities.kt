package com.dreamdisplays.platform.client.network.handshake

import com.dreamdisplays.api.media.stream.SupportedCodec
import com.dreamdisplays.core.capabilities.ClientCapabilityDetector
import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.media.player.process.HwAccelBackend
import com.dreamdisplays.platform.client.ui.VideoPopoutWindow

/**
 * [ClientCapabilityDetector] whose [ClientHello] is built by
 * the registered [CapabilityProviders].
 */
object LocalCapabilities : ClientCapabilityDetector {
    override val maxTextureSize: Int = 8192

    override val probesFinished: Boolean get() = NativeMedia.probesFinished

    override val supportsPopout: Boolean get() = VideoPopoutWindow.isAvailable

    override val supportsHardwareDecode: Boolean get() = HwAccelBackend.detectDefault() != HwAccelBackend.NONE

    override val supportedCodecs: List<SupportedCodec> = SupportedCodec.advertised

    override fun detect(): ClientHello = CapabilityProviders.current.contribute()
}
