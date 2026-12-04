package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.media.sink.VideoFrameSink
import com.dreamdisplays.core.popout.WindowConfig
import com.dreamdisplays.core.protocol.common.packets.PipPin
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.shared.playback.FullscreenMode

/** [Popouts] that delegates to the [ScreenPopout] of each display and pins PiP state on the server. */
class DefaultPopouts : AbstractPopouts() {
    override fun openWindow(displayId: DisplayId, config: WindowConfig): VideoFrameSink? {
        screen(displayId)?.activateWindowMode()
        return null
    }

    override fun openPip(displayId: DisplayId): VideoFrameSink? {
        screen(displayId)?.activatePipMode()
        pin(displayId, pinned = true)
        return null
    }

    override fun close(displayId: DisplayId) {
        val wasPip = isPipOpen(displayId)
        screen(displayId)?.deactivatePopout()
        if (wasPip) pin(displayId, pinned = false)
    }

    override fun openFullscreen(displayId: DisplayId, mode: FullscreenMode) {
        screen(displayId)?.activateFullscreenMode(mode)
    }

    override fun closeFullscreen(displayId: DisplayId) {
        screen(displayId)?.deactivateFullscreen()
    }

    override fun isFullscreenOpen(displayId: DisplayId): Boolean = screen(displayId)?.isFullscreenActive == true

    override fun closeAll() {
        LiveDisplays.current.getScreens().forEach { it.deactivatePopout() }
        PipOverlays.current.closeAll()
    }

    override fun isWindowOpen(displayId: DisplayId): Boolean {
        val screen = screen(displayId) ?: return false
        return screen.isPopoutActive && !isPipOpen(displayId) && !isFullscreenOpen(displayId)
    }

    override fun isPipOpen(displayId: DisplayId): Boolean = PipOverlays.current.getOverlay(displayId) != null

    private fun screen(displayId: DisplayId) = LiveDisplays.current.screens[displayId.uuid]

    private fun pin(displayId: DisplayId, pinned: Boolean) {
        Stores.settings.setPipOpen(displayId.uuid, pinned)
        DreamDisplaysInit.sendPacket(PipPin(displayId.uuid, pinned = pinned))
    }
}
