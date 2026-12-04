package com.dreamdisplays.platform.client.compat.render.pipeline

//? if >=26.3 {
import net.minecraft.client.Minecraft
//?}

/**
 * `true` when the game's `Improved Transparency` option is on.
 */
internal fun improvedTransparencyEnabled(): Boolean =
    //? if >=26.3 {
    Minecraft.getInstance().gameRenderer.useImprovedTransparency()
    //?} else
    /*false*/
