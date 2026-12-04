package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.config.DreamDisplaysConfig

/**
 * [ClientState] fields.
 *
 * Read from any thread.
 */
abstract class AbstractClientState : ClientState {
    override val config: DreamDisplaysConfig get() = DreamDisplaysInit.config

    @Volatile
    override var isOnScreen: Boolean = false

    @Volatile
    override var displaysEnabled: Boolean = true

    @Volatile
    override var isPremium: Boolean = false

    @Volatile
    override var isAdmin: Boolean = false

    @Volatile
    override var isReportingEnabled: Boolean = true

    @Volatile
    override var connectedServerId: String? = null
}
