package com.dreamdisplays.platform.client.input

import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.core.input.InputHandler
import com.dreamdisplays.core.input.DisplayInteraction
import com.dreamdisplays.core.input.InputAction
import com.dreamdisplays.core.input.KeyBindingRegistry
import com.dreamdisplays.core.input.KeyBinding

import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.ui.DisplayMenu
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import net.minecraft.client.Minecraft

/**
 * Opens the display menu.
 */
class MenuKey : InputHandler {
    override fun handle(action: InputAction): Boolean {
        if (action !is InputAction.MouseClicked) return false
        val binding = DreamServices.registry.getOrNull(ServiceKeys.KEY_BINDINGS)
            ?.findById(OPEN_MENU_BINDING_ID) ?: OPEN_MENU_BINDING
        if (action.button != binding.defaultKey) return false
        return tryOpenFromWorld()
    }

    companion object {
        const val OPEN_MENU_BINDING_ID = "dreamdisplays.open_menu"

        val OPEN_MENU_BINDING = KeyBinding(
            id = OPEN_MENU_BINDING_ID,
            defaultKey = MouseButtons.RIGHT,
            category = "dreamdisplays",
            description = "Open the display menu (Sneak + RMB on a display)",
        )

        fun tryOpenFromWorld(): Boolean {
            val mc = Minecraft.getInstance()
            if (Screens.currentScreen(mc) != null) return false
            val player = mc.player ?: return false
            if (!player.isShiftKeyDown) return false
            val target = DreamServices.registry.getOrNull(ServiceKeys.DISPLAY_INTERACTION)
                ?.getCurrentTarget() ?: return false
            val screen = LiveDisplays.current.screens[target.displayId.uuid] ?: return false
            DreamServices.registry.getOrNull(ServiceKeys.DISPLAY_INTERACTION)
                ?.emit(DisplayInteraction.RightClicked(target.displayId))
            DisplayMenu.open(screen)
            return true
        }
    }
}
