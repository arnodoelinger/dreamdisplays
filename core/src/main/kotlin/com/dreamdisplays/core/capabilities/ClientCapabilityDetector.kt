package com.dreamdisplays.core.capabilities

import com.dreamdisplays.api.media.stream.SupportedCodec
import com.dreamdisplays.core.protocol.common.packets.ClientHello

/**
 * Detects the capabilities of the client device.
 */
interface ClientCapabilityDetector {
    val supportsPopout: Boolean
    val supportsHardwareDecode: Boolean
    val maxTextureSize: Int
    val probesFinished: Boolean
    val supportedCodecs: List<SupportedCodec>

    /**
     * @return the detected capabilities as a [ClientHello].
     */
    fun detect(): ClientHello
}
