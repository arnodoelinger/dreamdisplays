package com.dreamdisplays.core.server.meta

import kotlinx.coroutines.*

/**
 * Server-side coroutine scope for pure off-thread IO.
 */
object ServerCoroutines {
    val io: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("Server-IO"))

    /**
     * Cancels all background server IO coroutines.
     *
     * Called on server stop / plugin disable.
     */
    fun shutdown() {
        io.cancel()
    }

    /**
     * Runs everything [shutdown] will.
     */
    fun warmUp() {
        CoroutineScope(SupervisorJob()).cancel()
    }
}
