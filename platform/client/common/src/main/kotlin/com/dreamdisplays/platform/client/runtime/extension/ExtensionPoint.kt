package com.dreamdisplays.platform.client.runtime.extension

/**
 * An ordered set of [T] that addons can join and leave at runtime.
 */
interface ExtensionPoint<T : Any> {
    val extensions: List<T>

    /**
     * Adds [extension]; closing the result removes it.
     */
    fun register(extension: T): AutoCloseable
}
