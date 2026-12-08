package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.core.runtime.ServiceRegistry
import com.dreamdisplays.platform.client.display.command.DefaultDisplayCommandHandlers
import com.dreamdisplays.platform.client.display.registry.DefaultDisplayLoader
import com.dreamdisplays.platform.client.display.registry.DefaultLiveDisplays
import com.dreamdisplays.platform.client.feature.fullscreen.DefaultFullscreenOverlays
import com.dreamdisplays.platform.client.feature.fullscreen.DefaultFullscreenSessions
import com.dreamdisplays.platform.client.feature.pip.DefaultPipOverlays
import com.dreamdisplays.platform.client.feature.popout.DefaultPopouts
import com.dreamdisplays.platform.client.feature.warmpark.DefaultWarmPark
import com.dreamdisplays.platform.client.network.handshake.DefaultCapabilityProviders
import com.dreamdisplays.platform.client.network.packet.DefaultPackets

/**
 * Default implementations bound before anything else runs.
 *
 * Constructors here must not read [DreamServices].
 */
internal object BuiltInServices {
    /**
     * Binds every default into [registry]; an addon may rebind a key afterwards.
     */
    fun install(registry: ServiceRegistry) {
        registry.register(ServiceKeys.CLIENT_STATE, DefaultClientState())
        registry.register(ServiceKeys.PACKETS, DefaultPackets())
        registry.register(ServiceKeys.LIVE_DISPLAYS, DefaultLiveDisplays())
        registry.register(ServiceKeys.DISPLAY_LOADER, DefaultDisplayLoader())
        registry.register(ServiceKeys.FULLSCREEN_SESSIONS, DefaultFullscreenSessions())
        registry.register(ServiceKeys.FULLSCREEN_OVERLAYS, DefaultFullscreenOverlays())
        registry.register(ServiceKeys.PIP_OVERLAYS, DefaultPipOverlays())
        registry.register(ServiceKeys.CLIENT_POPOUTS, DefaultPopouts())
        registry.register(ServiceKeys.WARM_PARK, DefaultWarmPark())
        registry.register(ServiceKeys.CAPABILITY_PROVIDERS, DefaultCapabilityProviders())
        registry.register(ServiceKeys.DISPLAY_COMMAND_HANDLERS, DefaultDisplayCommandHandlers())
    }
}
