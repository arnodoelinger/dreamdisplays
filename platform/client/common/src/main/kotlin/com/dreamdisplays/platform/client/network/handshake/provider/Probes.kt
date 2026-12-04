package com.dreamdisplays.platform.client.network.handshake.provider

internal const val PROBING = "probing"

internal fun probeInt(block: () -> Int): Int = runCatching(block).getOrDefault(0)

internal fun probeBool(block: () -> Boolean): Boolean = runCatching(block).getOrDefault(false)

internal fun probeString(default: String, block: () -> String): String =
    runCatching(block).getOrDefault(default).ifBlank { default }
