package com.dreamdisplays.platform.client.input

import com.dreamdisplays.core.input.InputHandler
import com.dreamdisplays.core.input.DisplayInteraction
import com.dreamdisplays.core.input.InputAction
import com.dreamdisplays.core.input.KeyBindingRegistry
import com.dreamdisplays.core.input.KeyBinding

import com.dreamdisplays.platform.client.runtime.ClientServices
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.ui.DisplayMenu
import com.dreamdisplays.platform.client.utils.MinecraftScreenUtil
import net.minecraft.client.Minecraft
//? if >=26.3 {
import com.mojang.blaze3d.platform.InputConstants
//?} else
/*import org.lwjgl.glfw.GLFW*/

/** Opens the display menu. */
class DisplayMenuInputHandler : InputHandler {
    override fun handle(action: InputAction): Boolean {
        if (action !is InputAction.MouseClicked) return false
        val binding = DreamServices.registry.getOrNull(ClientServices.KEY_BINDINGS)
            ?.findById(OPEN_MENU_BINDING_ID) ?: OPEN_MENU_BINDING
        if (action.button != binding.defaultKey) return false
        return tryOpenFromWorld()
    }

    companion object {
        const val OPEN_MENU_BINDING_ID = "dreamdisplays.open_menu"

        val OPEN_MENU_BINDING = KeyBinding(
            id = OPEN_MENU_BINDING_ID,
            //? if >=26.3 {
            defaultKey = InputConstants.MOUSE_BUTTON_RIGHT,
            //?} else
            /*defaultKey = GLFW.GLFW_MOUSE_BUTTON_RIGHT,*/
            category = "dreamdisplays",
            description = "Open the display menu (Sneak + RMB on a display)",
        )

        fun tryOpenFromWorld(): Boolean {
            val mc = Minecraft.getInstance()
            if (MinecraftScreenUtil.currentScreen(mc) != null) return false
            val player = mc.player ?: return false
            if (!player.isShiftKeyDown) return false
            val target = DreamServices.registry.getOrNull(ClientServices.DISPLAY_INTERACTION)
                ?.getCurrentTarget() ?: return false
            val screen = DisplayRegistry.screens[target.displayId.uuid] ?: return false
            DreamServices.registry.getOrNull(ClientServices.DISPLAY_INTERACTION)
                ?.emit(DisplayInteraction.RightClicked(target.displayId))
            DisplayMenu.open(screen)
            return true
        }
    }
}
