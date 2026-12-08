package com.dreamdisplays.platform.client.network.protocol

import com.dreamdisplays.shared.protocol.PacketDirection
import com.dreamdisplays.core.protocol.common.PacketRegistry
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.platform.client.network.packet.Packets
import com.dreamdisplays.platform.client.network.legacy.LegacyServers
import org.slf4j.LoggerFactory

/**
 * Client-side protocol negotiation: speaks v2 only after the server has proven v2 support by
 * answering the blind [ClientHello] with a [ServerHello].
 */
object ProtocolRouter {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Volatile
    var v2Negotiated: Boolean = false; private set

    /**
     * Sends [packet] over v2; dropped until the server has negotiated v2.
     */
    fun send(packet: DreamPacket) {
        if (v2Negotiated) sendV2(packet)
        else logger.debug("Dropping {}: protocol v2 not negotiated.", packet::class.simpleName)
    }

    /**
     * Sends [packet] over the v2 channel unconditionally;
     * used for the blind hello bootstrap.
     */
    fun sendV2(packet: DreamPacket) {
        Packets.current.send(V2Payload(PacketRegistry.encode(packet)))
    }

    /**
     * Decodes and dispatches v2 envelope bytes; the first [ServerHello] flips
     * the v2 switch.
     */
    fun onV2Received(bytes: ByteArray) {
        val packet = runCatching { PacketRegistry.decode(bytes, PacketDirection.SERVER_TO_CLIENT) }
            .onFailure { logger.warn("Failed to decode v2 packet.", it) }
            .getOrNull() ?: return
        if (packet is ServerHello && !v2Negotiated) {
            v2Negotiated = true
            logger.info("Protocol v2 negotiated (server protocol ${packet.protocolVersion}).")
        }
        Packets.current.handle(packet)
    }

    /**
     * Resets negotiation state on disconnect.
     */
    fun reset() {
        v2Negotiated = false
        LegacyServers.reset()
    }
}
