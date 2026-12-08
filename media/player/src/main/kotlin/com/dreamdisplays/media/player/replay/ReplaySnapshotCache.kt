package com.dreamdisplays.media.player.replay

import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.media.player.preparation.PreparedMedia
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Byte-bounded LRU of native replay snapshots, kept across soft display unloads.
 */
class ReplaySnapshotCache(
    private val maxBytes: Long,
    private val ttlMs: Long,
    private val positionToleranceNs: Long,
) {
    private class Entry(val url: String, val positionNanos: Long, val snapshot: ByteArray, val prepared: PreparedMedia?)

    private val entries: Cache<UUID, Entry> = Caffeine.newBuilder()
        .maximumWeight(maxBytes)
        .weigher { _: UUID, entry: Entry -> entry.snapshot.size }
        .expireAfterWrite(ttlMs, TimeUnit.MILLISECONDS)
        .build()

    /**
     * Stores [snapshot] (plus optional resolved [prepared] streams) for [uuid].
     */
    fun put(uuid: UUID, url: String, positionNanos: Long, snapshot: ByteArray, prepared: PreparedMedia?) {
        if (snapshot.isEmpty() || maxBytes <= 0L) return
        entries.put(uuid, Entry(url, positionNanos, snapshot, prepared))
        entries.cleanUp()
    }

    /**
     * Returns and removes a matching one-shot replay bootstrap for [uuid], if still fresh.
     */
    fun take(uuid: UUID, url: String, positionNanos: Long): MediaPlayer.ReplayBootstrap? {
        val entry = entries.getIfPresent(uuid) ?: return null
        entries.invalidate(uuid)
        if (entry.url != url || abs(entry.positionNanos - positionNanos) > positionToleranceNs) return null
        return MediaPlayer.ReplayBootstrap(entry.snapshot, entry.positionNanos).also { it.prepared = entry.prepared }
    }
}
