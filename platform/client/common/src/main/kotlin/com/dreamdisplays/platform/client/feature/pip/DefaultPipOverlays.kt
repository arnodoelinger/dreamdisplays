package com.dreamdisplays.platform.client.feature.pip

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.overlay.Overlay
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.ui.PipOverlay

/**
 * [PipOverlays] that opens overlays for displays loaded in [LiveDisplays].
 */
class DefaultPipOverlays : AbstractPipOverlays() {
    override fun openPip(displayId: DisplayId): Overlay? {
        getOverlay(displayId)?.let { return it }
        val screen = LiveDisplays.current.screens[displayId.uuid] ?: return null
        val overlay = PipOverlay(screen)
        return if (add(overlay)) overlay else null
    }
}
