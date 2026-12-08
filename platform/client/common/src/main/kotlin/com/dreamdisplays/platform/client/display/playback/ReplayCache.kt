package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.media.player.replay.ReplaySnapshotCache
import com.dreamdisplays.platform.client.feature.warmpark.WarmPark

/**
 * Client replay cache: the shared [ReplaySnapshotCache] sized by the warm-park budget.
 */
internal object ReplayCache {
    private val cache = ReplaySnapshotCache(
        maxBytes = WarmPark.current.policy.replayCacheBudgetBytes.coerceAtMost(512L * 1024L * 1024L),
        ttlMs = 5L * 60L * 1000L,
        positionToleranceNs = 1_000_000_000L,
    )

    /**
     * Stores a replay snapshot for [uuid].
     */
    fun put(uuid: java.util.UUID, url: String, positionNanos: Long, snapshot: ByteArray, prepared: com.dreamdisplays.media.player.preparation.PreparedMedia?) =
        cache.put(uuid, url, positionNanos, snapshot, prepared)

    /**
     * Takes a matching replay bootstrap for [uuid], if any.
     */
    fun take(uuid: java.util.UUID, url: String, positionNanos: Long) = cache.take(uuid, url, positionNanos)
}
