package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.core.protocol.common.packets.SetDisplaysEnabled
import com.dreamdisplays.platform.client.DreamDisplaysInit

/**
 * [ClientState] that forwards server capabilities and saves the displays
 * flag to config.
 */
class DefaultClientState : AbstractClientState() {
    override fun applyServerHello(hello: ServerHello) {
        isPremium = hello.isPremium
        isAdmin = hello.isAdmin
        isReportingEnabled = hello.isReportingEnabled
        DreamServices.registry.getOrNull(ServiceKeys.CAPABILITIES)?.onServerCapabilities(hello)
        DreamDisplaysInit.sendPacket(SetDisplaysEnabled(displaysEnabled))
    }

    override fun applyDisplaysEnabled(enabled: Boolean) {
        displaysEnabled = enabled
        config.displaysEnabled = enabled
        config.save()
    }
}
