package com.dreamdisplays.core.input

/**
 * Registry for key bindings.
 */
interface KeyBindingRegistry {
    /**
     * Registers a key binding.
     */
    fun register(binding: KeyBinding): KeyBinding

    /**
     * @return a snapshot of all registered key bindings.
     */
    fun getAll(): List<KeyBinding>

    /**
     * @return the binding registered under [id], or `null`.
     */
    fun findById(id: String): KeyBinding?

    /**
     * Removes every registered binding.
     */
    fun reset()
}
