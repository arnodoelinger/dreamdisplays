package com.dreamdisplays.platform.server.playback

import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.api.playback.model.Timeline
import com.dreamdisplays.core.protocol.common.toSync
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.core.server.managers.ActionThrottle
import com.dreamdisplays.platform.server.managers.DisplayManager
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Owns the authoritative playback clock for every `SYNCED` and `BROADCAST` display. Clients never report their own
 * position back as truth.
 */
object TimelineManager {
    private const val PERIODIC_BROADCAST_MS = 5_000L
    private const val MAX_DURATION_MS = 24L * 60 * 60 * 1_000
    private const val MIN_DURATION_MS = 2_000L
    private val reportDurationThrottle = ActionThrottle()
    private const val REPORT_DURATION_COOLDOWN_MS = 2_000L
    private val commandThrottle = ActionThrottle()
    private const val COMMAND_COOLDOWN_MS = 100L
    private lateinit var transport: PlaybackTransport
    private val timelines = ConcurrentHashMap<UUID, Timeline>()
    private val lastBroadcast = ConcurrentHashMap<UUID, Long>()
    private val startHolds = ConcurrentHashMap<UUID, Long>()
    private const val START_HOLD_MS = 5_000L

    internal const val MAX_SEEK_MS = 24L * 60 * 60 * 1_000

    /**
     * Wires the platform transport and seeds timelines for already-loaded displays.
     */
    fun init(transport: PlaybackTransport) {
        this.transport = transport
        DisplayManager.getDisplays().forEach(::ensureTimeline)
    }

    /**
     * Applies a client playback intent to a `SYNCED` display. Returns true when it was permitted, applied, and
     * rebroadcast;
     * false otherwise.
     */
    fun onCommand(display: DisplayData, senderId: UUID, action: PlaybackAction, positionMs: Long): Boolean {
        if (display.mode != PlaybackMode.SYNCED || WatchPartyManager.hasSession(display.id)) return false
        val ctx = PlaybackContexts.of(
            display, senderId, transport.isAdmin(senderId),
            { transport.isTerritoryMember(display, senderId) },
        )
        if (!PlaybackPermissions.canPlayPause(ctx)) return false
        if (!commandThrottle.tryAcquire(senderId, COMMAND_COOLDOWN_MS)) return false
        if (senderId !in transport.nearbyPlayerIds(display)) return false

        val now = transport.nowMs()
        startHolds.remove(display.id)
        val current = timelines[display.id] ?: Timeline.start(now)
        val updated = when (action) {
            PlaybackAction.PLAY -> current.withPaused(false, now)
            PlaybackAction.PAUSE -> current.withPaused(true, now)
            PlaybackAction.SEEK -> current.seekedTo(clampSeek(positionMs, display), now)
            PlaybackAction.RESTART -> Timeline.start(now)
        }
        timelines[display.id] = updated
        broadcast(display, updated)
        return true
    }

    /**
     * Server-initiated play / pause for [display], bypassing the sender / nearby checks [onCommand]
     * applies to client intents — used by [ScheduledPlaybackManager] when a scheduled action fires.
     */
    fun applyScheduled(display: DisplayData, action: PlaybackAction): Boolean {
        if (display.mode != PlaybackMode.SYNCED && display.mode != PlaybackMode.BROADCAST) return false
        if (action != PlaybackAction.PLAY && action != PlaybackAction.PAUSE) return false
        val now = transport.nowMs()
        startHolds.remove(display.id)
        val current = ensureTimeline(display)
            ?: Timeline.start(now, durationMs = durationMsOf(display), loop = effectiveLoop(display))
        val updated = current.withPaused(action == PlaybackAction.PAUSE, now)
        timelines[display.id] = updated
        broadcast(display, updated)
        return true
    }

    /**
     * Sends the current timeline to one player (RequestSync reply / late-join catch-up).
     */
    fun sendCurrent(display: DisplayData, playerId: UUID) {
        val timeline = ensureTimeline(display) ?: return
        transport.sendTo(playerId, timeline.toSync(display.id, display.mode, transport.nowMs()))
    }

    /**
     * Re-initializes the clock after a base-mode change and broadcasts the result.
     */
    fun onModeChanged(display: DisplayData, positionMs: Long = -1) {
        timelines.remove(display.id)
        startHolds.remove(display.id)
        val now = transport.nowMs()
        val durationMs = durationMsOf(display)
        val timeline = when (display.mode) {
            PlaybackMode.SYNCED, PlaybackMode.BROADCAST ->
                Timeline(
                    positionMs.coerceAtLeast(0), now, paused = false,
                    durationMs = durationMs, loop = effectiveLoop(display)
                )

            else -> null
        }
        if (timeline != null) {
            timelines[display.id] = timeline
            broadcast(display, timeline)
        }
    }

    /**
     * Resets the clock to 0 when the video changes (`SYNCED` / `BROADCAST` only), held paused for [START_HOLD_MS].
     */
    fun onVideoChanged(display: DisplayData) {
        if (display.mode != PlaybackMode.SYNCED && display.mode != PlaybackMode.BROADCAST) return
        display.duration = null // Fresh video
        val now = transport.nowMs()
        val fresh = Timeline.start(now, paused = true, loop = effectiveLoop(display))
        timelines[display.id] = fresh
        startHolds[display.id] = now + START_HOLD_MS
        broadcast(display, fresh)
    }

    /**
     * Applies a client-reported media duration for [display]'s current video.
     *
     * First-report-wins: a no-op once [DisplayData.duration] is already set.
     */
    fun onDurationReported(display: DisplayData, senderId: UUID, durationMs: Long) {
        if (display.mode != PlaybackMode.SYNCED && display.mode != PlaybackMode.BROADCAST) return
        if (durationMs !in MIN_DURATION_MS..MAX_DURATION_MS) return
        if ((display.duration ?: 0L) > 0L) return
        if (senderId !in transport.nearbyPlayerIds(display)) return
        if (!reportDurationThrottle.tryAcquire(display.id, REPORT_DURATION_COOLDOWN_MS)) return

        display.duration = durationMs * 1_000_000L
        val current = timelines[display.id] ?: return
        timelines[display.id] = current.copy(durationMs = durationMs, loop = effectiveLoop(display))
        broadcast(display, timelines.getValue(display.id))
    }

    /**
     * Applies a [DisplayData.loop] change to an already-running `SYNCED` / `BROADCAST` timeline
     * and broadcasts it, so flipping the switch takes effect immediately instead of waiting for
     * the next mode or video change. No-op for displays with no active server timeline.
     */
    fun onLoopChanged(display: DisplayData) {
        val current = timelines[display.id] ?: return
        val updated = current.copy(loop = effectiveLoop(display))
        timelines[display.id] = updated
        broadcast(display, updated)
    }

    /**
     * Forgets a removed display.
     */
    fun remove(displayId: UUID) {
        timelines.remove(displayId)
        lastBroadcast.remove(displayId)
        startHolds.remove(displayId)
    }

    /**
     * Periodic keep-alive so late joiners and drifting clients stay corrected.
     *
     * Called once per second.
     */
    fun tick() {
        if (timelines.isEmpty()) return
        val now = transport.nowMs()
        releaseStartHolds(now)
        // A linked sibling is advanced inside the same skipQueue() call (see its doc), so once a
        // pair has been handled this tick, skip it if the loop reaches its other half too -- its
        // timeline was just reset to paused/no-duration anyway, but a stale-looking snapshot from
        // this same tick's iteration could otherwise still read as "finished" and double-advance it.
        val advanced = mutableSetOf<UUID>()
        for ((displayId, timeline) in timelines) {
            if (displayId in advanced) continue
            val display = DisplayManager.getDisplayData(displayId) ?: continue
            if (hasFinished(timeline, now) && display.queue.isNotEmpty()) {
                skipQueue(display)
                advanced.add(displayId)
                display.linkedTo?.let(advanced::add)
                continue
            }
            if (now - (lastBroadcast[displayId] ?: 0L) < PERIODIC_BROADCAST_MS) continue
            broadcast(display, timeline)
        }
    }

    /**
     * `true` once a non-looping timeline's video has played past its reported duration. Always
     * `false` while [Timeline.loop] is set (the video just wraps and never "finishes") or before a
     * duration has been reported, so Queue advancement only ever engages for a display whose
     * [DisplayData.loop] is off -- see [DisplayData.queue]'s own doc for why that pairing is
     * intentional.
     */
    private fun hasFinished(timeline: Timeline, now: Long): Boolean =
        !timeline.paused && !timeline.loop && timeline.durationMs > 0 && timeline.positionAt(now) >= timeline.durationMs

    /**
     * Pops the next queued video onto [display] and applies it exactly like a player changing the
     * video by hand would ([onVideoChanged]): fresh duration, a short start hold, rebroadcast.
     * `false` (no-op) when the queue is already empty. Works for every base mode, not just
     * `SYNCED`/`BROADCAST` -- a `LOCAL` display has no server timeline to reset, but still gets its
     * new url pushed to nearby viewers.
     *
     * A linked Sync Group sibling, if any, gets the exact same entry applied too -- not whatever
     * its own queue's front entry happens to be -- and its front entry is popped right along with
     * it, so the two queues stay the same length and never drift into playing different videos.
     * [QueueCommand]/`VanillaQueueCommand` mirror every `add`/`remove`/`clear` onto a sibling for
     * the same reason: this only keeps two already-identical queues in lockstep, it doesn't
     * reconcile ones that were never kept in sync in the first place.
     */
    fun skipQueue(display: DisplayData): Boolean {
        val next = display.queue.removeFirstOrNull() ?: return false
        applyQueuedVideo(display, next)
        display.linkedTo
            ?.let { DisplayManager.getDisplayData(it) }
            ?.let { sibling ->
                sibling.queue.removeFirstOrNull()
                applyQueuedVideo(sibling, next)
            }
        return true
    }

    private fun applyQueuedVideo(display: DisplayData, entry: QueueEntry) {
        display.url = entry.url
        display.lang = entry.lang
        transport.saveDisplay(display)
        transport.nearbyPlayerIds(display).forEach { transport.sendDisplayInfo(it, display, false) }
        onVideoChanged(display)
    }

    private fun releaseStartHolds(now: Long) {
        for ((displayId, startAt) in startHolds) {
            if (now < startAt) continue
            startHolds.remove(displayId)
            if (WatchPartyManager.hasSession(displayId)) continue
            val timeline = timelines[displayId] ?: continue
            val display = DisplayManager.getDisplayData(displayId) ?: continue
            val started = timeline.withPaused(false, now)
            timelines[displayId] = started
            broadcast(display, started)
        }
    }

    internal fun clampSeek(positionMs: Long, display: DisplayData): Long {
        val durationMs = durationMsOf(display)
        return positionMs.coerceIn(0, if (durationMs > 0) durationMs else MAX_SEEK_MS)
    }

    private fun durationMsOf(display: DisplayData): Long = display.duration?.let { it / 1_000_000L } ?: 0L

    /**
     * Whether [display]'s server timeline should wrap at the end instead of stopping.
     * `BROADCAST` always loops by design, regardless of [DisplayData.loop].
     */
    private fun effectiveLoop(display: DisplayData): Boolean =
        display.mode == PlaybackMode.BROADCAST || display.loop

    private fun ensureTimeline(display: DisplayData): Timeline? {
        if (WatchPartyManager.hasSession(display.id)) return null
        val durationMs = durationMsOf(display)
        return when (display.mode) {
            PlaybackMode.SYNCED, PlaybackMode.BROADCAST ->
                timelines.getOrPut(display.id) {
                    Timeline.start(
                        transport.nowMs(),
                        durationMs = durationMs,
                        loop = effectiveLoop(display)
                    )
                }

            else -> {
                timelines.remove(display.id); null
            }
        }
    }

    private fun broadcast(display: DisplayData, timeline: Timeline) {
        val now = transport.nowMs()
        lastBroadcast[display.id] = now
        transport.broadcast(display, timeline.toSync(display.id, display.mode, now))
    }
}
