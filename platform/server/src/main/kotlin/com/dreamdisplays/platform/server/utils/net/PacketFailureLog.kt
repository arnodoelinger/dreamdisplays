package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.platform.server.managers.ActionThrottle
import org.slf4j.LoggerFactory
import java.util.UUID

/** Logs packets a client sent that could not be decoded or handled. */
internal object PacketFailureLog {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val throttle = ActionThrottle()
    private const val WARN_INTERVAL_MS = 60_000L

    fun report(playerId: UUID, playerName: String, error: Throwable) {
        if (throttle.tryAcquire(playerId, WARN_INTERVAL_MS)) {
            logger.warn("Failed to handle a v2 packet from {}; further failures are muted for a minute.", playerName, error)
        } else {
            logger.debug("Failed to handle a v2 packet from {}: {}.", playerName, error.toString())
        }
    }
}
