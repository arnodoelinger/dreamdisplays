package com.dreamdisplays.platform.client.core

import com.dreamdisplays.api.media.stream.StreamSelector
import com.dreamdisplays.core.runtime.ServiceKey
import com.dreamdisplays.core.services.DisplayLookup
import com.dreamdisplays.core.services.DisplayMutationPort
import com.dreamdisplays.core.services.DisplaySystem
import com.dreamdisplays.core.services.PlaybackPort
import com.dreamdisplays.core.services.WatchPartyPort
import com.dreamdisplays.platform.client.capabilities.CapabilityNegotiationService
import com.dreamdisplays.platform.client.capabilities.ClientCapabilityDetector
import com.dreamdisplays.platform.client.input.DisplayInteractionService
import com.dreamdisplays.platform.client.input.InputHandler
import com.dreamdisplays.platform.client.input.KeyBindingRegistry
import com.dreamdisplays.platform.client.overlay.CrosshairPolicy
import com.dreamdisplays.platform.client.overlay.OverlayManager
import com.dreamdisplays.platform.client.popout.PopoutManager

/** Keys for the client-side singletons bound in [DreamServices.registry]. */
object ClientServices {
    val APPLICATION: ServiceKey<ClientApplication> =
        ServiceKey("dreamdisplays:client.application", ClientApplication::class.java)

    val CAPABILITY_DETECTOR: ServiceKey<ClientCapabilityDetector> =
        ServiceKey("dreamdisplays:client.capability_detector", ClientCapabilityDetector::class.java)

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

    val DISPLAY_LOOKUP: ServiceKey<DisplayLookup> =
        ServiceKey("dreamdisplays:client.display_lookup", DisplayLookup::class.java)

    val DISPLAY_MUTATION: ServiceKey<DisplayMutationPort> =
        ServiceKey("dreamdisplays:client.display_mutation", DisplayMutationPort::class.java)

    val PLAYBACK_PORT: ServiceKey<PlaybackPort> =
        ServiceKey("dreamdisplays:client.playback_port", PlaybackPort::class.java)

    val WATCH_PARTY_PORT: ServiceKey<WatchPartyPort> =
        ServiceKey("dreamdisplays:client.watch_party_port", WatchPartyPort::class.java)

    val STREAM_SELECTOR: ServiceKey<StreamSelector> =
        ServiceKey("dreamdisplays:client.stream_selector", StreamSelector::class.java)
}
