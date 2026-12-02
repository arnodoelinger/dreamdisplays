package com.dreamdisplays.core.popout

import com.dreamdisplays.api.media.sink.VideoFrameSink

/**
 * Represents an open popout window.
 *
 * Provides properties for the window's status and dimensions, as well as methods to
 * subscribe to events and close the window.
 */
interface PopoutWindow : AutoCloseable {
    val isOpen: Boolean
    val width: Int
    val height: Int
    val backend: WindowBackend

    /**
     * Opens the window with the specified configuration and returns a [VideoFrameSink] for
     * rendering video frames to it.
     *
     * May throw an exception if the window fails to open.
     */
    fun open(config: WindowConfig): VideoFrameSink

    override fun close()

    /**
     * Subscribes to events related to this window, such as resize, focus changes,
     * and backend failures.
     *
     * The [listener] will be called with a [PopoutEvent] whenever an event occurs.
     *
     * @return an [AutoCloseable] that can be used to unsubscribe from events.
     */
    fun on(listener: (PopoutEvent) -> Unit): AutoCloseable
}
