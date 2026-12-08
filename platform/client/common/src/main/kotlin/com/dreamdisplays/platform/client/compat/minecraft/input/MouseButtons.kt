package com.dreamdisplays.platform.client.compat.minecraft.input

import net.minecraft.client.Minecraft
//? if >=26.3 {
import com.mojang.blaze3d.platform.InputConstants
import org.lwjgl.sdl.SDLMouse
import org.lwjgl.system.MemoryStack
//?} else
/*import org.lwjgl.glfw.GLFW*/

/**
 * Mouse-button indices.
 */
object MouseButtons {
    val RIGHT: Int =
        //? if >=26.3 {
        InputConstants.MOUSE_BUTTON_RIGHT
        //?} else
        /*GLFW.GLFW_MOUSE_BUTTON_RIGHT*/

    fun isLeft(button: Int): Boolean =
        //? if >=26.3 {
        button == InputConstants.MOUSE_BUTTON_LEFT
        //?} else
        /*button == 0*/

    fun isRight(button: Int): Boolean =
        //? if >=26.3 {
        button == InputConstants.MOUSE_BUTTON_RIGHT
        //?} else
        /*button == 1*/

    fun hardwareLeftDown(): Boolean =
        //? if >=26.3 {
        (sdlButtonMask() and SDLMouse.SDL_BUTTON_LMASK) != 0
        //?} else
        /*glfwDown(GLFW.GLFW_MOUSE_BUTTON_LEFT)*/

    fun hardwareRightDown(): Boolean =
        //? if >=26.3 {
        (sdlButtonMask() and SDLMouse.SDL_BUTTON_RMASK) != 0
        //?} else
        /*glfwDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT)*/

    //? if >=26.3 {
    private fun sdlButtonMask(): Int = MemoryStack.stackPush().use { stack ->
        SDLMouse.SDL_GetMouseState(stack.mallocFloat(1), stack.mallocFloat(1))
    }
    //?} else
    /*private fun glfwDown(button: Int): Boolean {
        val mc = Minecraft.getInstance()
        val window =
            //? if >=1.21.11 {
            mc.window.handle()
            //?}
            //? if <1.21.11 {
            mc.window.window
            //?}
        return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS
    }*/
}
