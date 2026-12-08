package com.dreamdisplays.core.capabilities

import com.dreamdisplays.shared.capability.ServerFeature
import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.core.protocol.common.packets.ServerHello

/**
 * Service responsible for negotiating capabilities between the client and server.
 */
interface CapabilityNegotiationService {
    val localCapabilities: ClientHello
    val serverCapabilities: ServerHello?
    val isNegotiated: Boolean

    /**
     * Advertise the client's abilities to the server.
     *
     * Should be called once on connection.
     */
    fun advertise()

    /**
     * Replaces the negotiated [serverCapabilities] snapshot wholesale.
     */
    fun onServerCapabilities(capabilities: ServerHello)

    /**
     * `true` if the negotiated server allows [feature]; `false` before
     * negotiation completes.
     */
    fun isFeatureEnabled(feature: ServerFeature): Boolean
}
