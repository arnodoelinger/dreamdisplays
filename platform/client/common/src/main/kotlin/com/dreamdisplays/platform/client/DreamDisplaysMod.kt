package com.dreamdisplays.platform.client

import com.dreamdisplays.platform.client.compat.minecraft.network.CustomPacketPayload

/**
 * Custom packet sender.
 */
fun interface DreamDisplaysMod {
    /**
     * Sends [packet] to the connected server over the platform's networking.
     */
    fun sendPacket(packet: CustomPacketPayload)
}
