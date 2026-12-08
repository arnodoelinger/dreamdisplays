package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.platform.client.config.DreamDisplaysConfig

/**
 * Client state shared by UI, playback, packet handlers and render hooks.
 */
interface ClientState {
    val config: DreamDisplaysConfig
    var isOnScreen: Boolean
    var displaysEnabled: Boolean
    var isPremium: Boolean
    var isAdmin: Boolean
    var isReportingEnabled: Boolean
    var connectedServerId: String?

    /**
     * Takes the player's rights from [hello] and answers with
     * the displays-enabled flag.
     */
    fun applyServerHello(hello: ServerHello)

    /**
     * Applies and persists a server-sent displays-enabled flag.
     */
    fun applyDisplaysEnabled(enabled: Boolean)

    companion object {
        val current: ClientState get() = DreamServices.registry.get(ServiceKeys.CLIENT_STATE)
    }
}
