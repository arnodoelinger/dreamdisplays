package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.api.DisplayBudget
import com.dreamdisplays.platform.client.config.DreamDisplaysConfig
import com.dreamdisplays.platform.client.runtime.ClientState

/**
 * [DisplayBudget] backed by the client config.
 */
object ConfiguredBudget : DisplayBudget {
    override var maxActive: Int
        get() = ClientState.current.config.maxActiveDisplays
        set(value) {
            val config = ClientState.current.config
            config.maxActiveDisplays = value.coerceIn(0, maxActiveLimit)
            config.save()
        }

    override val maxActiveLimit: Int get() = DreamDisplaysConfig.MAX_ACTIVE_DISPLAYS
}
