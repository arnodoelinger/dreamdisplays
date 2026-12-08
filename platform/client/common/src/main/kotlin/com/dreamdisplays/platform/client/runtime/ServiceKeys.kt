package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.api.media.stream.StreamSelector
import com.dreamdisplays.core.runtime.ServiceKey
import com.dreamdisplays.core.display.DisplaySystem
import com.dreamdisplays.core.playback.PlaybackPort
import com.dreamdisplays.core.watchparty.WatchPartyPort
import com.dreamdisplays.core.capabilities.CapabilityNegotiationService
import com.dreamdisplays.core.input.DisplayInteractionService
import com.dreamdisplays.core.input.InputHandler
import com.dreamdisplays.core.input.KeyBindingRegistry
import com.dreamdisplays.core.overlay.CrosshairPolicy
import com.dreamdisplays.core.overlay.OverlayManager
import com.dreamdisplays.core.popout.PopoutManager
import com.dreamdisplays.core.input.CompositeInputHandler
import com.dreamdisplays.platform.client.display.command.DisplayCommandHandlers
import com.dreamdisplays.platform.client.display.registry.DisplayLoader
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenOverlays
import com.dreamdisplays.platform.client.feature.fullscreen.FullscreenSessions
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.platform.client.feature.popout.Popouts
import com.dreamdisplays.platform.client.feature.warmpark.WarmPark
import com.dreamdisplays.platform.client.network.handshake.CapabilityProviders
import com.dreamdisplays.platform.client.network.packet.Packets

/**
 * Keys for the client-side singletons bound in [DreamServices.registry].
 */
object ServiceKeys {
    val CAPABILITIES: ServiceKey<CapabilityNegotiationService> =
        ServiceKey("dreamdisplays:client.capabilities", CapabilityNegotiationService::class.java)

    val INPUT_HANDLER: ServiceKey<InputHandler> =
        ServiceKey("dreamdisplays:client.input_handler", InputHandler::class.java)

    val DISPLAY_INTERACTION: ServiceKey<DisplayInteractionService> =
        ServiceKey("dreamdisplays:client.display_interaction", DisplayInteractionService::class.java)

    val KEY_BINDINGS: ServiceKey<KeyBindingRegistry> =
        ServiceKey("dreamdisplays:client.key_bindings", KeyBindingRegistry::class.java)

    val POPOUTS: ServiceKey<PopoutManager> =
        ServiceKey("dreamdisplays:client.popouts", PopoutManager::class.java)

    val OVERLAYS: ServiceKey<OverlayManager> =
        ServiceKey("dreamdisplays:client.overlays", OverlayManager::class.java)

    val CROSSHAIR: ServiceKey<CrosshairPolicy> =
        ServiceKey("dreamdisplays:client.crosshair", CrosshairPolicy::class.java)

    val DISPLAY_SYSTEM: ServiceKey<DisplaySystem> =
        ServiceKey("dreamdisplays:client.display_system", DisplaySystem::class.java)

    val PLAYBACK_PORT: ServiceKey<PlaybackPort> =
        ServiceKey("dreamdisplays:client.playback_port", PlaybackPort::class.java)

    val WATCH_PARTY_PORT: ServiceKey<WatchPartyPort> =
        ServiceKey("dreamdisplays:client.watch_party_port", WatchPartyPort::class.java)

    val STREAM_SELECTOR: ServiceKey<StreamSelector> =
        ServiceKey("dreamdisplays:client.stream_selector", StreamSelector::class.java)

    val CLIENT_STATE: ServiceKey<ClientState> =
        ServiceKey("dreamdisplays:client.state", ClientState::class.java)

    val PACKETS: ServiceKey<Packets> =
        ServiceKey("dreamdisplays:client.packets", Packets::class.java)

    val LIVE_DISPLAYS: ServiceKey<LiveDisplays> =
        ServiceKey("dreamdisplays:client.live_displays", LiveDisplays::class.java)

    val DISPLAY_LOADER: ServiceKey<DisplayLoader> =
        ServiceKey("dreamdisplays:client.display_loader", DisplayLoader::class.java)

    val FULLSCREEN_SESSIONS: ServiceKey<FullscreenSessions> =
        ServiceKey("dreamdisplays:client.fullscreen_sessions", FullscreenSessions::class.java)

    val FULLSCREEN_OVERLAYS: ServiceKey<FullscreenOverlays> =
        ServiceKey("dreamdisplays:client.fullscreen_overlays", FullscreenOverlays::class.java)

    val PIP_OVERLAYS: ServiceKey<PipOverlays> =
        ServiceKey("dreamdisplays:client.pip_overlays", PipOverlays::class.java)

    val CLIENT_POPOUTS: ServiceKey<Popouts> =
        ServiceKey("dreamdisplays:client.client_popouts", Popouts::class.java)

    val WARM_PARK: ServiceKey<WarmPark> =
        ServiceKey("dreamdisplays:client.warm_park", WarmPark::class.java)

    val CAPABILITY_PROVIDERS: ServiceKey<CapabilityProviders> =
        ServiceKey("dreamdisplays:client.capability_providers", CapabilityProviders::class.java)

    val DISPLAY_COMMAND_HANDLERS: ServiceKey<DisplayCommandHandlers> =
        ServiceKey("dreamdisplays:client.display_command_handlers", DisplayCommandHandlers::class.java)

    val INPUT_HANDLERS: ServiceKey<CompositeInputHandler> =
        ServiceKey("dreamdisplays:client.input_handlers", CompositeInputHandler::class.java)
}
