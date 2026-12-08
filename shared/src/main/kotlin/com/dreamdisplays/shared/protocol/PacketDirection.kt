package com.dreamdisplays.shared.protocol

/**
 * The direction a packet is allowed to travel. Registry metadata used for send-side
 * validation; never serialized.
 */
enum class PacketDirection {
    CLIENT_TO_SERVER,
    SERVER_TO_CLIENT,
    BIDIRECTIONAL,
}
