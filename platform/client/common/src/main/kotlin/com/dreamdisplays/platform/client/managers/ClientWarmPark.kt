package com.dreamdisplays.platform.client.managers

import com.dreamdisplays.core.display.ReplayCacheTier
import com.dreamdisplays.core.display.WarmParkPolicy
import com.dreamdisplays.core.display.WarmParkTuning
import com.dreamdisplays.platform.client.capabilities.ClientMemoryProbe

private const val MIB = 1024L * 1024L
private const val GIB = 1024L * MIB

private val CLIENT_WARM_PARK_TUNING = WarmParkTuning(
    defaultWarmLimit = 8,
    maxAutoWarmLimit = 12,
    demoteAfterMs = 15_000L,
    ttlMs = 60_000L,
    fullWarmRamBytes = 96L * MIB,
    fullWarmVramBytes = 8L * MIB,
    defaultReplayCacheBytes = 512L * MIB,
    replayCacheTiers = [
        ReplayCacheTier(minRamBytes = 32L * GIB, budgetBytes = 2L * GIB),
        ReplayCacheTier(minRamBytes = 24L * GIB, budgetBytes = 1L * GIB),
        ReplayCacheTier(minRamBytes = 16L * GIB, budgetBytes = 768L * MIB),
        ReplayCacheTier(minRamBytes = 8L * GIB, budgetBytes = 512L * MIB),
        ReplayCacheTier(minRamBytes = 4L * GIB, budgetBytes = 256L * MIB),
        ReplayCacheTier(minRamBytes = 1L, budgetBytes = 128L * MIB),
    ],
)

/** Client warm-display policy, built from the probed memory on first use. */
object ClientWarmPark {
    val policy: WarmParkPolicy by lazy { WarmParkPolicy(ClientMemoryProbe.detected, CLIENT_WARM_PARK_TUNING) }
}
