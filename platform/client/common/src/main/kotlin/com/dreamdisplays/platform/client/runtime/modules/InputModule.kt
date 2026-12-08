package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.core.input.CompositeInputHandler
import com.dreamdisplays.core.input.DefaultKeyBindingRegistry
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.platform.client.input.DisplayAim
import com.dreamdisplays.platform.client.input.MenuKey
import com.dreamdisplays.platform.client.runtime.ServiceKeys

/**
 * Installs display interaction, key bindings and the input chain addons can join.
 */
object InputModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:client_input"

    override val dependencies: List<String> = [DisplayModule.id]

    override fun install(context: ModuleContext) {
        val services = context.services
        services.register(ServiceKeys.DISPLAY_INTERACTION, DisplayAim)
        services.register(ServiceKeys.KEY_BINDINGS,
            DefaultKeyBindingRegistry().apply { register(MenuKey.OPEN_MENU_BINDING) },
        )
        val chain = CompositeInputHandler().apply { register(MenuKey()) }
        services.register(ServiceKeys.INPUT_HANDLER, chain)
        services.register(ServiceKeys.INPUT_HANDLERS, chain)
    }
}
