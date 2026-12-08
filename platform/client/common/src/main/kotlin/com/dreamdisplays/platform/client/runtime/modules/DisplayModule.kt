package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.core.display.DisplayService
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.core.display.DefaultDisplayService
import com.dreamdisplays.core.display.DefaultDisplaySystem
import com.dreamdisplays.core.display.StoredDisplayLookup
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.command.ScreenCommands

/**
 * Installs the client-side display system and its public [DisplayService].
 */
object DisplayModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:core_display"

    override fun install(context: ModuleContext) {
        val displaySystem = DefaultDisplaySystem(ScreenCommands())
        val displayService = DefaultDisplayService(displaySystem, displaySystem)
        val services = context.services

        services.register(ServiceKeys.DISPLAY_SYSTEM, displaySystem)
        services.register(ServiceKeys.PLAYBACK_PORT, displaySystem)
        services.register(ServiceKeys.WATCH_PARTY_PORT, displaySystem)
        services.register(CoreServices.DISPLAY, displayService)
        services.register(CoreServices.STORED_DISPLAYS, StoredDisplayLookup { LiveDisplays.current.storedDisplay(it.uuid) })
    }
}
