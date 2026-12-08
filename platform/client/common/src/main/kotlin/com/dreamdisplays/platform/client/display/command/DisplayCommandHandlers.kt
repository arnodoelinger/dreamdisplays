package com.dreamdisplays.platform.client.display.command

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.runtime.extension.ExtensionPoint

/**
 * The [DisplayCommandHandler]s consulted by [ScreenCommands].
 */
interface DisplayCommandHandlers : ExtensionPoint<DisplayCommandHandler> {
    /**
     * `true` unless some handler vetoes [command] on [id].
     */
    fun allows(command: DisplayCommand, id: DisplayId): Boolean

    /**
     * Tells every handler that [command] was applied to [id].
     */
    fun completed(command: DisplayCommand, id: DisplayId)

    companion object {
        val current: DisplayCommandHandlers get() = DreamServices.registry.get(ServiceKeys.DISPLAY_COMMAND_HANDLERS)
    }
}
