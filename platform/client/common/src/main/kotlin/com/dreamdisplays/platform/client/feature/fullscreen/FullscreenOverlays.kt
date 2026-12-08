package com.dreamdisplays.platform.client.feature.fullscreen

import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.ui.FullscreenOverlay
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.shared.playback.FullscreenMode
import net.minecraft.client.Minecraft

/**
 * The fullscreen video overlay.
 */
interface FullscreenOverlays {
    val active: FullscreenOverlay?
    val isEmpty: Boolean
    val shouldHideVanillaHud: Boolean
    val isImmersiveActive: Boolean

    /**
     * Opens an overlay for [screen], fading out any previous one.
     */
    fun open(screen: DisplayScreen, mode: FullscreenMode, forced: Boolean = false, sessionId: String? = null): FullscreenOverlay

    /**
     * Starts closing the overlay of [ds], if any.
     */
    fun remove(ds: DisplayScreen)

    /**
     * Starts closing every overlay.
     */
    fun closeAll()

    /**
     * Destroys every overlay without animation.
     */
    fun clear()

    /**
     * Treats Esc during an overlay as closing it; once per tick.
     */
    fun onClientTick(mc: Minecraft)

    /**
     * Uploads and draws every overlay, dropping finished ones.
     */
    fun renderAll(mc: Minecraft, graphics: GuiGraphicsCompat, partialTick: Float)

    companion object {
        val current: FullscreenOverlays get() = DreamServices.registry.get(ServiceKeys.FULLSCREEN_OVERLAYS)
    }
}
