package com.dreamdisplays.core.playback

/**
 * The media player a [TimelineFollower] drives.
 */
interface TimelineTarget {
    val mediaGeneration: Long
    val isWaitingForInitialTimeline: Boolean
    val videoStarted: Boolean
    val isPaused: Boolean
    val isLive: Boolean
    val currentTimeNanos: Long
    val mediaPlayerDurationNanos: Long

    /**
     * Clears the initial-timeline gate so the video may render.
     */
    fun markInitialTimelineReady()

    /**
     * Sets the start position before the first frame.
     */
    fun primeTimelineStart(positionNanos: Long)

    /**
     * Starts playback in the requested pause state.
     */
    fun beginPlaybackPaused(desiredPaused: Boolean)

    /**
     * Applies the server's pause state locally.
     */
    fun applyServerPaused(paused: Boolean)

    /**
     * Runs [action] once the media player is initialized.
     */
    fun waitForMFInit(action: () -> Unit)

    /**
     * True while the playback clock is running.
     */
    fun isClockRunning(): Boolean

    /**
     * True when the player accepts seeks.
     */
    fun canSeek(): Boolean

    /**
     * Seeks the player to [nanos].
     */
    fun seekVideoTo(nanos: Long)

    /**
     * Drops the rendered frame so the picture re-fades after a timeline-driven seek.
     */
    fun clearRenderedFrameForTimeline()
}
