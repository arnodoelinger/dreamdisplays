package com.dreamdisplays.core.protocol

import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 * One message type on a wire channel.
 */
interface PacketKind<P : Any, D> {
    val id: Int
    val packetClass: KClass<out P>
    val direction: D
    val serializer: KSerializer<out P>
}
