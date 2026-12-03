package com.dreamdisplays.platform.client.net

import com.dreamdisplays.platform.client.utils.identifier
import com.dreamdisplays.core.protocol.proxy.ProxyPacketRegistry
import com.dreamdisplays.platform.client.Initializer
//? if >=1.20.5 {
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
//?} else
/*import com.dreamdisplays.platform.client.net.compat.RegistryFriendlyByteBuf
import com.dreamdisplays.platform.client.net.compat.StreamCodec
import com.dreamdisplays.platform.client.net.compat.CustomPacketPayload*/
//? if >=1.21.11 {
import net.minecraft.resources.Identifier

//?} else
/*import net.minecraft.resources.ResourceLocation as Identifier*/

/**
 * Minecraft payload wrapper.
 */
data class ProxyPayload(val bytes: ByteArray) : CustomPacketPayload {
    override fun type(): CustomPacketPayload.Type<out CustomPacketPayload> = TYPE

    override fun equals(other: Any?): Boolean = other is ProxyPayload && bytes.contentEquals(other.bytes)

    override fun hashCode(): Int = bytes.contentHashCode()

    companion object {
        const val CHANNEL: String = "${Initializer.MOD_ID}:proxy"

        val TYPE: CustomPacketPayload.Type<ProxyPayload> =
            CustomPacketPayload.Type(identifier(Initializer.MOD_ID, "proxy"))

        val CODEC: StreamCodec<RegistryFriendlyByteBuf, ProxyPayload> = StreamCodec.of(
            { buf, payload -> buf.writeBytes(payload.bytes) },
            { buf -> ProxyPayload(ByteArray(buf.readableBytes()).also(buf::readBytes)) },
        )
    }
}
