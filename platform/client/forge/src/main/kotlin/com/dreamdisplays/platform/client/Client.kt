//? if >=1.19 {
package com.dreamdisplays.platform.client

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.input.MenuKey
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.compat.minecraft.network.CustomPacketPayload
import com.dreamdisplays.core.overlay.CrosshairPolicy
import com.dreamdisplays.core.overlay.OverlayManager
import com.dreamdisplays.platform.client.platform.ForgePlatformIntegrationProvider
import com.dreamdisplays.platform.client.render.screen.ScreenRenderer
import com.dreamdisplays.platform.client.render.unshaded.UnshadedDisplayPass
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.ui.MinecraftOverlayRenderContext
import com.dreamdisplays.platform.client.ui.config.ClothConfigScreen
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.compat.minecraft.network.CompatPayloads
//? if <1.20 {
import com.dreamdisplays.platform.client.ui.compat.GuiGraphics
//?}
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket
import net.minecraft.world.InteractionResult
import net.minecraftforge.client.ConfigScreenHandler
import net.minecraftforge.client.event.ClientPlayerNetworkEvent
import net.minecraftforge.client.event.RenderGuiEvent
import net.minecraftforge.client.event.RenderGuiOverlayEvent
import net.minecraftforge.client.event.RenderHighlightEvent
import net.minecraftforge.client.event.RenderLevelStageEvent
import net.minecraftforge.client.event.ScreenEvent
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.GameShuttingDownEvent
import net.minecraftforge.event.TickEvent
import net.minecraftforge.event.entity.player.PlayerInteractEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.ModList
import net.minecraftforge.fml.ModLoadingContext
import com.dreamdisplays.platform.client.render.backend.ModPresence

/**
 * `Forge` client side, brought up by `ForgeServer` on the client dist.
 */
object Client : DreamDisplaysMod {
    private val hiddenHudOverlays = listOf(
        VanillaGuiOverlay.HOTBAR, VanillaGuiOverlay.ARMOR_LEVEL, VanillaGuiOverlay.FOOD_LEVEL,
        VanillaGuiOverlay.AIR_LEVEL, VanillaGuiOverlay.MOUNT_HEALTH, VanillaGuiOverlay.JUMP_BAR,
        VanillaGuiOverlay.EXPERIENCE_BAR, VanillaGuiOverlay.ITEM_NAME, VanillaGuiOverlay.PLAYER_HEALTH,
        VanillaGuiOverlay.CHAT_PANEL, VanillaGuiOverlay.SCOREBOARD, VanillaGuiOverlay.PLAYER_LIST,
        VanillaGuiOverlay.BOSS_EVENT_PROGRESS,
    ).map { it.id() }.toSet()

    /**
     * Registers the client side.
     */
    fun init() {
        ModPresence.install { ModList.get().isLoaded(it) }
        if (ModList.get().isLoaded("cloth_config")) {
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory::class.java) {
                ConfigScreenHandler.ConfigScreenFactory { _, parent -> ClothConfigScreen.create(parent) }
            }
        }

        DreamServices.registry.register(CoreServices.PLATFORM, ForgePlatformIntegrationProvider.create())
        DreamDisplaysInit.onModInit(this)

        MinecraftForge.EVENT_BUS.register(this)
    }

    /**
     * On server join event.
     */
    @SubscribeEvent
    fun onLogin(event: ClientPlayerNetworkEvent.LoggingIn) {
        val mc = Minecraft.getInstance()
        if (mc.level != null && mc.player != null) {
            val serverId = if (mc.hasSingleplayerServer()) "singleplayer"
            else mc.currentServer?.ip ?: "unknown"
            DreamDisplaysInit.onServerJoined(serverId)
        }
    }

    /**
     * On server leave event.
     */
    @SubscribeEvent
    fun onDisconnect(event: ClientPlayerNetworkEvent.LoggingOut) {
        DreamDisplaysInit.onServerLeft()
    }

    /**
     * On client shutdown.
     */
    @SubscribeEvent
    fun onShutdown(event: GameShuttingDownEvent) {
        DreamDisplaysInit.onStop()
    }

    /**
     * On level rendering.
     */
    @SubscribeEvent
    fun onRenderLevel(event: RenderLevelStageEvent) {
        val mc = Minecraft.getInstance()
        if (mc.level == null || mc.player == null) return
        when (event.stage) {
            RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES -> {
                UnshadedDisplayPass.capture(event.poseStack, event.camera)
                ScreenRenderer.render(event.poseStack, event.camera)
            }
            //? if >=1.20 {
            RenderLevelStageEvent.Stage.AFTER_LEVEL -> UnshadedDisplayPass.drawPending()
            //?} else
            /*RenderLevelStageEvent.Stage.AFTER_WEATHER -> UnshadedDisplayPass.drawPending()*/
            else -> Unit
        }
    }

    /**
     * On block highlight.
     */
    @SubscribeEvent
    fun onRenderBlockHighlight(event: RenderHighlightEvent.Block) {
        if (isDisplayBlock(event.target.blockPos)) {
            event.isCanceled = true
        }
    }

    /**
     * On block use.
     */
    @SubscribeEvent
    fun onUseBlock(event: PlayerInteractEvent.RightClickBlock) {
        if (!event.level.isClientSide) return
        if (MenuKey.tryOpenFromWorld()) {
            event.cancellationResult = InteractionResult.FAIL
            event.isCanceled = true
        }
    }

    /**
     * On client tick.
     */
    @SubscribeEvent
    fun onClientTick(event: TickEvent.ClientTickEvent) {
        if (event.phase == TickEvent.Phase.END) DreamDisplaysInit.onEndTick(Minecraft.getInstance())
    }

    /**
     * On GUI rendering.
     */
    @SubscribeEvent
    fun onRenderGui(event: RenderGuiEvent.Post) {
        //? if >=1.20 {
        DreamDisplaysInit.onRenderHud(Minecraft.getInstance(), event.guiGraphics, event.partialTick)
        //?} else
        /*DreamDisplaysInit.onRenderHud(Minecraft.getInstance(), GuiGraphics(event.poseStack), event.partialTick)*/
        LiveDisplays.current.getScreens().forEach { it.renderPopout() }
    }

    /**
     * On overlay rendering.
     */
    @SubscribeEvent
    fun onRenderOverlay(event: RenderGuiOverlayEvent.Pre) {
        val id = event.overlay.id()
        if (id == VanillaGuiOverlay.CROSSHAIR.id()) {
            val suppress = DreamServices.registry.getOrNull(ServiceKeys.CROSSHAIR)
                ?.shouldSuppressCrosshair()
                ?: ClientState.current.isOnScreen
            if (suppress) event.isCanceled = true
        } else if (id in hiddenHudOverlays && FullscreenOverlays.current.shouldHideVanillaHud) {
            event.isCanceled = true
        }
    }

    /**
     * On screen pre-rendering.
     */
    @SubscribeEvent
    fun onScreenRenderPre(event: ScreenEvent.Render.Pre) {
        if (FullscreenOverlays.current.isEmpty) return
        val mc = Minecraft.getInstance()
        FullscreenOverlays.current.onClientTick(mc)
        if (FullscreenOverlays.current.isEmpty) return
        if (Screens.isTransientLoadingScreen(Screens.currentScreen(mc))) return
        //? if >=1.20 {
        FullscreenOverlays.current.renderAll(mc, event.guiGraphics, event.partialTick)
        //?} else
        /*FullscreenOverlays.current.renderAll(mc, GuiGraphics(event.poseStack), event.partialTick)*/
    }

    /**
     * On screen render post.
     */
    @SubscribeEvent
    fun onScreenRenderPost(event: ScreenEvent.Render.Post) {
        val mc = Minecraft.getInstance()
        //? if >=1.20 {
        val graphics = event.guiGraphics
        //?} else
        /*val graphics = GuiGraphics(event.poseStack)*/
        if (!FullscreenOverlays.current.isEmpty &&
            Screens.isTransientLoadingScreen(Screens.currentScreen(mc))
        ) {
            FullscreenOverlays.current.renderAll(mc, graphics, event.partialTick)
        }
        val overlays = DreamServices.registry.getOrNull(ServiceKeys.OVERLAYS) ?: return
        if (overlays.isEmpty) return
        overlays.renderAll(
            MinecraftOverlayRenderContext(
                mc, graphics, event.mouseX, event.mouseY, MouseButtons.hardwareLeftDown(), event.partialTick,
            )
        )
    }

    override fun sendPacket(packet: CustomPacketPayload) {
        Minecraft.getInstance().connection?.send(ServerboundCustomPayloadPacket(packet.type().id(), CompatPayloads.encode(packet)))
    }

    private fun isDisplayBlock(pos: BlockPos): Boolean =
        LiveDisplays.current.getScreens().any { it.isInScreen(pos) }
}
//?}
