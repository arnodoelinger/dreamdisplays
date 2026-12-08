package com.dreamdisplays.platform.client.network.handshake.provider

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.media.player.process.HwAccelBackend
import com.dreamdisplays.platform.client.network.handshake.CapabilityProvider

/**
 * Hardware decoding and the native / LAV backends, with why they are missing.
 */
object MediaCapabilities : CapabilityProvider {
    override fun contribute(hello: ClientHello): ClientHello {
        val hwAccel = HwAccelBackend.detectDefault()
        val probed = probeBool { NativeMedia.probesFinished }
        val nativeAvailable = probed && probeBool { NativeMedia.isAvailable }
        val lavAvailable = probed && probeBool { NativeMedia.lavAvailable }
        return hello.copy(
            supportsHardwareDecode = hwAccel != HwAccelBackend.NONE,
            hwAccelBackend = hwAccel.name.lowercase(),
            nativeBackendAvailable = nativeAvailable,
            nativeRgbaFramesEnabled = nativeAvailable,
            nativeYuvGpuEnabled = nativeAvailable,
            lavAvailable = lavAvailable,
            lavInProcessEnabled = lavAvailable,
            nativeUnavailableReason = reason(nativeAvailable, probed) { NativeMedia.unavailableReason },
            lavUnavailableReason = reason(lavAvailable, probed) { NativeMedia.lavUnavailableReason },
        )
    }

    private fun reason(available: Boolean, probed: Boolean, read: () -> String): String = when {
        available -> ""
        !probed -> PROBING
        else -> probeString("unknown") { read().ifBlank { "unknown" } }
    }
}
