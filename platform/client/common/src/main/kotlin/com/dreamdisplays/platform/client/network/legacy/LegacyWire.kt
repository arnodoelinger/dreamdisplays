package com.dreamdisplays.platform.client.network.legacy

import com.dreamdisplays.platform.client.compat.minecraft.resource.identifier
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.compat.minecraft.network.CustomPacketPayload
import com.dreamdisplays.platform.client.compat.minecraft.network.PayloadType
import com.dreamdisplays.platform.client.compat.minecraft.network.RegistryFriendlyByteBuf
import com.dreamdisplays.platform.client.compat.minecraft.network.StreamCodec
import com.dreamdisplays.platform.client.compat.minecraft.resource.Identifier

/**
 * The only protocol-v1 wire formats left, kept purely to detect outdated peers.
 */
object LegacyWire {
    private fun <T : CustomPacketPayload> createType(path: String): PayloadType<T> =
        PayloadType(identifier(DreamDisplaysInit.MOD_ID, path))

    /**
     * Serverbound v1 handshake; sent by every client so v1-only servers
     * reveal themselves.
     */
    data class Version(val version: String) : CustomPacketPayload {
        override fun type(): PayloadType<out CustomPacketPayload> = PACKET_ID

        companion object {
            val PACKET_ID: PayloadType<Version> = createType("version")
            val PACKET_CODEC: StreamCodec<RegistryFriendlyByteBuf, Version> = StreamCodec.of(
                { buf, packet -> buf.writeUtf(packet.version) },
                { buf -> Version(buf.readUtf()) }
            )
        }
    }

    /**
     * Clientbound v1 reply that only v1-only servers still send;
     * its arrival marks the server outdated.
     */
    data class Premium(val premium: Boolean) : CustomPacketPayload {
        override fun type(): PayloadType<out CustomPacketPayload> = PACKET_ID

        companion object {
            val PACKET_ID: PayloadType<Premium> = createType("premium")
            val PACKET_CODEC: StreamCodec<RegistryFriendlyByteBuf, Premium> = StreamCodec.of(
                { buf, packet -> buf.writeBoolean(packet.premium) },
                { buf -> Premium(buf.readBoolean()) }
            )
        }
    }
}
