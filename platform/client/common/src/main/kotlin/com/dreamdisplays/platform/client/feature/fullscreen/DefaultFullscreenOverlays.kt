package com.dreamdisplays.platform.client.feature.fullscreen

import com.dreamdisplays.core.protocol.common.packets.FullscreenAck
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.network.protocol.ProtocolRouter
import com.dreamdisplays.shared.playback.FullscreenAckAction
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.PauseScreen

/**
 * [FullscreenOverlays] where Esc minimizes a server-forced session and
 * dismisses a player-opened one.
 */
class DefaultFullscreenOverlays : AbstractFullscreenOverlays() {
    private var screenWasOpen = false

    override fun onClientTick(mc: Minecraft) {
        val screen = Screens.currentScreen(mc)
        val overlay = active
        if (overlay != null && !screenWasOpen && screen is PauseScreen) {
            Screens.setScreen(mc, null)
            if (overlay.forced) {
                overlay.displayScreen.minimizeFullscreenToPip()
                overlay.sessionId?.let { ProtocolRouter.send(FullscreenAck(it, FullscreenAckAction.MINIMIZED.wire)) }
            } else {
                overlay.displayScreen.deactivateFullscreen()
                overlay.sessionId?.let { ProtocolRouter.send(FullscreenAck(it, FullscreenAckAction.DISMISSED.wire)) }
            }
        }
        screenWasOpen = screen != null
    }
}
