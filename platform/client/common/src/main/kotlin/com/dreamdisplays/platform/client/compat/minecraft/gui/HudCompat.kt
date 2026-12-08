package com.dreamdisplays.platform.client.compat.minecraft.gui

import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat

/**
 * HUD drawing steps that only exist on some versions.
 */
object HudCompat {
    /**
     * Starts a fresh stratum so overlays draw above vanilla HUD;
     * a no-op before 1.21.11.
     */
    fun nextStratum(graphics: GuiGraphicsCompat) {
        //? if >=1.21.11 {
        graphics.nextStratum()
        //?}
    }
}
