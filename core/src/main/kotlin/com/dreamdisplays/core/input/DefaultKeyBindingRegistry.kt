package com.dreamdisplays.core.input

import java.util.concurrent.ConcurrentHashMap

/**
 * Default [KeyBindingRegistry].
 */
class DefaultKeyBindingRegistry : KeyBindingRegistry {
    private val bindings = ConcurrentHashMap<String, KeyBinding>()

    override fun register(binding: KeyBinding): KeyBinding = bindings.putIfAbsent(binding.id, binding) ?: binding

    override fun getAll(): List<KeyBinding> = bindings.values.toList()

    override fun findById(id: String): KeyBinding? = bindings[id]

    override fun reset() = bindings.clear()
}
