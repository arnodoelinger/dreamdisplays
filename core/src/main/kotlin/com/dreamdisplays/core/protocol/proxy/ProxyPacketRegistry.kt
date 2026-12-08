@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.proxy

import com.dreamdisplays.core.protocol.PacketCodec
import com.dreamdisplays.core.protocol.proxy.packets.ProxyPacket
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Wire frame for the `dreamdisplays:proxy` channel: a type ID plus the encoded packet bytes.
 */
@Serializable
data class ProxyEnvelope(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val payload: ByteArray = ByteArray(0),
) {
    override fun equals(other: Any?): Boolean =
        other is ProxyEnvelope && type == other.type && payload.contentEquals(other.payload)

    override fun hashCode(): Int = 31 * type + payload.contentHashCode()
}

/**
 * Wraps [ProxyPacket]s into [ProxyEnvelope] frames for the `dreamdisplays:proxy` channel.
 */
object ProxyPacketRegistry {
    private val proto = ProtoBuf { encodeDefaults = false }
    private val codec = PacketCodec(
        ProxyPacketType.entries.toTypedArray(),
        proto,
    )

    fun encode(packet: ProxyPacket): ByteArray {
        val kind = codec.kindOf(packet)
        return proto.encodeToByteArray(ProxyEnvelope.serializer(), ProxyEnvelope(kind.id, codec.encodePayload(packet)))
    }

    fun decode(bytes: ByteArray): ProxyPacket? {
        val envelope = proto.decodeFromByteArray(ProxyEnvelope.serializer(), bytes)
        val kind = codec.kindOf(envelope.type) ?: return null
        return codec.decodePayload(kind, envelope.payload)
    }

    fun decode(bytes: ByteArray, inbound: ProxyPacketDirection): ProxyPacket? {
        val packet = decode(bytes) ?: return null
        val direction = directionOf(packet)
        require(direction == inbound || direction == ProxyPacketDirection.BIDIRECTIONAL) {
            "Proxy packet ${packet::class.simpleName} travels $direction; not acceptable inbound as $inbound."
        }
        return packet
    }

    fun directionOf(packet: ProxyPacket): ProxyPacketDirection = codec.kindOf(packet).direction
}
