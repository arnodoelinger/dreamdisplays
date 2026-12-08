package com.dreamdisplays.platform.client.lifecycle

/**
 * Where the client is in its life; [ClientLifecycle] only moves along [next].
 */
enum class ClientPhase {
    CREATED,
    STARTING,
    RUNNING,
    IN_WORLD,
    STOPPING,
    STOPPED;

    val next: Set<ClientPhase>
        get() = when (this) {
            CREATED -> [STARTING, STOPPING]
            STARTING -> [RUNNING, STOPPING]
            RUNNING -> [IN_WORLD, STOPPING]
            IN_WORLD -> [IN_WORLD, RUNNING, STOPPING]
            STOPPING -> [STOPPED]
            STOPPED -> []
        }

    val isLive: Boolean get() = this == RUNNING || this == IN_WORLD
}
