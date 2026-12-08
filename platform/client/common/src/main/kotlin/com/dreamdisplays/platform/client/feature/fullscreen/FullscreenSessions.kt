package com.dreamdisplays.platform.client.feature.fullscreen

import com.dreamdisplays.core.protocol.common.packets.FullscreenState
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys

/**
 * Server-driven fullscreen sessions: applies each [FullscreenState] to its display,
 * waiting for it to load.
 */
interface FullscreenSessions {
    /**
     * Applies [state]: opens the overlay when active, tears it down otherwise.
     */
    fun handle(state: FullscreenState)

    /**
     * Retries states whose display has since loaded and drops timed-out ones;
     * once per tick.
     */
    fun onClientTick()

    /**
     * Drops pending states on disconnect.
     */
    fun reset()

    companion object {
        val current: FullscreenSessions get() = DreamServices.registry.get(ServiceKeys.FULLSCREEN_SESSIONS)
    }
}
