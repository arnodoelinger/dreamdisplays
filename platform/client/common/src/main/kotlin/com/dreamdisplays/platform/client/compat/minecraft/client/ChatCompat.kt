package com.dreamdisplays.platform.client.compat.minecraft.client

import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

/**
 * Local chat output across the chat API rewrites.
 */
object ChatCompat {
    /**
     * Shows [message] in the player's chat as a client-side system line.
     */
    fun systemMessage(mc: Minecraft, message: Component) {
        //? if >=26.2 {
        mc.gui.chatListener().handleSystemMessage(message, false)
        //?}
        //? if >=26.1 <26.2 {
        mc.gui.chat.addClientSystemMessage(message)
        //?}
        //? if <26.1 {
        mc.gui.chat.addMessage(message)
        //?}
    }
}
