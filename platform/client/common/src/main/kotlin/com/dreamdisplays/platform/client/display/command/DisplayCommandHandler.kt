package com.dreamdisplays.platform.client.display.command

import com.dreamdisplays.api.display.model.property.DisplayId

/**
 * Hook around client display commands: can veto one before it runs
 * and observe it after.
 */
interface DisplayCommandHandler {
    /**
     * @return `false` to cancel [command] on [id]; runs on the
     * caller's thread.
     */
    fun before(command: DisplayCommand, id: DisplayId): Boolean = true

    /**
     * Called once [command] was applied to [id].
     */
    fun after(command: DisplayCommand, id: DisplayId) {}
}
