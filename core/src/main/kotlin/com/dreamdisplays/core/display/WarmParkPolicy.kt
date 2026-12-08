package com.dreamdisplays.core.display

import com.dreamdisplays.core.capabilities.ClientMemoryInfo
import kotlin.math.max

/**
 * Adaptive budget for displays kept fully warm versus compressed into replay snapshots.
 */
class WarmParkPolicy(
    private val memory: ClientMemoryInfo,
    private val tuning: WarmParkTuning,
) {
    private val ramBudgetBytes: Long by lazy {
        val ram = memory.systemRamBytes
        if (ram > 0L) max(tuning.fullWarmRamBytes, ram / 20L)
        else tuning.fullWarmRamBytes * tuning.defaultWarmLimit
    }

    private val vramBudgetBytes: Long by lazy {
        val vram = memory.dedicatedVramBytes
        if (vram > 0L) max(tuning.fullWarmVramBytes, vram / 10L)
        else Long.MAX_VALUE
    }

    val replayCacheBudgetBytes: Long by lazy {
        val ram = memory.systemRamBytes
        if (ram <= 0L) tuning.defaultReplayCacheBytes
        else tuning.replayCacheTiers.firstOrNull { ram >= it.minRamBytes }?.budgetBytes
            ?: tuning.defaultReplayCacheBytes
    }

    val maxFullWarmDisplays: Int by lazy { autoWarmLimit() }
    val demoteAfterNanos: Long get() = tuning.demoteAfterMs * 1_000_000L
    val ttlNanos: Long get() = tuning.ttlMs * 1_000_000L

    /**
     * `true` if [candidate] can join [currentDormant] without exceeding the count, RAM, or VRAM budgets.
     * [textureBytes] gives a display's texture footprint.
     */
    fun <T> fits(currentDormant: Collection<T>, candidate: T, textureBytes: (T) -> Long): Boolean {
        if (maxFullWarmDisplays <= 0) return false
        if (currentDormant.size >= maxFullWarmDisplays) return false
        val ram = currentDormant.sumOf { fullWarmRamBytes(textureBytes(it)) } + fullWarmRamBytes(textureBytes(candidate))
        val vram = currentDormant.sumOf { fullWarmVramBytes(textureBytes(it)) } + fullWarmVramBytes(textureBytes(candidate))
        return ram <= ramBudgetBytes && vram <= vramBudgetBytes
    }

    private fun fullWarmRamBytes(textureBytes: Long): Long = tuning.fullWarmRamBytes + (textureBytes / 2L)

    private fun fullWarmVramBytes(textureBytes: Long): Long = max(textureBytes, tuning.fullWarmVramBytes)

    private fun autoWarmLimit(): Int {
        val ramLimit = if (memory.systemRamBytes > 0L) {
            ((memory.systemRamBytes / 20L) / tuning.fullWarmRamBytes).toInt()
        } else {
            tuning.defaultWarmLimit
        }
        val vramLimit = if (memory.dedicatedVramBytes > 0L) {
            ((memory.dedicatedVramBytes / 10L) / tuning.fullWarmVramBytes).toInt()
        } else {
            Int.MAX_VALUE
        }
        return minOf(ramLimit.coerceAtLeast(1), vramLimit.coerceAtLeast(1), tuning.maxAutoWarmLimit)
    }
}
