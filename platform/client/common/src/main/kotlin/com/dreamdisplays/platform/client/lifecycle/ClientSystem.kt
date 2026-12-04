package com.dreamdisplays.platform.client.lifecycle

import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * A named piece of the client that [ClientLifecycle] starts,
 * ticks and stops in [stage] order.
 */
abstract class ClientSystem(val name: String, val stage: Stage) : ClientListener {
    protected val logger: Logger = LoggerFactory.getLogger("DreamDisplays/$name")

    override fun toString(): String = "$name@$stage"
}
