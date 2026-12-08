package com.dreamdisplays.platform.client.network.packet

import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.platform.client.DreamDisplaysMod
import com.dreamdisplays.platform.client.compat.minecraft.network.CustomPacketPayload
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * [Packets] handler table keyed by packet class, plus the bound sender.
 */
abstract class AbstractPackets : Packets {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val handlers = ConcurrentHashMap<Class<*>, CopyOnWriteArrayList<PacketHandler<*>>>()
    private lateinit var mod: DreamDisplaysMod

    @Volatile
    final override var serverSnapshot: ServerHello = ServerHello(); protected set

    override fun bind(mod: DreamDisplaysMod) {
        this.mod = mod
    }

    override fun send(packet: CustomPacketPayload) {
        mod.sendPacket(packet)
    }

    override fun <P : DreamPacket> register(type: Class<P>, handler: PacketHandler<P>): AutoCloseable {
        val list = handlers.computeIfAbsent(type) { CopyOnWriteArrayList() }
        list += handler
        return AutoCloseable { list -= handler }
    }

    @Suppress("UNCHECKED_CAST")
    override fun handle(packet: DreamPacket) {
        val list = handlers[packet.javaClass]
        if (list.isNullOrEmpty()) {
            logger.debug("Ignoring non-client-bound packet {}.", packet::class.simpleName)
            return
        }
        list.forEach { (it as PacketHandler<DreamPacket>).handle(packet) }
    }

    override fun reset() {
        serverSnapshot = ServerHello()
    }
}
