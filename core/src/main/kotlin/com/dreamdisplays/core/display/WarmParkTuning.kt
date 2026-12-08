package com.dreamdisplays.core.display

/**
 * Budget constants for [WarmParkPolicy].
 */
data class WarmParkTuning(
    val defaultWarmLimit: Int,
    val maxAutoWarmLimit: Int,
    val demoteAfterMs: Long,
    val ttlMs: Long,
    val fullWarmRamBytes: Long,
    val fullWarmVramBytes: Long,
    val defaultReplayCacheBytes: Long,
    val replayCacheTiers: List<ReplayCacheTier>,
)
