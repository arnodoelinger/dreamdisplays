package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.media.sink.VideoFrameSink
import com.dreamdisplays.core.popout.PopoutEvent
import java.util.concurrent.CopyOnWriteArrayList

/**
 * [Popouts] event fan-out; frames are drawn by each display, so there is no sink.
 */
abstract class AbstractPopouts : Popouts {
    private val listeners = CopyOnWriteArrayList<(PopoutEvent) -> Unit>()

    override fun getPopoutSink(displayId: DisplayId): VideoFrameSink? = null

    override fun on(listener: (PopoutEvent) -> Unit): AutoCloseable {
        listeners += listener
        return AutoCloseable { listeners -= listener }
    }

    override fun emit(event: PopoutEvent) {
        listeners.forEach { it(event) }
    }
}
