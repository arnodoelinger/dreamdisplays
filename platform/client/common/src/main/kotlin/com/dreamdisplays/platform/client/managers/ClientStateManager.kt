package com.dreamdisplays.platform.client.managers

import com.dreamdisplays.platform.client.Config
import com.dreamdisplays.platform.client.Initializer

/**
 * Central client state shared by UI, playback, packet handlers, and render hooks.
 */
object ClientStateManager {
    /** The active client [Config]. */
    val config: Config get() = Initializer.config

    var isOnScreen: Boolean = false

    var displaysEnabled: Boolean = true

    var isPremium: Boolean = false

    var isAdmin: Boolean = false

    var isReportingEnabled: Boolean = true

    var connectedServerId: String? = null
}
