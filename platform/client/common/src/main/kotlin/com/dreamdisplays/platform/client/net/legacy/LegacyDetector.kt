package com.dreamdisplays.platform.client.net.legacy

import com.dreamdisplays.platform.client.managers.ClientPacketManager
import com.dreamdisplays.platform.client.net.ProtocolRouter
import com.dreamdisplays.platform.client.ui.ClientMessage
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory

/** Detects servers that only speak protocol v1 and tells the player once that displays are disabled there. */
object LegacyDetector {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Volatile
    private var outdatedServerReported: Boolean = false

    /** Sends the v1 `version` probe; only v1-only servers answer it. */
    fun sendProbe(modVersion: String) {
        ClientPacketManager.send(LegacyProbe.Version(modVersion))
    }

    /** A v1 reply arrived: the server's `Dream Displays` is too old, so tell the player once. */
    fun onServerDetected() {
        if (ProtocolRouter.v2Negotiated || outdatedServerReported) return
        outdatedServerReported = true
        logger.warn("Server runs a Dream Displays version that only supports protocol v1; displays are disabled.")
        val mc = Minecraft.getInstance()
        mc.execute {
            val message = ClientMessage.MESSAGE_OUTDATED_SERVER.component()
                .withStyle(ChatFormatting.RED)
            //? if >=26.2 {
            mc.gui.chatListener().handleSystemMessage(message, false)
            //?}
            //? if >=26.1 <26.2 {
            mc.gui.chat.addClientSystemMessage(message)
            //?}
            //? if <26.1 {
            mc.gui.chat.addMessage(message)
            //?}
        }
    }

    /** Clears the once-per-connection flag on disconnect. */
    fun reset() {
        outdatedServerReported = false
    }
}
