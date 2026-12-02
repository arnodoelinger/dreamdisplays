package com.dreamdisplays.core.server.managers

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import java.util.concurrent.TimeUnit

/**
 * Cooldown gate for client-triggered actions that are cheap individually
 * but costly in aggregate.
 */
class ActionThrottle(maxEntries: Long = 20_000L) {
    private val lastActionMs: Cache<Any, Long> = Caffeine.newBuilder()
        .maximumSize(maxEntries)
        .expireAfterWrite(1, TimeUnit.MINUTES)
        .build()

    /**
     * @return `true` (and records now as [key]'s last action)
     * if [key] may proceed.
     */
    fun tryAcquire(key: Any, cooldownMs: Long): Boolean {
        if (cooldownMs <= 0L) return true
        val now = System.currentTimeMillis()
        var acquired = false
        lastActionMs.asMap().compute(key) { _, last ->
            if (last == null || now - last >= cooldownMs) {
                acquired = true
                now
            } else {
                last
            }
        }
        return acquired
    }
}
