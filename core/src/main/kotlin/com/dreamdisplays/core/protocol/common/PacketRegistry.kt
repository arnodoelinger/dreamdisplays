@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.common

import com.dreamdisplays.core.protocol.PacketCodec
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.shared.protocol.PacketDirection
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Wire frame for the `dreamdisplays:v2` channel: a type ID plus the encoded packet bytes.
 */
@Serializable
data class Envelope(
    @ProtoNumber(1) val type: Int = 0,
    @ProtoNumber(2) val payload: ByteArray = ByteArray(0),
) {
    override fun equals(other: Any?): Boolean =
        other is Envelope && type == other.type && payload.contentEquals(other.payload)

    override fun hashCode(): Int = 31 * type + payload.contentHashCode()
}

/**
 * Wraps [DreamPacket]s into [Envelope] frames for the `dreamdisplays:v2` channel.
 */
object PacketRegistry {
    private val proto = ProtoBuf { encodeDefaults = false }
    private val codec = PacketCodec(PacketType.entries.toTypedArray(), proto)

    fun encode(packet: DreamPacket): ByteArray {
        val kind = codec.kindOf(packet)
        return proto.encodeToByteArray(Envelope.serializer(), Envelope(kind.id, codec.encodePayload(packet)))
    }

    fun decode(bytes: ByteArray): DreamPacket? {
        val envelope = proto.decodeFromByteArray(Envelope.serializer(), bytes)
        val kind = codec.kindOf(envelope.type) ?: return null
        return codec.decodePayload(kind, envelope.payload)
    }

    fun decode(bytes: ByteArray, inbound: PacketDirection): DreamPacket? {
        val packet = decode(bytes) ?: return null
        val direction = directionOf(packet)
        require(direction == inbound || direction == PacketDirection.BIDIRECTIONAL) {
            "Packet ${packet::class.simpleName} travels $direction; not acceptable inbound as $inbound."
        }
        return packet
    }

    fun directionOf(packet: DreamPacket): PacketDirection = codec.kindOf(packet).direction

    val schemaDescriptors: List<SerialDescriptor>
        get() = PacketType.entries.map { it.serializer.descriptor }
}
