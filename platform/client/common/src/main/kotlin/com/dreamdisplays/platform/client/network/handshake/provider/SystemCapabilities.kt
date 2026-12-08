package com.dreamdisplays.platform.client.network.handshake.provider

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.platform.client.feature.warmpark.WarmPark
import com.dreamdisplays.platform.client.network.handshake.CapabilityProvider
import com.dreamdisplays.platform.client.platform.MemoryProbe
import java.time.Instant
import java.time.ZoneId

/**
 * Memory, warm-display limit and the local time zone offset.
 */
object SystemCapabilities : CapabilityProvider {
    override fun contribute(hello: ClientHello): ClientHello {
        val memory = MemoryProbe.detected
        return hello.copy(
            systemRamMb = memory.systemRamMb,
            maxJvmMemoryMb = memory.maxJvmMemoryMb,
            dedicatedVramMb = memory.dedicatedVramMb,
            warmDisplayLimit = WarmPark.current.policy.maxFullWarmDisplays,
            timeZoneOffsetMinutes = probeInt { ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60 },
        )
    }
}
