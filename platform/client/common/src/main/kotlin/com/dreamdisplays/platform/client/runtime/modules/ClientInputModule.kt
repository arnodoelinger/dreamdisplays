package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.core.input.CompositeInputHandler
import com.dreamdisplays.core.input.DefaultKeyBindingRegistry

import com.dreamdisplays.platform.client.runtime.ClientServices

import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.platform.client.input.*

/** Installs display interaction, key binding, and input dispatch services. */
object ClientInputModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:client_input"

    override val dependencies: List<String> = [CoreDisplayModule.id]

    override fun install(context: ModuleContext) {
        val services = context.services
        services.register(ClientServices.DISPLAY_INTERACTION, MinecraftDisplayInteractionService)
        services.register(ClientServices.KEY_BINDINGS,
            DefaultKeyBindingRegistry().apply { register(DisplayMenuInputHandler.OPEN_MENU_BINDING) },
        )
        services.register(ClientServices.INPUT_HANDLER,
            CompositeInputHandler().apply { register(DisplayMenuInputHandler()) },
        )
    }
}
