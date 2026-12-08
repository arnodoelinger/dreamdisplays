package com.dreamdisplays.platform.client.network.packet

import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.platform.client.DreamDisplaysMod
import com.dreamdisplays.platform.client.compat.minecraft.network.CustomPacketPayload
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys

/**
 * Client packet hub: sends raw payloads and dispatches incoming [DreamPacket]s
 * to [PacketHandler]s.
 */
interface Packets {
    val serverSnapshot: ServerHello

    /**
     * Binds the platform [DreamDisplaysMod] used to send packets.
     */
    fun bind(mod: DreamDisplaysMod)

    /**
     * Sends a raw payload through the platform networking implementation.
     */
    fun send(packet: CustomPacketPayload)

    /**
     * Adds [handler] for packets of exactly [type]; closing the result removes it.
     */
    fun <P : DreamPacket> register(type: Class<P>, handler: PacketHandler<P>): AutoCloseable

    /**
     * Runs every handler registered for the type of [packet].
     */
    fun handle(packet: DreamPacket)

    /**
     * Drops per-server negotiation state on disconnect.
     */
    fun reset()

    companion object {
        val current: Packets get() = DreamServices.registry.get(ServiceKeys.PACKETS)
    }
}

/**
 * `Kotlin` shorthand for [Packets.register].
 */
inline fun <reified P : DreamPacket> Packets.on(handler: PacketHandler<P>): AutoCloseable =
    register(P::class.java, handler)
