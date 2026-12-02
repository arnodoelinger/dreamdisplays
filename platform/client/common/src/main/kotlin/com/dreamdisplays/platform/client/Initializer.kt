package com.dreamdisplays.platform.client

import com.dreamdisplays.api.addon.AddonSide
import com.dreamdisplays.api.internal.ApiHolder
import com.dreamdisplays.core.addon.AddonManager
import com.dreamdisplays.core.addon.ClientAddonBinder
import com.dreamdisplays.core.api.DefaultApiBackend
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.runtime.DefaultModuleContext
import com.dreamdisplays.core.runtime.DefaultRuntime
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.source.youtube.NewPipeResolver
import com.dreamdisplays.media.source.youtube.YtDlp
import com.dreamdisplays.media.source.youtube.cache.FormatDiskCache
import com.dreamdisplays.platform.client.displays.ClientDisplayBudget
import com.dreamdisplays.platform.client.runtime.ClientServices
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.modules.*
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.displays.PlacedDisplays
import com.dreamdisplays.platform.client.input.MouseButtons
import com.dreamdisplays.platform.client.managers.*
import com.dreamdisplays.platform.client.net.ProtocolRouter
import com.dreamdisplays.platform.client.net.legacy.LegacyDetector
import com.dreamdisplays.platform.client.render.DisplayYuvRenderTypes
import com.dreamdisplays.platform.client.storage.ClientSettingsStore
import com.dreamdisplays.platform.client.storage.ClientStores
import com.dreamdisplays.platform.client.ui.FullscreenOverlayManager
import com.dreamdisplays.platform.client.ui.MinecraftOverlayRenderContext
import com.dreamdisplays.platform.client.utils.MinecraftScreenUtil
import com.dreamdisplays.util.DreamCoroutines
import com.dreamdisplays.util.OsInfo
import kotlinx.coroutines.*
import net.minecraft.client.Minecraft
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
//? if >=26 {
import net.minecraft.client.gui.GuiGraphicsExtractor

//?} else
/*
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics
//?}
//? if <1.20 {
import com.dreamdisplays.platform.client.ui.compat.GuiGraphics
//?}
*/
import org.slf4j.LoggerFactory

/** Main mod initializer. */
object Initializer {
    const val MOD_ID: String = "dreamdisplays"

    private val logger = LoggerFactory.getLogger(javaClass)
    private val runtime = DefaultRuntime(DefaultModuleContext(DreamServices.registry))
    private val addons = AddonManager(AddonSide.CLIENT, [ClientAddonBinder { ApiHolder.current!!.displays }])
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val qualityRefreshInterval = 2500.milliseconds

    private val defaultModules: List<DreamDisplaysModule> = [
        CoreDisplayModule,
        CorePlaybackModule,
        ClientAudioModule,
        MediaResolverModule,
        ClientOverlayModule,
        ClientInputModule,
        ClientCapabilityModule,
    ]

    val config: Config = Config(File("./config/$MOD_ID"))

    /** Called once during mod startup; initializes config, `yt-dlp`, `FFmpeg`, disk cache, and the focuser thread. */
    fun onModInit(dreamDisplaysMod: Mod) {
        if (!OsInfo.isMac) {
            System.setProperty("java.awt.headless", "false")
        }
        ClientPacketManager.bind(dreamDisplaysMod)

        logger.info("Starting Dream Displays...")
        start()
    }

    private fun start() {
        config.reload()
        ClientStateManager.displaysEnabled = config.displaysEnabled
        ClientSettingsStore.load()
        ClientStores.watched.load()
        ClientStores.custom.load()

        defaultModules.forEach(runtime::registerModule)
        runCatching { runtime.start() }.onFailure {
            runtime.stop()
            throw it
        }
        ApiHolder.attach(DefaultApiBackend(DreamServices.registry, ClientDisplayBudget, addons, PlacedDisplays.hub))
        addons.start()

        YtDlp.prewarmAsync()
        FFmpegBinary.prewarmAsync()
        NativeMedia.prewarmAsync()

        scope.launch {
            runCatching { FormatDiskCache.sweepExpired() }
                .onFailure { e -> logger.warn("Cache sweep failed.", e) }
        }
        Focuser().start()
        scope.launch {
            while (isActive) {
                runCatching { DisplayRegistry.getScreens().forEach(DisplayScreen::reloadQuality) }
                    .onFailure { e -> logger.warn("Quality refresh failed.", e) }
                delay(qualityRefreshInterval)
            }
        }
    }

    /**
     * Called by the platform entrypoint after joining a server: records [serverId] in the client
     * state and restores saved screens.
     */
    fun onServerJoined(serverId: String) {
        ClientStateManager.connectedServerId = serverId
        DisplayRegistry.loadScreensForServer(serverId)
        NewPipeResolver.warmConnection()
    }

    /**
     * Called by the platform entrypoint on disconnect: persists and unloads all screens and resets
     * the per-server flags.
     */
    fun onServerLeft() {
        // Fabric fires its disconnect event on the Netty IO thread
        val mc = Minecraft.getInstance()
        if (!mc.isSameThread) { // Not our problem
            mc.execute(::onServerLeft)
            return
        }

        DisplayRegistry.saveAllScreens()
        DisplayRegistry.unloadAll()
        ClientStateManager.isPremium = false
        ClientStateManager.isAdmin = false
        ClientStateManager.connectedServerId = null
        ProtocolRouter.reset()
        ClientPacketManager.reset()
    }

    /** A v1-only reply arrived: the server's `Dream Displays` is too old to use. */
    fun onLegacyServerDetected() {
        LegacyDetector.onServerDetected()
    }

    /** Decodes and dispatches v2 envelope [bytes] from the `dreamdisplays:v2` channel. */
    fun onV2Packet(bytes: ByteArray) {
        ProtocolRouter.onV2Received(bytes)
    }

    /**
     * Main client tick handler. Detects level changes, manages render-distance unloading / restoring,
     * handles the right-click shortcut, and applies focus-mode blindness.
     */
    fun onEndTick(minecraft: Minecraft) {
        DisplayYuvRenderTypes.solidColorType()
        ClientTickManager.tick(minecraft)
    }

    /** Renders the fullscreen and PiP overlays on the HUD when the player is in-world and no screen is open. */
    //? if >=26 {
    fun onRenderHud(mc: Minecraft, graphics: GuiGraphicsExtractor, partialTick: Float) {
        //?} else
        /*fun onRenderHud(mc: Minecraft, graphics: GuiGraphics, partialTick: Float) {*/
        if (mc.level == null || mc.player == null) return
        if (MinecraftScreenUtil.currentScreen(mc) != null) return
        //? if >=1.21.11 {
        graphics.nextStratum()
        //?}
        FullscreenOverlayManager.renderAll(mc, graphics, partialTick)
        val window = mc.window
        val mouse = mc.mouseHandler
        DreamServices.registry.getOrNull(ClientServices.OVERLAYS)
            ?.renderAll(
                MinecraftOverlayRenderContext(
                    mc,
                    graphics,
                    //? if >=1.21.11 {
                    mouse.getScaledXPos(window).toInt(),
                    mouse.getScaledYPos(window).toInt(),
                    //?} else
                    /*(mouse.xpos() * window.guiScaledWidth / window.screenWidth).toInt(),
                    (mouse.ypos() * window.guiScaledHeight / window.screenHeight).toInt(),*/
                    MouseButtons.hardwareLeftDown(),
                    partialTick,
                )
            )
    }

    /** Routes an outgoing [packet] through protocol negotiation (v2 when available, else v1). */
    fun sendPacket(packet: DreamPacket) {
        ProtocolRouter.send(packet)
    }

    /** Saves screen data to disk, stops all players, and interrupts background threads on mod shutdown. */
    fun onStop() {
        addons.stop()
        ApiHolder.detach()
        runtime.stop()
        DisplayRegistry.saveAllScreens()
        scope.cancel()
        DreamCoroutines.shutdown()
        DisplayRegistry.unloadAll()
        Focuser.instance?.interrupt()
    }
}
