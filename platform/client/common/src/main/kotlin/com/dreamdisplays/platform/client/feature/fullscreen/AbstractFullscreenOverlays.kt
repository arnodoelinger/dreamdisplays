package com.dreamdisplays.platform.client.feature.fullscreen

import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.ui.FullscreenOverlay
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.shared.playback.FullscreenMode
import net.minecraft.client.Minecraft

/**
 * [FullscreenOverlays] stack: opening, closing and drawing the overlays
 * it holds.
 */
abstract class AbstractFullscreenOverlays : FullscreenOverlays {
    protected val overlays = mutableListOf<FullscreenOverlay>()

    override val active: FullscreenOverlay? get() = overlays.lastOrNull { !it.isClosing }

    override val isEmpty: Boolean get() = overlays.isEmpty()

    override val shouldHideVanillaHud: Boolean get() = !isEmpty

    override val isImmersiveActive: Boolean get() = active?.mode == FullscreenMode.IMMERSIVE

    override fun open(screen: DisplayScreen, mode: FullscreenMode, forced: Boolean, sessionId: String?): FullscreenOverlay {
        overlays.forEach { it.startClose() }
        val overlay = FullscreenOverlay(screen, mode, forced, sessionId)
        overlays.add(overlay)
        return overlay
    }

    override fun remove(ds: DisplayScreen) {
        overlays.filter { it.displayScreen === ds }.forEach { it.startClose() }
    }

    override fun closeAll() {
        overlays.forEach { it.startClose() }
    }

    override fun clear() {
        val mc = Minecraft.getInstance()
        overlays.forEach { it.cleanup(mc) }
        overlays.clear()
    }

    override fun renderAll(mc: Minecraft, graphics: GuiGraphicsCompat, partialTick: Float) {
        val iter = overlays.iterator()
        while (iter.hasNext()) {
            val overlay = iter.next()
            overlay.uploadFrame()
            if (!overlay.render(mc, graphics, partialTick)) iter.remove()
        }
    }
}
