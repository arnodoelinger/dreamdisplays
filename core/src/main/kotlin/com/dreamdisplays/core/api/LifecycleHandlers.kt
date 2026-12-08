package com.dreamdisplays.core.api

import com.dreamdisplays.api.DisplayLifecycle
import com.dreamdisplays.api.display.event.DisplayEvent
import com.dreamdisplays.api.display.model.property.DisplayState
import com.dreamdisplays.api.media.model.DreamMediaException
import java.util.function.Consumer

/**
 * Routes display events to handlers.
 */
internal class LifecycleHandlers : DisplayLifecycle {
    private val playing = ArrayList<Consumer<DisplayState.Playing>>()
    private val paused = ArrayList<Consumer<DisplayState.Paused>>()
    private val buffering = ArrayList<Consumer<DisplayState.Buffering>>()
    private val stopped = ArrayList<Runnable>()
    private val failed = ArrayList<Consumer<DreamMediaException>>()
    private val urlChanged = ArrayList<Consumer<String?>>()
    private val dataChanged = ArrayList<Consumer<Set<String>>>()
    private val removed = ArrayList<Runnable>()

    override fun onPlaying(action: Consumer<DisplayState.Playing>) { playing += action }

    override fun onPaused(action: Consumer<DisplayState.Paused>) { paused += action }

    override fun onBuffering(action: Consumer<DisplayState.Buffering>) { buffering += action }

    override fun onStopped(action: Runnable) { stopped += action }

    override fun onFailed(action: Consumer<DreamMediaException>) { failed += action }

    override fun onUrlChanged(action: Consumer<String?>) { urlChanged += action }

    override fun onDataChanged(action: Consumer<Set<String>>) { dataChanged += action }

    override fun onRemoved(action: Runnable) { removed += action }

    /**
     * Routes [event] to handlers.
     */
    fun dispatch(event: DisplayEvent) {
        when (event) {
            is DisplayEvent.StateChanged -> {
                if (event.previous::class == event.current::class) return
                when (val state = event.current) {
                    is DisplayState.Playing -> playing.forEach { it.accept(state) }
                    is DisplayState.Paused -> paused.forEach { it.accept(state) }
                    is DisplayState.Buffering -> buffering.forEach { it.accept(state) }
                    is DisplayState.Stopped -> stopped.forEach { it.run() }
                    is DisplayState.Failed -> failed.forEach { it.accept(state.cause) }
                    else -> Unit
                }
            }
            is DisplayEvent.MediaError -> failed.forEach { it.accept(event.cause) }
            is DisplayEvent.UrlChanged -> urlChanged.forEach { it.accept(event.url) }
            is DisplayEvent.CustomDataChanged -> dataChanged.forEach { it.accept(event.keys) }
            is DisplayEvent.Removed -> removed.forEach { it.run() }
            else -> Unit
        }
    }
}
