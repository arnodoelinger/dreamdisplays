package com.dreamdisplays.platform.client.compat.minecraft.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen

/**
 * Utilities for accessing and setting the current Minecraft screen.
 */
object Screens {
    //? if >=26 {
    private val getScreen: (Minecraft) -> Screen?
    private val setScreenFn: (Minecraft, Screen?) -> Unit

    init {
        val screenField = try {
            Minecraft::class.java.getField("screen")
        } catch (_: NoSuchFieldException) {
            null
        }
        if (screenField != null) {
            val setScreenMethod = Minecraft::class.java.getMethod("setScreen", Screen::class.java)
            getScreen = { mc -> screenField.get(mc) as? Screen }
            setScreenFn = { mc, s -> setScreenMethod.invoke(mc, s) }
        } else {
            val guiField = Minecraft::class.java.getField("gui")
            val screenMethod = guiField.type.getMethod("screen")
            val setScreenMethod = guiField.type.getMethod("setScreen", Screen::class.java)
            getScreen = { mc -> screenMethod.invoke(guiField.get(mc)) as? Screen }
            setScreenFn = { mc, s -> setScreenMethod.invoke(guiField.get(mc), s) }
        }
    }
    //?} else
    /**/

    private val TRANSIENT_LOADING_SCREENS = setOf(
        "LevelLoadingScreen", "ReceivingLevelScreen", "GenericMessageScreen", "GenericWaitingScreen",
    )

    /**
     * Get the current screen, or `null` if none.
     */
    fun currentScreen(mc: Minecraft): Screen? {
        //? if >=26 {
        return getScreen(mc)
        //?} else
        /*return mc.screen*/
    }

    /**
     * Set the current screen, or `null` to close the current screen.
     */
    fun setScreen(mc: Minecraft, screen: Screen?) {
        //? if >=26 {
        setScreenFn(mc, screen)
        //?} else
        /*mc.setScreen(screen)*/
    }

    /**
     * `true` for a blocking status screen our fullscreen / PiP overlays should render
     * above instead of underneath, unlike a real menu.
     */
    fun isTransientLoadingScreen(screen: Screen?): Boolean =
        screen != null && screen.javaClass.simpleName in TRANSIENT_LOADING_SCREENS
}
