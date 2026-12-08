package com.dreamdisplays.core.api

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Idempotent [AutoCloseable] that runs [onClose] once.
 */
internal class Subscription(private val onClose: () -> Unit) : AutoCloseable {
    private val closed = AtomicBoolean(false)

    val isClosed: Boolean get() = closed.get()

    override fun close() {
        if (closed.compareAndSet(false, true)) onClose()
    }
}

/**
 * Wraps [upstream] in a [Subscription] and hands it to this session.
 */
internal fun DefaultSession?.adopt(upstream: AutoCloseable): Subscription =
    Subscription { upstream.close() }.also { this?.own(it) }
