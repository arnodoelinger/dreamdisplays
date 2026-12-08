package com.dreamdisplays.platform.client.network.packet

import com.dreamdisplays.core.protocol.common.packets.DreamPacket

/**
 * Reacts to one incoming client-bound packet type; registered through [Packets.register].
 */
fun interface PacketHandler<P : DreamPacket> {
    /**
     * Applies [packet].
     *
     * Runs on the network thread unless the handler hops itself.
     */
    fun handle(packet: P)
}
