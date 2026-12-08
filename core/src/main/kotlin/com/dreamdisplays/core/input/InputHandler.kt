package com.dreamdisplays.core.input

/**
 * Handles input actions.
 */
interface InputHandler {
    val priority: Int get() = 0

    /**
     * @return `true` if the action was consumed and should not propagate.
     */
    fun handle(action: InputAction): Boolean
}
