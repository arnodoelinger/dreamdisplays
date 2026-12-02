package com.dreamdisplays.platform.client.core.modules

import com.dreamdisplays.platform.client.core.ClientServices

import com.dreamdisplays.core.display.DisplayService
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.core.display.DefaultDisplayService
import com.dreamdisplays.core.display.DefaultDisplaySystem
import com.dreamdisplays.core.display.StoredDisplayLookup
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.displays.MinecraftDisplayCommands

/** Installs the client-side display system and its public [DisplayService]. */
object CoreDisplayModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:core_display"

    override fun install(context: ModuleContext) {
        val displaySystem = DefaultDisplaySystem(MinecraftDisplayCommands())
        val displayService = DefaultDisplayService(displaySystem, displaySystem)
        val services = context.services

        services.register(ClientServices.DISPLAY_SYSTEM, displaySystem)
        services.register(ClientServices.DISPLAY_LOOKUP, displaySystem)
        services.register(ClientServices.DISPLAY_MUTATION, displaySystem)
        services.register(ClientServices.PLAYBACK_PORT, displaySystem)
        services.register(ClientServices.WATCH_PARTY_PORT, displaySystem)
        services.register(CoreServices.DISPLAY, displayService)
        services.register(CoreServices.STORED_DISPLAYS, StoredDisplayLookup { DisplayRegistry.storedDisplay(it.uuid) })
    }
}
