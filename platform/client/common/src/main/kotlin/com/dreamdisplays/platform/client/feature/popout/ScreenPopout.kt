package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.shared.playback.FullscreenMode
import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.core.popout.PopoutEvent
import com.dreamdisplays.core.overlay.PipCorner
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.render.upload.toUploadFormat
import com.dreamdisplays.platform.client.ui.*
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer

/**
 * Manages window, PiP, and fullscreen popout surfaces for one display;
 * wires frames to all sinks.
 */
class ScreenPopout(
    private val displayScreen: DisplayScreen,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private var popoutWindow: VideoPopoutWindow? = null
    private var windowActive = false
    private var pipOverlay: PipOverlay? = null
    private var fullscreenOverlay: FullscreenOverlay? = null
    private var currentPlayer: MediaPlayer? = null
    private var contentAspect: () -> Double = { 16.0 / 9.0 }

    val isActive: Boolean get() = windowActive || (popoutWindow?.isOpen == true) || (pipOverlay != null) || (fullscreenOverlay != null)
    val isFullscreenActive: Boolean get() = fullscreenOverlay != null

    /** Re-attaches all active popout frame sinks to [player] after a player swap. */
    fun attachTo(player: MediaPlayer, contentAspect: () -> Double) {
        currentPlayer = player
        this.contentAspect = contentAspect
        rewireSink()
    }

    /** Draws the latest frame into the popout window, if one is open. */
    fun renderFrame() {
        popoutWindow?.renderFrame()
    }

    /** Opens (or re-sizes) the separate window, closing any active PiP overlay first. */
    fun activateWindowMode(player: MediaPlayer, textureWidth: Int, textureHeight: Int, contentAspect: () -> Double) {
        if (!VideoPopoutWindow.isAvailable) return
        currentPlayer = player
        this.contentAspect = contentAspect
        closePipOverlay()

        val w = textureWidth.takeIf { it > 0 } ?: 1280
        val h = textureHeight.takeIf { it > 0 } ?: 720
        val win = popoutWindow

        if (win != null && win.isOpen) {
            // TODO: modify window size?
            win.open(w, h)
            windowActive = true
            rewireSink()
            return
        }

        runCatching {
            val newWin = win ?: VideoPopoutWindow(displayScreen.uuid.toString()) {
                windowActive = false
                rewireSink()
            }.also { created ->
                popoutWindow = created
                created.on { event -> emit(event) }
            }
            newWin.open(w, h)
        }.onSuccess {
            windowActive = true
            rewireSink()
        }.onFailure { e ->
            logger.warn("Could not open window: ${e.message}.")
            emit(PopoutEvent.BackendFailed(displayScreen.uuid.toString(), e.message))
        }
    }

    /**
     * Opens an in-game PiP overlay at [corner], closing any open window and
     * fullscreen overlay first.
     */
    fun activatePipMode(
        player: MediaPlayer,
        corner: PipCorner = PipCorner.BOTTOM_RIGHT,
        interactive: Boolean = true,
        initialSizeFraction: Float = 0.33f,
        contentAspect: () -> Double,
    ) {
        currentPlayer = player
        this.contentAspect = contentAspect
        popoutWindow?.let { win -> if (win.isOpen) win.close() }
        windowActive = false
        closeFullscreenOverlay()
        closePipOverlay()
        val overlay = PipOverlay(displayScreen, corner, interactive, initialSizeFraction)
        val added = PipOverlays.current.add(overlay)
        if (added) {
            pipOverlay = overlay
            rewireSink()
            emit(PopoutEvent.Opened(displayScreen.uuid.toString()))
        } else {
            rewireSink()
            logger.warn("No PiP corners available.")
        }
    }

    /** Opens the fullscreen overlay, closing any PiP overlay of this display first. */
    fun activateFullscreenMode(
        player: MediaPlayer,
        mode: FullscreenMode,
        forced: Boolean = false,
        sessionId: String? = null,
        contentAspect: () -> Double,
    ) {
        currentPlayer = player
        this.contentAspect = contentAspect
        closePipOverlay()
        closeFullscreenOverlay()
        fullscreenOverlay = FullscreenOverlays.current.open(displayScreen, mode, forced, sessionId)
        rewireSink()
        emit(PopoutEvent.Opened(displayScreen.uuid.toString()))
    }

    /** Closes only the fullscreen overlay, keeping window / PiP surfaces alive. */
    fun deactivateFullscreen(player: MediaPlayer?) {
        player?.let { currentPlayer = it }
        if (fullscreenOverlay == null) return
        closeFullscreenOverlay()
        rewireSink()
    }

    /**
     * Swaps the active fullscreen overlay for a PiP overlay in one step,
     * at double the normal PiP size.
     */
    fun minimizeFullscreenToPip(player: MediaPlayer?, interactive: Boolean = true) {
        val mp = player ?: currentPlayer ?: return
        if (fullscreenOverlay == null) return
        activatePipMode(
            mp,
            PipCorner.BOTTOM_RIGHT,
            interactive,
            initialSizeFraction = 0.33f,
            contentAspect = contentAspect
        )
    }

    /** Closes every popout mode and detaches the frame sink. */
    fun deactivate(player: MediaPlayer?) {
        player?.setPopoutSink(null)
        popoutWindow?.let { if (it.isOpen) it.close() }
        windowActive = false
        closeFullscreenOverlay()
        closePipOverlay()
    }

    /** Tears down all popout state when the display is unregistered. */
    fun unregister(player: MediaPlayer?) {
        player?.setPopoutSink(null)
        popoutWindow?.let { if (it.isOpen) it.close() }
        windowActive = false
        PipOverlays.current.remove(displayScreen)
        FullscreenOverlays.current.remove(displayScreen)
        fullscreenOverlay = null
        if (pipOverlay != null) {
            pipOverlay = null
            emit(PopoutEvent.Closed(displayScreen.uuid.toString()))
        }
    }

    private fun rewireSink() {
        val player = currentPlayer ?: return
        val aspect = contentAspect
        val targets = buildList<(ByteBuffer, Int, Int, FramePixelFormat) -> Unit> {
            popoutWindow?.takeIf { windowActive }?.let { win ->
                add { buf, fw, fh, format -> win.updateFrame(buf, fw, fh, aspect(), format.toUploadFormat()) }
            }
            pipOverlay?.let { overlay ->
                add { buf, fw, fh, format -> overlay.updateFrame(buf, fw, fh, aspect(), format.toUploadFormat()) }
            }
            fullscreenOverlay?.let { overlay ->
                add { buf, fw, fh, format -> overlay.updateFrame(buf, fw, fh, aspect(), format.toUploadFormat()) }
            }
        }
        when (targets.size) {
            0 -> player.setPopoutSink(null)
            1 -> player.setPopoutSink(targets[0])
            else -> player.setPopoutSink { buf, fw, fh, format -> for (t in targets) t(buf, fw, fh, format) }
        }
    }

    private fun closePipOverlay() {
        val overlay = pipOverlay ?: return
        overlay.startClose()
        pipOverlay = null
        emit(PopoutEvent.Closed(displayScreen.uuid.toString()))
    }

    private fun closeFullscreenOverlay() {
        val overlay = fullscreenOverlay ?: return
        overlay.startClose()
        fullscreenOverlay = null
        emit(PopoutEvent.Closed(displayScreen.uuid.toString()))
    }

    private fun emit(event: PopoutEvent) {
        DreamServices.registry.getOrNull(ServiceKeys.POPOUTS)?.emit(event)
    }
}
