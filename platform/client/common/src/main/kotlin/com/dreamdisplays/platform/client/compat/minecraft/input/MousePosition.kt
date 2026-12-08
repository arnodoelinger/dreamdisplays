package com.dreamdisplays.platform.client.compat.minecraft.input

import net.minecraft.client.Minecraft

/**
 * The cursor position in the coordinate spaces the client code needs.
 */
object MousePosition {
    fun guiX(mc: Minecraft): Int =
        //? if >=1.21.11 {
        mc.mouseHandler.getScaledXPos(mc.window).toInt()
        //?} else
        /*(mc.mouseHandler.xpos() * mc.window.guiScaledWidth / mc.window.screenWidth).toInt()*/

    fun guiY(mc: Minecraft): Int =
        //? if >=1.21.11 {
        mc.mouseHandler.getScaledYPos(mc.window).toInt()
        //?} else
        /*(mc.mouseHandler.ypos() * mc.window.guiScaledHeight / mc.window.screenHeight).toInt()*/

    fun clickX(mc: Minecraft): Double =
        //? if >=26.4 {
        mc.mouseHandler.getScaledXPos(mc.window)
        //?} else
        /*mc.mouseHandler.xpos()*/

    fun clickY(mc: Minecraft): Double =
        //? if >=26.4 {
        mc.mouseHandler.getScaledYPos(mc.window)
        //?} else
        /*mc.mouseHandler.ypos()*/
}
