package com.dreamdisplays.platform.proxy

import java.util.concurrent.ConcurrentHashMap

/**
 * Rate-limits the "forged proxy message" warning.
 */
object ForgedMessageWarnings {
    private const val WINDOW_MS = 60_000L
    private const val PRUNE_ABOVE = 1_000
    private val lastWarnedMs = ConcurrentHashMap<String, Long>()

    /**
     * Whether to log a warning for [sender] now; at most once per minute
     * per sender.
     */
    fun shouldWarn(sender: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastWarnedMs.size > PRUNE_ABOVE) lastWarnedMs.entries.removeIf { nowMs - it.value >= WINDOW_MS }
        var warn = false
        lastWarnedMs.compute(sender) { _, last ->
            if (last == null || nowMs - last >= WINDOW_MS) {
                warn = true
                nowMs
            } else {
                last
            }
        }
        return warn
    }
}
