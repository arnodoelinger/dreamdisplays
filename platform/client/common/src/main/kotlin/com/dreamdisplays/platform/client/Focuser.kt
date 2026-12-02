package com.dreamdisplays.platform.client

import com.dreamdisplays.core.focus.FocusMuteHost
import com.dreamdisplays.core.focus.FocusMuteThread
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.managers.ClientStateManager
import net.minecraft.client.Minecraft

/** Starts the core focus-mute thread against the Minecraft window and display registry. */
class Focuser : FocusMuteThread(ClientFocusMuteHost, POLL_INTERVAL_MS) {
    init {
        instance = this
    }

    companion object {
        private const val POLL_INTERVAL_MS = 250L

        @Volatile
        var instance: Focuser? = null; private set
    }
}

/** [FocusMuteHost] over the Minecraft window and the display registry. */
private object ClientFocusMuteHost : FocusMuteHost {
    override val muteOnAltTab: Boolean get() = ClientStateManager.config.muteOnAltTab

    override fun isWindowFocused(): Boolean? =
        runCatching { Minecraft.getInstance() }.getOrNull()?.isWindowActive

    override fun setScreensFocusMuted(muted: Boolean) {
        for (screen in DisplayRegistry.getScreens()) {
            screen.setFocusMuted(muted)
        }
    }
}
