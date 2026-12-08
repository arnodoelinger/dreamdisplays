package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.core.popout.PopoutManager
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys

/**
 * Client [PopoutManager]: window, PiP and fullscreen modes of loaded displays.
 */
interface Popouts : PopoutManager {
    companion object {
        val current: Popouts get() = DreamServices.registry.get(ServiceKeys.CLIENT_POPOUTS)
    }
}
