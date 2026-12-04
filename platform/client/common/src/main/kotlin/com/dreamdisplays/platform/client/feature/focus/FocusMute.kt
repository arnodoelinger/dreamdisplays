package com.dreamdisplays.platform.client.feature.focus

import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.core.focus.FocusMuteHost
import com.dreamdisplays.core.focus.FocusMuteThread
import net.minecraft.client.Minecraft

/** Starts the core focus-mute thread against the Minecraft window and display registry. */
class FocusMute : FocusMuteThread(ClientFocusMuteHost, POLL_INTERVAL_MS) {
    init {
        instance = this
    }

    companion object {
        private const val POLL_INTERVAL_MS = 250L

        @Volatile
        var instance: FocusMute? = null; private set
    }
}

private object ClientFocusMuteHost : FocusMuteHost {
    override val muteOnAltTab: Boolean get() = ClientState.current.config.muteOnAltTab

    override fun isWindowFocused(): Boolean? =
        runCatching { Minecraft.getInstance() }.getOrNull()?.isWindowActive

    override fun setScreensFocusMuted(muted: Boolean) {
        for (screen in LiveDisplays.current.getScreens()) {
            screen.setFocusMuted(muted)
        }
    }
}
