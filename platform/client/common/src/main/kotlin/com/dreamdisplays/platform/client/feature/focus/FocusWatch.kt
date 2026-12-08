package com.dreamdisplays.platform.client.feature.focus

import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import com.dreamdisplays.platform.client.runtime.ClientState
import net.minecraft.client.Minecraft

/**
 * Mutes displays while the game window is unfocused.
 *
 * Polled on the client thread every few ticks.
 */
object FocusWatch : ClientSystem("focus-watch", Stage.FEATURES) {
    private const val POLL_EVERY_TICKS = 5

    private var ticks = 0

    override fun onTick(minecraft: Minecraft) {
        if (++ticks < POLL_EVERY_TICKS) return
        ticks = 0
        if (!ClientState.current.config.muteOnAltTab) return
        val muted = !minecraft.isWindowActive
        LiveDisplays.current.getScreens().forEach { it.setFocusMuted(muted) }
    }
}
