package com.dreamdisplays.core.popout

import com.dreamdisplays.core.overlay.OverlayManager

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.media.sink.VideoFrameSink
import com.dreamdisplays.shared.playback.FullscreenMode

/**
 * Manages popout windows and picture-in-picture for displays.
 */
interface PopoutManager {
    /**
     * Opens a new popout window for the specified display.
     *
     * @return the created sink, or `null` if a window for that display already exists.
     */
    fun openWindow(displayId: DisplayId, config: WindowConfig): VideoFrameSink?

    /**
     * Opens the in-game picture-in-picture overlay for the specified display.
     *
     * @return the created sink, or `null` if a picture-in-picture for that display
     * already exists.
     */
    fun openPip(displayId: DisplayId): VideoFrameSink?

    /**
     * Shows the specified display as a fullscreen overlay in [mode].
     */
    fun openFullscreen(displayId: DisplayId, mode: FullscreenMode = FullscreenMode.STANDARD)

    /**
     * Closes the fullscreen overlay of the specified display, keeping other popout
     * surfaces alive.
     */
    fun closeFullscreen(displayId: DisplayId)

    /**
     * `true` if the specified display is currently shown in the fullscreen overlay.
     */
    fun isFullscreenOpen(displayId: DisplayId): Boolean

    /**
     * Closes whichever popout mode is active for the specified display.
     *
     * If no popout is active, does nothing.
     */
    fun close(displayId: DisplayId)

    /**
     * Closes all popouts on all loaded displays.
     */
    fun closeAll()

    /**
     * `true` if the specified display has a detached window open.
     *
     * Inferred as "popout is active but no picture-in-picture overlay is registered with the
     * [OverlayManager]".
     */
    fun isWindowOpen(displayId: DisplayId): Boolean

    /**
     * `true` if the specified display has an active picture-in-picture overlay registered with the
     * [OverlayManager].
     */
    fun isPipOpen(displayId: DisplayId): Boolean

    /**
     * @return the video sink for the active popout mode of the specified display,
     * or `null` if no popout is active.
     */
    fun getPopoutSink(displayId: DisplayId): VideoFrameSink?

    /**
     * Subscribes to popout lifecycle events.
     *
     * @return an [AutoCloseable] that can be used to unsubscribe.
     */
    fun on(listener: (PopoutEvent) -> Unit): AutoCloseable

    /**
     * Publishes [event] to all [on] subscribers.
     *
     * Called by the popout surfaces themselves.
     */
    fun emit(event: PopoutEvent)
}
