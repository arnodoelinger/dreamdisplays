@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.protobuf.ProtoBuf

/**
 * Looks up the [PacketKind] of a message and encodes or decodes its payload.
 */
class PacketCodec<P : Any, D, K : PacketKind<P, D>>(
    kinds: Array<K>,
    private val proto: ProtoBuf,
) {
    private val byId = kinds.associateBy { it.id }
    private val byClass = kinds.associateBy { it.packetClass }

    init {
        require(byId.size == kinds.size) { "Duplicate packet type IDs." }
        require(byClass.size == kinds.size) { "Duplicate packet classes." }
    }

    fun kindOf(id: Int): K? = byId[id]

    fun kindOf(packet: P): K =
        byClass[packet::class] ?: error("Unregistered packet type: ${packet::class.simpleName}.")

    fun encodePayload(packet: P): ByteArray = proto.encodeToByteArray(serializerOf(kindOf(packet)), packet)

    fun decodePayload(kind: K, bytes: ByteArray): P = proto.decodeFromByteArray(serializerOf(kind), bytes)

    @Suppress("UNCHECKED_CAST")
    private fun serializerOf(kind: K): KSerializer<P> = kind.serializer as KSerializer<P>
}
