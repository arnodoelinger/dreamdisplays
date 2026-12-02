package com.dreamdisplays.platform.client.core.modules

import com.dreamdisplays.platform.client.core.ClientServices

import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.platform.client.managers.ClientStateManager
import com.dreamdisplays.platform.client.overlay.CrosshairPolicy
import com.dreamdisplays.platform.client.overlay.OverlayManager
import com.dreamdisplays.platform.client.popout.DefaultPopoutManager
import com.dreamdisplays.platform.client.popout.PopoutManager
import com.dreamdisplays.platform.client.ui.FullscreenOverlayManager
import com.dreamdisplays.platform.client.ui.PipOverlayManager

/** Installs overlay, crosshair, and popout services. */
object ClientOverlayModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:client_overlay"

    override fun install(context: ModuleContext) {
        val services = context.services
        services.register(ClientServices.OVERLAYS, PipOverlayManager)
        services.register(ClientServices.CROSSHAIR, CrosshairPolicy {
            ClientStateManager.isOnScreen || FullscreenOverlayManager.isImmersiveActive
        })
        services.register(ClientServices.POPOUTS, DefaultPopoutManager())
    }
}
