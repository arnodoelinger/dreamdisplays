package com.dreamdisplays.core.server.managers

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.Expiry
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Cooldown gate for client-triggered display report.
 */
class ReportThrottle {
    private data class ReportCooldown(val durationNanos: Long)

    private val expiry = object : Expiry<UUID, ReportCooldown> {
        override fun expireAfterCreate(key: UUID, value: ReportCooldown, currentTime: Long): Long =
            value.durationNanos

        override fun expireAfterUpdate(
            key: UUID,
            value: ReportCooldown,
            currentTime: Long,
            currentDuration: Long
        ): Long = value.durationNanos

        override fun expireAfterRead(
            key: UUID,
            value: ReportCooldown,
            currentTime: Long,
            currentDuration: Long
        ): Long = currentDuration
    }

    private val reportTime: Cache<UUID, ReportCooldown> = Caffeine.newBuilder()
        .maximumSize(REPORT_RATE_LIMIT_MAX_SIZE)
        .expireAfter(expiry)
        .build()

    private val reporterTime: Cache<UUID, ReportCooldown> = Caffeine.newBuilder()
        .maximumSize(REPORT_RATE_LIMIT_MAX_SIZE)
        .expireAfter(expiry)
        .build()

    private val lock = Any()

    /**
     * @return `true` if [id] or [reporterId] is currently throttled, otherwise records the report
     * and returns `false`.
     */
    fun isThrottled(id: UUID, reporterId: UUID, cooldownMs: Long): Boolean {
        val durationNanos = TimeUnit.MILLISECONDS.toNanos(cooldownMs).coerceAtLeast(0L)
        if (durationNanos == 0L) return false

        synchronized(lock) {
            if (reportTime.getIfPresent(id) != null || reporterTime.getIfPresent(reporterId) != null) {
                return true
            }
            val marker = ReportCooldown(durationNanos)
            reportTime.put(id, marker)
            reporterTime.put(reporterId, marker)
            return false
        }
    }

    private companion object {
        const val REPORT_RATE_LIMIT_MAX_SIZE = 20_000L
    }
}
