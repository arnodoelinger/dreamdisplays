package com.dreamdisplays.platform.client

import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.platform.client.config.DreamDisplaysConfig
import com.dreamdisplays.platform.client.display.playback.QualityRefresh
import com.dreamdisplays.platform.client.display.registry.DisplayPersistence
import com.dreamdisplays.platform.client.feature.focus.FocusWatch
import com.dreamdisplays.platform.client.feature.hud.HudLayer
import com.dreamdisplays.platform.client.lifecycle.ClientLifecycle
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.ClientTick
import com.dreamdisplays.platform.client.lifecycle.scope.ClientScopes
import com.dreamdisplays.platform.client.network.ServerSession
import com.dreamdisplays.platform.client.network.legacy.LegacyServers
import com.dreamdisplays.platform.client.network.packet.Packets
import com.dreamdisplays.platform.client.network.protocol.ProtocolRouter
import com.dreamdisplays.platform.client.runtime.ClientRuntime
import com.dreamdisplays.platform.client.runtime.Prewarm
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.util.OsInfo
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.io.File

/**
 * The loader-facing entry point.
 */
object DreamDisplaysInit {
    const val MOD_ID: String = "dreamdisplays"

    private val logger = LoggerFactory.getLogger(javaClass)

    private val systems: List<ClientSystem> = [
        ClientScopes,
        ClientRuntime,
        ServerSession,
        DisplayPersistence,
        ClientTick,
        FocusWatch,
        QualityRefresh,
        Prewarm,
    ]

    val config: DreamDisplaysConfig = DreamDisplaysConfig(File("./config/$MOD_ID"))

    /**
     * Binds the loader's packet sender and starts every client system.
     */
    fun onModInit(dreamDisplaysMod: DreamDisplaysMod) {
        if (!OsInfo.isMac) {
            System.setProperty("java.awt.headless", "false")
        }
        Packets.current.bind(dreamDisplaysMod)

        logger.info("Starting Dream Displays...")
        systems.forEach(ClientLifecycle::install)
        ClientLifecycle.start()
    }

    /**
     * The player joined the server [serverId].
     */
    fun onServerJoined(serverId: String) = ClientLifecycle.joinWorld(serverId)

    /**
     * The player disconnected; safe from any thread.
     */
    fun onServerLeft() = ClientLifecycle.leaveWorld()

    /**
     * A v1-only reply arrived: the server's `Dream Displays` is too old
     * to use.
     */
    fun onLegacyServerDetected() {
        LegacyServers.onServerDetected()
    }

    /**
     * Decodes and dispatches v2 envelope [bytes] from the `dreamdisplays:v2` channel.
     */
    fun onV2Packet(bytes: ByteArray) {
        ProtocolRouter.onV2Received(bytes)
    }

    /**
     * End of a client tick.
     */
    fun onEndTick(minecraft: Minecraft) = ClientLifecycle.tick(minecraft)

    /**
     * Draws the display overlays on the HUD.
     */
    fun onRenderHud(mc: Minecraft, graphics: GuiGraphicsCompat, partialTick: Float) =
        HudLayer.render(mc, graphics, partialTick)

    /**
     * Routes an outgoing [packet] through protocol negotiation
     * (v2 when available, else v1).
     */
    fun sendPacket(packet: DreamPacket) {
        ProtocolRouter.send(packet)
    }

    /**
     * The game is shutting down: stops every client system.
     */
    fun onStop() = ClientLifecycle.stop()
}
