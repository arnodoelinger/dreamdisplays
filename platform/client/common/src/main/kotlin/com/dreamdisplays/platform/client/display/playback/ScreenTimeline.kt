package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.core.playback.TimelineTarget

/**
 * [TimelineTarget] over a [DisplayScreen].
 */
internal class ScreenTimeline(private val screen: DisplayScreen) : TimelineTarget {
    override val mediaGeneration: Long get() = screen.mediaGeneration
    override val isWaitingForInitialTimeline: Boolean get() = screen.isWaitingForInitialTimeline
    override val videoStarted: Boolean get() = screen.videoStarted
    override val isPaused: Boolean get() = screen.isPaused
    override val isLive: Boolean get() = screen.isLive
    override val currentTimeNanos: Long get() = screen.currentTimeNanos
    override val mediaPlayerDurationNanos: Long get() = screen.mediaPlayerDurationNanos

    override fun markInitialTimelineReady() = screen.markInitialTimelineReady()

    override fun primeTimelineStart(positionNanos: Long) = screen.primeTimelineStart(positionNanos)

    override fun beginPlaybackPaused(desiredPaused: Boolean) = screen.beginPlaybackPaused(desiredPaused)

    override fun applyServerPaused(paused: Boolean) = screen.applyServerPaused(paused)

    override fun waitForMFInit(action: () -> Unit) = screen.waitForMFInit(action)

    override fun isClockRunning(): Boolean = screen.isClockRunning()

    override fun canSeek(): Boolean = screen.canSeek()

    override fun seekVideoTo(nanos: Long) = screen.seekVideoTo(nanos)

    override fun clearRenderedFrameForTimeline() = screen.clearRenderedFrameForTimeline()
}
