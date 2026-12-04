//? if >=1.20.5 {
package com.dreamdisplays.platform.client.compat.minecraft.network

typealias CustomPacketPayload = net.minecraft.network.protocol.common.custom.CustomPacketPayload

typealias RegistryFriendlyByteBuf = net.minecraft.network.RegistryFriendlyByteBuf

typealias StreamCodec<B, V> = net.minecraft.network.codec.StreamCodec<B, V>

typealias PayloadType<T> = net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<T>
//?}
