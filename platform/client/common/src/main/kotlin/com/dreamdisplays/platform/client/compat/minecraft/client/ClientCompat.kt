package com.dreamdisplays.platform.client.compat.minecraft.client

import net.minecraft.client.Camera
import net.minecraft.client.Minecraft

/**
 * Client state whose accessors moved between versions.
 */
object ClientCompat {
    /**
     * Game-tick fraction of the current frame.
     */
    fun partialTick(mc: Minecraft): Float {
        //? if >=1.21.11 {
        return mc.deltaTracker.getGameTimeDeltaPartialTick(false)
        //?} else
        /*
        //? if >=1.21.1 {
        return mc.timer.getGameTimeDeltaPartialTick(false)
        //?}
        //? if <1.21.1 {
        return mc.frameTime
        //?}
        */
    }

    /**
     * The render distance option, in chunks.
     */
    fun renderDistanceChunks(mc: Minecraft): Int =
        //? if >=1.19 {
        mc.options.renderDistance().get()
        //?} else
        /*mc.options.renderDistance*/

    /**
     * The game renderer's main camera.
     */
    fun mainCamera(mc: Minecraft): Camera =
        //? if >=26.2 {
        mc.gameRenderer.mainCamera()
        //?} else
        /*mc.gameRenderer.getMainCamera()*/
}
