package com.dreamdisplays.core.input

/**
 * Represents a key binding.
 */
data class KeyBinding(
    val id: String,
    val defaultKey: Int,
    val category: String,
    val description: String,
)
