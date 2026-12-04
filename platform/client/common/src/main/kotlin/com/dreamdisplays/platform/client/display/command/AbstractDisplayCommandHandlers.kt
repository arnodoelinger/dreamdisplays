package com.dreamdisplays.platform.client.display.command

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.platform.client.runtime.extension.AbstractExtensionPoint
import org.slf4j.LoggerFactory

/**
 * [DisplayCommandHandlers] where a throwing `after` hook is logged and never breaks
 * the command.
 */
abstract class AbstractDisplayCommandHandlers :
    AbstractExtensionPoint<DisplayCommandHandler>(), DisplayCommandHandlers {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun allows(command: DisplayCommand, id: DisplayId): Boolean =
        extensions.all { it.before(command, id) }

    override fun completed(command: DisplayCommand, id: DisplayId) {
        extensions.forEach { handler ->
            runCatching { handler.after(command, id) }
                .onFailure { logger.warn("Display command hook {} failed on {}.", handler.javaClass.name, command, it) }
        }
    }
}
