package com.dreamdisplays.core.display

/**
 * Replay-cache budget for systems with at least [minRamBytes] of RAM.
 */
data class ReplayCacheTier(val minRamBytes: Long, val budgetBytes: Long)
