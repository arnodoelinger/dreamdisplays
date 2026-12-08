package com.dreamdisplays.platform.client.network.protocol

import com.dreamdisplays.platform.client.compat.minecraft.resource.identifier
import com.dreamdisplays.core.protocol.proxy.ProxyPacketRegistry
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.compat.minecraft.network.CustomPacketPayload
import com.dreamdisplays.platform.client.compat.minecraft.network.PayloadType
import com.dreamdisplays.platform.client.compat.minecraft.network.RegistryFriendlyByteBuf
import com.dreamdisplays.platform.client.compat.minecraft.network.StreamCodec
import com.dreamdisplays.platform.client.compat.minecraft.resource.Identifier

/**
 * Minecraft payload wrapper.
 */
data class ProxyPayload(val bytes: ByteArray) : CustomPacketPayload {
    override fun type(): PayloadType<out CustomPacketPayload> = TYPE

    override fun equals(other: Any?): Boolean = other is ProxyPayload && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = bytes.contentHashCode()

    companion object {
        const val CHANNEL: String = "${DreamDisplaysInit.MOD_ID}:proxy"

        val TYPE: PayloadType<ProxyPayload> =
            PayloadType(identifier(DreamDisplaysInit.MOD_ID, "proxy"))

        val CODEC: StreamCodec<RegistryFriendlyByteBuf, ProxyPayload> = StreamCodec.of(
            { buf, payload -> buf.writeBytes(payload.bytes) },
            { buf -> ProxyPayload(ByteArray(buf.readableBytes()).also(buf::readBytes)) },
        )
    }
}
