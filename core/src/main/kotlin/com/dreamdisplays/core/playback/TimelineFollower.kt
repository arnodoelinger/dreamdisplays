package com.dreamdisplays.core.playback

/**
 * Follows server-authoritative playback timeline with drift correction and
 * optional seek cooldown.
 */
class TimelineFollower(
    private val player: TimelineTarget,
    private val tuning: TimelineTuning,
) {
    private var lastSeekNanos = 0L
    private var learnedLeadMs = tuning.seekLeadMs
    private var missStreak = 0
    private var awaitingLanding = false
    private var lastServerTimeMs = Long.MIN_VALUE
    private var nextSeq = 0L
    private var pending: Pending? = null

    private data class Pending(
        val seq: Long,
        val targetMs: Long,
        val serverTimeMs: Long,
        val paused: Boolean,
        val loop: Boolean,
        val receivedAtNanos: Long,
    )

    /**
     * Clears follow state when a new video loads.
     */
    fun reset() {
        lastSeekNanos = 0L
        missStreak = 0
        awaitingLanding = false
        lastServerTimeMs = Long.MIN_VALUE
        pending = null
    }

    /**
     * Re-applies a timeline packet that arrived before the media player existed or
     * finished init.
     */
    fun onPlayerCreated() {
        pending?.let(::applyPending)
    }

    /**
     * Matches the server's [targetMs] / [paused] for the current media, wrapping by
     * the locally known duration when [loop].
     *
     * Defers until the player is initialized, projecting the target forward by
     * the time elapsed across that defer so the comparison uses an up-to-date position.
     */
    fun apply(targetMs: Long, serverTimeMs: Long, paused: Boolean, loop: Boolean) {
        if (serverTimeMs in 1..<lastServerTimeMs) return
        if (serverTimeMs > 0L) lastServerTimeMs = serverTimeMs
        val packet = Pending(++nextSeq, targetMs, serverTimeMs, paused, loop, System.nanoTime())
        pending = packet
        applyPending(packet)
    }

    private fun applyPending(packet: Pending) {
        player.primeTimelineStart(projectTargetMs(packet) * 1_000_000L)
        val generation = player.mediaGeneration
        player.waitForMFInit {
            if (generation != player.mediaGeneration || pending?.seq != packet.seq) return@waitForMFInit

            val initialTimeline = player.isWaitingForInitialTimeline
            if (!player.videoStarted) player.beginPlaybackPaused(packet.paused)

            // Pause-state matching is cheap and must never be gated by the seek cooldown
            if (packet.paused && !player.isPaused) player.applyServerPaused(true)
            if (!packet.paused && player.isPaused) player.applyServerPaused(false)

            if (player.isLive) {
                player.markInitialTimelineReady()
                pending = null
                return@waitForMFInit
            }

            if (!player.canSeek()) {
                player.markInitialTimelineReady()
                pending = null
                return@waitForMFInit
            }
            // While playing, a not-running clock means the stream is mid-restart; its position is
            // meaningless, so skip rather than read it as huge drift and seek again.
            if (!packet.paused && !player.isClockRunning() && !initialTimeline) return@waitForMFInit

            val durationMs = player.mediaPlayerDurationNanos / 1_000_000L
            val target = wrap(projectTargetMs(packet), packet.loop, durationMs)

            val localMs = player.currentTimeNanos / 1_000_000L
            val driftMs = signedDrift(target - localMs, packet.loop, durationMs)
            // driftMs > 0 => player is behind the server; < 0 => player is ahead

            val sinceSeekMs = if (lastSeekNanos == 0L) Long.MAX_VALUE
            else (System.nanoTime() - lastSeekNanos) / 1_000_000L
            // Always honor the cooldown: re-seeking while a previous correction is still warming up is
            // exactly what makes a cold rejoin thrash. The first correction after a load is exempt
            // (lastSeekNanos == 0), so joining still snaps to live immediately.
            if (!initialTimeline && sinceSeekMs < tuning.seekCooldownMs * (1 + missStreak)) return@waitForMFInit

            if (awaitingLanding && !packet.paused) {
                awaitingLanding = false
                learnFromLanding(driftMs)
            }

            val catchUpToleranceMs = (tuning.catchUpToleranceMs shl missStreak.coerceAtMost(tuning.maxBackoffShift))
                .coerceAtMost(tuning.maxBackoffToleranceMs)
            val needsSeek = driftMs > catchUpToleranceMs || -driftMs > tuning.aheadToleranceMs
            if (!needsSeek) {
                player.markInitialTimelineReady()
                pending = null
                return@waitForMFInit
            }
            // When catching up forward, overshoot by the restart cost so the post-stall position lands
            // on the live point. Clamp shy of the end so we never seek past EOS (which would loop to 0).
            val catchUp = driftMs > 0 && !packet.paused
            val seekMs = if (catchUp) {
                val lead = target + learnedLeadMs
                wrap(
                    if (!packet.loop && durationMs > 0) lead.coerceAtMost(durationMs - tuning.endMarginMs) else lead,
                    packet.loop,
                    durationMs
                )
            } else target

            if (!packet.paused) player.clearRenderedFrameForTimeline()
            player.seekVideoTo(seekMs * 1_000_000L)
            lastSeekNanos = System.nanoTime()
            awaitingLanding = catchUp
            player.markInitialTimelineReady()
            pending = null
        }
    }

    private fun learnFromLanding(landingDriftMs: Long) {
        when {
            landingDriftMs > tuning.catchUpToleranceMs -> {
                learnedLeadMs = (learnedLeadMs + landingDriftMs + tuning.leadMarginMs).coerceAtMost(tuning.maxLeadMs)
                missStreak++
            }
            landingDriftMs < -tuning.leadMarginMs -> {
                learnedLeadMs = (learnedLeadMs + landingDriftMs / 2).coerceAtLeast(tuning.seekLeadMs)
                missStreak = 0
            }
            else -> missStreak = 0
        }
    }

    private fun projectTargetMs(packet: Pending): Long {
        val elapsedMs = if (packet.paused) 0L else (System.nanoTime() - packet.receivedAtNanos) / 1_000_000L
        return packet.targetMs + elapsedMs
    }

    private fun wrap(ms: Long, loop: Boolean, durationMs: Long): Long =
        if (loop && durationMs > 0) ((ms % durationMs) + durationMs) % durationMs else ms.coerceAtLeast(0)

    private fun signedDrift(rawDiff: Long, loop: Boolean, durationMs: Long): Long {
        if (!loop || durationMs <= 0) return rawDiff
        val half = durationMs / 2
        return ((rawDiff % durationMs) + durationMs + half) % durationMs - half
    }
}
