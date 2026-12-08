package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.core.overlay.PipCorner
import com.dreamdisplays.core.popout.PopoutEvent
import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.platform.client.display.mode.DisplayMode
import com.dreamdisplays.platform.client.display.mode.window
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.platform.client.render.upload.toUploadFormat
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.ui.PipOverlay
import com.dreamdisplays.platform.client.ui.VideoPopoutWindow
import com.dreamdisplays.shared.playback.FullscreenMode
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer

/**
 * Moves one display between its [DisplayMode]s, opening and closing the surfaces each needs
 * and feeding frames to whatever the current mode shows.
 */
class ScreenPopout(
    private val displayScreen: DisplayScreen,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    private var popoutWindow: VideoPopoutWindow? = null
    private var currentPlayer: MediaPlayer? = null
    private var contentAspect: () -> Double = { 16.0 / 9.0 }

    var mode: DisplayMode = DisplayMode.InWorld
        private set

    /**
     * Re-attaches the current mode's frame sinks to [player] after a player swap.
     */
    fun attachTo(player: MediaPlayer, contentAspect: () -> Double) {
        currentPlayer = player
        this.contentAspect = contentAspect
        rewireSink()
    }

    /**
     * Draws the latest frame into the popout window, if one is open.
     */
    fun renderFrame() {
        popoutWindow?.renderFrame()
    }

    /**
     * Opens (or re-sizes) the OS window; replaces PiP, and stays behind an open fullscreen.
     */
    fun activateWindowMode(player: MediaPlayer, textureWidth: Int, textureHeight: Int, contentAspect: () -> Double) {
        if (!VideoPopoutWindow.isAvailable) return
        currentPlayer = player
        this.contentAspect = contentAspect
        (mode as? DisplayMode.Pip)?.let { closePip(it) }

        val w = textureWidth.takeIf { it > 0 } ?: 1280
        val h = textureHeight.takeIf { it > 0 } ?: 720
        val win = runCatching { (popoutWindow ?: createWindow()).also { it.open(w, h) } }
            .onFailure { e ->
                logger.warn("Could not open window: ${e.message}.")
                emit(PopoutEvent.BackendFailed(displayScreen.uuid.toString(), e.message))
            }
            .getOrNull()
        if (win == null) {
            if (mode is DisplayMode.Pip) mode = DisplayMode.InWorld
            rewireSink()
            return
        }
        val window = DisplayMode.Window(win)
        mode = when (val current = mode) {
            is DisplayMode.Fullscreen -> current.copy(behind = window)
            else -> window
        }
        rewireSink()
    }

    /**
     * Opens a PiP overlay at [corner], closing any window and fullscreen first.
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
        closeAll()
        val overlay = PipOverlay(displayScreen, corner, interactive, initialSizeFraction)
        if (PipOverlays.current.add(overlay)) {
            mode = DisplayMode.Pip(overlay)
            emit(PopoutEvent.Opened(displayScreen.uuid.toString()))
        } else {
            logger.warn("No PiP corners available.")
        }
        rewireSink()
    }

    /**
     * Opens the fullscreen overlay over any open window, replacing PiP or an older fullscreen.
     */
    fun activateFullscreenMode(
        player: MediaPlayer,
        mode: FullscreenMode,
        forced: Boolean,
        sessionId: String?,
        loop: Boolean,
        contentAspect: () -> Double,
    ) {
        currentPlayer = player
        this.contentAspect = contentAspect
        val behind = when (val current = this.mode) {
            is DisplayMode.Window -> current
            is DisplayMode.Fullscreen -> current.behind.also { closeFullscreenOverlay(current) }
            is DisplayMode.Pip -> null.also { closePip(current) }
            DisplayMode.InWorld -> null
        }
        val overlay = FullscreenOverlays.current.open(displayScreen, mode, forced, sessionId)
        this.mode = DisplayMode.Fullscreen(overlay, loop, behind)
        rewireSink()
        emit(PopoutEvent.Opened(displayScreen.uuid.toString()))
    }

    /**
     * Closes the fullscreen overlay, going back to the window it covered, if any.
     */
    fun deactivateFullscreen(player: MediaPlayer?) {
        player?.let { currentPlayer = it }
        val current = mode as? DisplayMode.Fullscreen ?: return
        closeFullscreenOverlay(current)
        mode = current.behind ?: DisplayMode.InWorld
        rewireSink()
    }

    /**
     * Swaps fullscreen for a PiP overlay in one step.
     */
    fun minimizeFullscreenToPip(player: MediaPlayer?, interactive: Boolean = true) {
        val mp = player ?: currentPlayer ?: return
        if (mode !is DisplayMode.Fullscreen) return
        activatePipMode(mp, PipCorner.BOTTOM_RIGHT, interactive, initialSizeFraction = 0.33f, contentAspect = contentAspect)
    }

    /**
     * Back to [DisplayMode.InWorld], closing every surface and detaching the frame sink.
     */
    fun deactivate(player: MediaPlayer?) {
        player?.setPopoutSink(null)
        closeAll()
    }

    /**
     * Tears down every surface without close animations when the display is unregistered.
     */
    fun unregister(player: MediaPlayer?) {
        player?.setPopoutSink(null)
        popoutWindow?.let { if (it.isOpen) it.close() }
        PipOverlays.current.remove(displayScreen)
        FullscreenOverlays.current.remove(displayScreen)
        val wasPip = mode is DisplayMode.Pip
        mode = DisplayMode.InWorld
        if (wasPip) emit(PopoutEvent.Closed(displayScreen.uuid.toString()))
    }

    private fun createWindow(): VideoPopoutWindow =
        VideoPopoutWindow(displayScreen.uuid.toString(), ::onWindowClosed).also { created ->
            popoutWindow = created
            created.on { event -> emit(event) }
        }

    // The player closed the OS window itself
    private fun onWindowClosed() {
        mode = when (val current = mode) {
            is DisplayMode.Window -> DisplayMode.InWorld
            is DisplayMode.Fullscreen -> current.copy(behind = null)
            else -> current
        }
        rewireSink()
    }

    private fun closeAll() {
        when (val current = mode) {
            DisplayMode.InWorld -> {}
            is DisplayMode.Window -> closeWindow()
            is DisplayMode.Pip -> closePip(current)
            is DisplayMode.Fullscreen -> {
                if (current.behind != null) closeWindow()
                closeFullscreenOverlay(current)
            }
        }
        mode = DisplayMode.InWorld
    }

    private fun closeWindow() {
        popoutWindow?.let { if (it.isOpen) it.close() }
    }

    private fun closePip(pip: DisplayMode.Pip) {
        pip.overlay.startClose()
        emit(PopoutEvent.Closed(displayScreen.uuid.toString()))
    }

    private fun closeFullscreenOverlay(fullscreen: DisplayMode.Fullscreen) {
        fullscreen.overlay.startClose()
        emit(PopoutEvent.Closed(displayScreen.uuid.toString()))
    }

    private fun rewireSink() {
        val player = currentPlayer ?: return
        val aspect = contentAspect
        val current = mode
        val targets = buildList<(ByteBuffer, Int, Int, FramePixelFormat) -> Unit> {
            current.window?.let { win ->
                add { buf, fw, fh, format -> win.updateFrame(buf, fw, fh, aspect(), format.toUploadFormat()) }
            }
            when (current) {
                is DisplayMode.Pip -> add { buf, fw, fh, format ->
                    current.overlay.updateFrame(buf, fw, fh, aspect(), format.toUploadFormat())
                }
                is DisplayMode.Fullscreen -> add { buf, fw, fh, format ->
                    current.overlay.updateFrame(buf, fw, fh, aspect(), format.toUploadFormat())
                }
                else -> {}
            }
        }
        when (targets.size) {
            0 -> player.setPopoutSink(null)
            1 -> player.setPopoutSink(targets[0])
            else -> player.setPopoutSink { buf, fw, fh, format -> for (t in targets) t(buf, fw, fh, format) }
        }
    }

    private fun emit(event: PopoutEvent) {
        DreamServices.registry.getOrNull(ServiceKeys.POPOUTS)?.emit(event)
    }
}
