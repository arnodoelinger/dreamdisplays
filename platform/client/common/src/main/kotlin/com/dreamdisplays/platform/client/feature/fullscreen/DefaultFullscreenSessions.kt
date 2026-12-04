package com.dreamdisplays.platform.client.feature.fullscreen

import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.core.protocol.common.packets.FullscreenAck
import com.dreamdisplays.core.protocol.common.packets.FullscreenState
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.network.protocol.ProtocolRouter
import com.dreamdisplays.shared.playback.FullscreenAckAction
import com.dreamdisplays.shared.playback.FullscreenMode
import org.slf4j.LoggerFactory

/**
 * [FullscreenSessions] that opens overlays on [DisplayScreen]s and acknowledges
 * every applied state.
 */
class DefaultFullscreenSessions : AbstractFullscreenSessions() {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun handle(state: FullscreenState) {
        if (!state.active) {
            pending.remove(state.displayId)
            LiveDisplays.current.screens[state.displayId]?.let {
                it.lastFullscreenState = null
                it.deactivateFullscreen()
            }
            return
        }
        val screen = LiveDisplays.current.screens[state.displayId]
        if (screen == null || !isClientReady()) {
            pending[state.displayId] = Pending(state, System.currentTimeMillis())
            return
        }
        apply(screen, state)
    }

    override fun onClientTick() {
        if (pending.isEmpty()) return
        val ready = isClientReady()
        val now = System.currentTimeMillis()
        for ((displayId, entry) in pending.entries.toList()) {
            val screen = LiveDisplays.current.screens[displayId]
            val waitedOut = now - entry.queuedAtMs >= READY_GRACE_MS
            if (screen != null && (ready || waitedOut)) {
                pending.remove(displayId)
                if (!ready) logger.debug("Showing fullscreen for {} before the world settled.", displayId)
                apply(screen, entry.state)
                continue
            }
            if (!ready && !waitedOut) {
                entry.deadlineMs = 0L
            } else if (entry.deadlineMs == 0L) {
                entry.deadlineMs = now + PENDING_TIMEOUT_MS
            } else if (entry.deadlineMs < now) {
                pending.remove(displayId)
                logger.debug("Dropping fullscreen state for {}: display never loaded.", displayId)
            }
        }
    }

    private fun apply(screen: DisplayScreen, state: FullscreenState) {
        if (screen.lastFullscreenState == state) {
            acknowledge(state)
            return
        }
        screen.lastFullscreenState = state
        screen.activateFullscreenMode(FullscreenMode.fromWire(state.mode), state.forced, state.sessionId, state.loop)
        if (state.volume >= 0f) screen.volume = state.volume.coerceIn(0f, 1f)
        if (state.quality.isNotEmpty()) screen.quality = VideoQuality.parse(state.quality)
        if (state.minimized) screen.minimizeFullscreenToPip()
        acknowledge(state)
    }

    private fun acknowledge(state: FullscreenState) {
        val action = if (state.minimized) FullscreenAckAction.MINIMIZED else FullscreenAckAction.SHOWN
        ProtocolRouter.send(FullscreenAck(state.sessionId, action.wire))
    }

    private companion object {
        const val PENDING_TIMEOUT_MS = 5_000L
        const val READY_GRACE_MS = 3_000L
    }
}
