package com.dreamdisplays.platform.client.display.mode

import com.dreamdisplays.platform.client.ui.FullscreenOverlay
import com.dreamdisplays.platform.client.ui.PipOverlay
import com.dreamdisplays.platform.client.ui.VideoPopoutWindow

/**
 * Where a display's video is shown besides its block in the world.
 *
 * Each state holds the surface it draws to, so a mode without its surface,
 * or PiP together with fullscreen, cannot exist.
 */
sealed interface DisplayMode {
    data object InWorld : DisplayMode

    data class Window(val window: VideoPopoutWindow) : DisplayMode

    data class Pip(val overlay: PipOverlay) : DisplayMode

    data class Fullscreen(val overlay: FullscreenOverlay, val loop: Boolean, val behind: Window? = null) : DisplayMode
}

/**
 * The open OS window in this mode, including one kept behind fullscreen.
 */
val DisplayMode.window: VideoPopoutWindow?
    get() = when (this) {
        is DisplayMode.Window -> window
        is DisplayMode.Fullscreen -> behind?.window
        else -> null
    }

/**
 * `true` unless the video is shown only in the world; popped-out displays
 * ignore distance and budget.
 */
val DisplayMode.isPoppedOut: Boolean get() = this !is DisplayMode.InWorld
