package com.dreamdisplays.platform.client.feature.hud

import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.compat.minecraft.gui.HudCompat
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.compat.minecraft.input.MousePosition
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.MinecraftOverlayRenderContext
import net.minecraft.client.Minecraft

/**
 * The fullscreen and PiP overlays drawn over the in-world HUD.
 */
object HudLayer {
    /**
     * Draws the overlays while the player is in-world with no screen open.
     */
    fun render(mc: Minecraft, graphics: GuiGraphicsCompat, partialTick: Float) {
        if (mc.level == null || mc.player == null) return
        if (Screens.currentScreen(mc) != null) return
        HudCompat.nextStratum(graphics)
        FullscreenOverlays.current.renderAll(mc, graphics, partialTick)
        DreamServices.registry.getOrNull(ServiceKeys.OVERLAYS)
            ?.renderAll(
                MinecraftOverlayRenderContext(
                    mc,
                    graphics,
                    MousePosition.guiX(mc),
                    MousePosition.guiY(mc),
                    MouseButtons.hardwareLeftDown(),
                    partialTick,
                )
            )
    }
}
