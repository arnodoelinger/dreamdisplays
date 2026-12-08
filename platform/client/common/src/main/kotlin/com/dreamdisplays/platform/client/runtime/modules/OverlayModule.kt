package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.core.overlay.CrosshairPolicy
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.platform.client.feature.popout.Popouts
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.runtime.ServiceKeys

/**
 * Exposes the client overlays and popouts under their core keys and installs
 * the crosshair policy.
 */
object OverlayModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:client_overlay"

    override fun install(context: ModuleContext) {
        val services = context.services
        services.register(ServiceKeys.OVERLAYS, PipOverlays.current)
        services.register(ServiceKeys.CROSSHAIR, CrosshairPolicy {
            ClientState.current.isOnScreen || FullscreenOverlays.current.isImmersiveActive
        })
        services.register(ServiceKeys.POPOUTS, Popouts.current)
    }
}
