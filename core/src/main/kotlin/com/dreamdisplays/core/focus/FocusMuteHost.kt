package com.dreamdisplays.core.focus

/**
 * Platform access the focus-mute thread needs.
 */
interface FocusMuteHost {
    val muteOnAltTab: Boolean

    /**
     * `true` if the game window has focus, `false` if not,
     * or `null` when no window is available yet.
     */
    fun isWindowFocused(): Boolean?

    /**
     * Applies [muted] to every active display.
     */
    fun setScreensFocusMuted(muted: Boolean)
}
