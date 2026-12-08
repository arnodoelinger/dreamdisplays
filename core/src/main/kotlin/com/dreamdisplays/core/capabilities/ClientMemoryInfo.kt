package com.dreamdisplays.core.capabilities

import kotlin.math.ceil

/**
 * Process-stable memory facts used by client capability reporting
 * and warm-display budgeting.
 */
data class ClientMemoryInfo(
    val systemRamBytes: Long,
    val maxJvmMemoryBytes: Long,
    val dedicatedVramBytes: Long,
) {
    val systemRamMb: Int get() = bytesToMb(systemRamBytes)
    val maxJvmMemoryMb: Int get() = bytesToMb(maxJvmMemoryBytes)
    val dedicatedVramMb: Int get() = bytesToMb(dedicatedVramBytes)

    private fun bytesToMb(bytes: Long): Int = if (bytes <= 0L) 0 else ceil(bytes / (1024.0 * 1024.0)).toInt()
}
