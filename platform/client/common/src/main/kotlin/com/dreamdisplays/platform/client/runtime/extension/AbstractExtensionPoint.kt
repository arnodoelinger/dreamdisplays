package com.dreamdisplays.platform.client.runtime.extension

import java.util.concurrent.CopyOnWriteArrayList

/**
 * [ExtensionPoint] backed by a copy-on-write list, safe to iterate while
 * others register.
 */
abstract class AbstractExtensionPoint<T : Any> : ExtensionPoint<T> {
    private val entries = CopyOnWriteArrayList<T>()

    override val extensions: List<T> get() = entries

    override fun register(extension: T): AutoCloseable {
        entries += extension
        return AutoCloseable { entries -= extension }
    }
}
