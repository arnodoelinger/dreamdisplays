package com.dreamdisplays.platform.client

import com.dreamdisplays.platform.client.runtime.ClientServices

//? if >=1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
//?} else
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback*/
//? if >=26 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
//?} else
/*
//? if ==1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents
//?}
//? if <1.21.11 {
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
//?}
*/
//? if >=1.21.11 {
import net.minecraft.resources.Identifier
//?} else
/*import net.minecraft.resources.ResourceLocation as Identifier*/
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.net.legacy.LegacyProbe
import com.dreamdisplays.platform.client.net.V2Payload
import com.dreamdisplays.platform.client.platform.FabricPlatformIntegrationProvider
import com.dreamdisplays.platform.client.render.screen.ScreenRenderer
//? if >=26.2 {
import com.dreamdisplays.platform.client.compat.render.draw.SubmitTarget
//?}
//? if >=26 <26.2 {
import com.dreamdisplays.platform.client.compat.render.draw.BufferSourceTarget
//?}
import com.dreamdisplays.platform.client.render.unshaded.UnshadedDisplayPass
import com.mojang.blaze3d.vertex.PoseStack
import net.fabricmc.api.ClientModInitializer
import com.dreamdisplays.platform.client.input.DisplayMenuInputHandler
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.minecraft.world.InteractionResult
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
//? if <1.19.4 {
import com.dreamdisplays.platform.client.input.MouseButtons
import com.dreamdisplays.platform.client.ui.FullscreenOverlayManager
import com.dreamdisplays.platform.client.ui.MinecraftOverlayRenderContext
import com.dreamdisplays.platform.client.ui.compat.GuiGraphics
import com.dreamdisplays.platform.client.utils.MinecraftScreenUtil
//?}
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
//? if >=1.20.5 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
//?} else
/*import com.dreamdisplays.platform.client.net.compat.CompatPayloads
import com.dreamdisplays.platform.client.net.compat.CustomPacketPayload*/
import net.fabricmc.loader.api.FabricLoader
import com.dreamdisplays.platform.client.render.backend.ModPresence

class Client : ClientModInitializer, Mod {
    override fun onInitializeClient() {
        ModPresence.install { FabricLoader.getInstance().isModLoaded(it) }

        // The Platform must be in the registry before onModInit so Initializer
        // can start the module runtime during bootstrap.
        DreamServices.registry.register(CoreServices.PLATFORM, FabricPlatformIntegrationProvider.create())
        Initializer.onModInit(this)

        // Note: PayloadTypeRegistry registrations are done in platform/server/ (it's a main entrypoint)
        // which runs on both integrated and dedicated servers, before the client entrypoint.

        //? if >=1.20.5 {
        // Protocol v2: every packet arrives as one opaque envelope payload
        ClientPlayNetworking.registerGlobalReceiver(V2Payload.TYPE) { payload, _ ->
            Initializer.onV2Packet(payload.bytes)
        }

        // Protocol v1 is unsupported; a v1 reply only tells us the server is outdated
        ClientPlayNetworking.registerGlobalReceiver(LegacyProbe.Premium.PACKET_ID) { _, _ ->
            Initializer.onLegacyServerDetected()
        }
        //?} else
        /*
        ClientPlayNetworking.registerGlobalReceiver(V2Payload.TYPE.id()) { client, _, buf, _ ->
            val bytes = ByteArray(buf.readableBytes()).also(buf::readBytes)
            client.execute { Initializer.onV2Packet(bytes) }
        }
        ClientPlayNetworking.registerGlobalReceiver(LegacyProbe.Premium.PACKET_ID.id()) { client, _, _, _ ->
            client.execute { Initializer.onLegacyServerDetected() }
        }*/

        //? if >=26 {
        //? if >=26.2 {
        LevelRenderEvents.BEFORE_GIZMOS.register { context ->
            val mc = Minecraft.getInstance()
            if (mc.level != null && mc.player != null) {
                val stack = context.poseStack()
                val camera = mainCamera(mc)
                UnshadedDisplayPass.capture(stack, camera)
                ScreenRenderer.render(camera, SubmitTarget(stack, context.submitNodeCollector()))
            }
        }
        //?} else
        /*LevelRenderEvents.BEFORE_TRANSLUCENT_TERRAIN.register { context ->
            val mc = Minecraft.getInstance()
            if (mc.level != null && mc.player != null) {
                val stack = context.poseStack()
                val camera = mainCamera(mc)
                UnshadedDisplayPass.capture(stack, camera)
                ScreenRenderer.render(camera, BufferSourceTarget(stack, context.bufferSource()))
            }
        }*/

        LevelRenderEvents.END_MAIN.register { _ ->
            val mc = Minecraft.getInstance()
            if (mc.level != null && mc.player != null) {
                // Render popout windows after all Minecraft / mod rendering is submitted,
                // so any GL-context switch (macOS GLFW backend) does not disturb in-flight commands.
                DisplayRegistry.getScreens().forEach { it.renderPopout() }
            }
        }

        //?} else
        /*WorldRenderEvents.AFTER_ENTITIES.register { context ->
            val mc = Minecraft.getInstance()
            if (mc.level != null && mc.player != null) {
                val stack = worldPoseStack(context)
                val camera = mainCamera(mc)
                UnshadedDisplayPass.capture(stack, camera)
                ScreenRenderer.render(stack, camera)
                DisplayRegistry.getScreens().forEach { it.renderPopout() }
            }
        }*/

        //? if >=26 {
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register { _, state -> !isDisplayBlock(state.pos()) }
        //?} else
        /*
        //? if ==1.21.11 {
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register { _, state -> !isDisplayBlock(state.pos()) }
        //?}
        //? if <1.21.11 {
        WorldRenderEvents.BLOCK_OUTLINE.register { _, context -> !isDisplayBlock(context.blockPos()) }
        //?}
        */

        //? if >=1.21.11 {
        //? if >=26.4 {
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(Initializer.MOD_ID, "pip_overlay")
        ) { graphics ->
            Initializer.onRenderHud(
                Minecraft.getInstance(), graphics,
                graphics.deltaTracker().getGameTimeDeltaPartialTick(false)
            )
        }
        //?} else
        /*HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath(Initializer.MOD_ID, "pip_overlay")
        ) { graphics, deltaTracker ->
            Initializer.onRenderHud(
                Minecraft.getInstance(), graphics,
                deltaTracker.getGameTimeDeltaPartialTick(false)
            )
        }*/
        //?} else
        /*HudRenderCallback.EVENT.register { graphics, deltaTracker ->
            Initializer.onRenderHud(
                Minecraft.getInstance(),
                //? if >=1.20 {
                graphics,
                //?}
                //? if <1.20 {
                com.dreamdisplays.platform.client.ui.compat.GuiGraphics(graphics),
                //?}
                //? if >=1.21.1 {
                deltaTracker.getGameTimeDeltaPartialTick(false)
                //?}
                //? if <1.21.1 {
                deltaTracker
                //?}
            )
        }*/

        ClientTickEvents.END_CLIENT_TICK.register { Initializer.onEndTick(it) }

        UseBlockCallback.EVENT.register { _, world, _, _ ->
            if (!world.isClientSide) InteractionResult.PASS
            else if (DisplayMenuInputHandler.tryOpenFromWorld()) InteractionResult.FAIL
            else InteractionResult.PASS
        }

        ClientPlayConnectionEvents.JOIN.register { _, _, client ->
            if (client.level != null && client.player != null) {
                val serverId = if (client.isLocalServer) "singleplayer"
                else client.currentServer?.ip ?: "unknown"
                Initializer.onServerJoined(serverId)
            }
        }

        ClientPlayConnectionEvents.DISCONNECT.register { _, _ ->
            Initializer.onServerLeft()
        }

        ClientLifecycleEvents.CLIENT_STOPPING.register { Initializer.onStop() }

        //? if <1.19.4 {
        registerLegacyScreenOverlays()
        //?}
    }

    override fun sendPacket(packet: CustomPacketPayload) {
        //? if >=1.20.5 {
        ClientPlayNetworking.send(packet)
        //?} else
        /*ClientPlayNetworking.send(packet.type().id(), CompatPayloads.encode(packet))*/
    }

    //? if <1.19.4 {
    private fun registerLegacyScreenOverlays() {
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.BEFORE_INIT.register { mc, screen, _, _ ->
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeRender(screen).register { _, pose, _, _, tickDelta ->
                if (FullscreenOverlayManager.isEmpty) return@register
                FullscreenOverlayManager.onClientTick(mc)
                if (FullscreenOverlayManager.isEmpty) return@register
                if (MinecraftScreenUtil.isTransientLoadingScreen(MinecraftScreenUtil.currentScreen(mc))) return@register
                FullscreenOverlayManager.renderAll(mc, GuiGraphics(pose), tickDelta)
            }
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register { _, pose, mouseX, mouseY, tickDelta ->
                val graphics = GuiGraphics(pose)
                if (!FullscreenOverlayManager.isEmpty &&
                    MinecraftScreenUtil.isTransientLoadingScreen(MinecraftScreenUtil.currentScreen(mc))
                ) {
                    FullscreenOverlayManager.renderAll(mc, graphics, tickDelta)
                }
                val overlays = DreamServices.registry.getOrNull(ClientServices.OVERLAYS) ?: return@register
                if (overlays.isEmpty) return@register
                overlays.renderAll(
                    MinecraftOverlayRenderContext(mc, graphics, mouseX, mouseY, MouseButtons.hardwareLeftDown(), tickDelta)
                )
            }
        }
    }
    //?}

    private fun isDisplayBlock(pos: BlockPos): Boolean =
        DisplayRegistry.getScreens().any { it.isInScreen(pos) }

    private fun mainCamera(mc: Minecraft): Camera {
        //? if >=26.2 {
        return mc.gameRenderer.mainCamera()
        //?} else
        /*return mc.gameRenderer.getMainCamera()*/
    }

    private fun worldPoseStack(context: Any): PoseStack =
        runCatching { context.javaClass.getMethod("matrixStack") }
            .getOrElse { context.javaClass.getMethod("matrices") }
            .invoke(context) as PoseStack
}
