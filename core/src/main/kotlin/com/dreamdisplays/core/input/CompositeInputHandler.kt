package com.dreamdisplays.core.input

import java.util.concurrent.CopyOnWriteArrayList

/**
 * [InputHandler] chain.
 */
class CompositeInputHandler : InputHandler {
    private val handlers = CopyOnWriteArrayList<InputHandler>()

    /**
     * Adds [handler] to the chain; close the returned handle to remove it.
     */
    fun register(handler: InputHandler): AutoCloseable {
        handlers += handler
        return AutoCloseable { handlers -= handler }
    }

    override fun handle(action: InputAction): Boolean =
        handlers.sortedByDescending { it.priority }.any { it.handle(action) }
}
