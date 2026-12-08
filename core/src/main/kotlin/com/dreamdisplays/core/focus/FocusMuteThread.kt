package com.dreamdisplays.core.focus

/**
 * Daemon thread that polls window focus and mutes displays while the game
 * is unfocused.
 */
open class FocusMuteThread(
    private val host: FocusMuteHost,
    private val pollIntervalMs: Long,
) : Thread() {
    init {
        isDaemon = true
        name = "window-focus-mute-thread"
    }

    override fun run() {
        while (true) {
            if (host.muteOnAltTab) {
                val focused = host.isWindowFocused()
                if (focused != null) host.setScreensFocusMuted(!focused)
            }
            try {
                sleep(pollIntervalMs)
            } catch (_: InterruptedException) {
                currentThread().interrupt()
                break
            }
        }
    }
}
