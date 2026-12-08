package com.dreamdisplays.platform.client.feature.pip

import com.dreamdisplays.core.overlay.OverlayManager
import com.dreamdisplays.core.overlay.PipAnchor
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.PipOverlay
import net.minecraft.client.Minecraft

/**
 * Active PiP overlays: sequences their rendering and keeps two from
 * sharing an anchor.
 */
interface PipOverlays : OverlayManager {
    /**
     * Adds [overlay], moving it to a free anchor if needed;
     * `false` when all anchors are taken.
     */
    fun add(overlay: PipOverlay): Boolean

    /**
     * Starts closing the overlay of [ds], if any.
     */
    fun remove(ds: DisplayScreen)

    /**
     * `true` if [anchor] is free or already owned by [overlay].
     */
    fun canUseAnchor(overlay: PipOverlay, anchor: PipAnchor): Boolean

    /**
     * Draws every overlay and forwards mouse state for in-overlay input.
     */
    fun renderAll(mc: Minecraft, graphics: GuiGraphicsCompat, mouseX: Int, mouseY: Int, leftPressed: Boolean, partialTick: Float)

    /**
     * Destroys every overlay without animation.
     */
    fun clear()

    companion object {
        val current: PipOverlays get() = DreamServices.registry.get(ServiceKeys.PIP_OVERLAYS)
    }
}
