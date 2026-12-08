package com.dreamdisplays.core.overlay

import com.dreamdisplays.api.display.model.property.DisplayId

/**
 * Represents an overlay that can be rendered on top of a display.
 */
interface Overlay {
    val displayId: DisplayId
    val isVisible: Boolean
    val bounds: OverlayBounds

    /**
     * Renders the overlay.
     *
     * This will only be called if [isVisible] is `true`.
     */
    fun render(context: OverlayRenderContext)

    /**
     * Handles an event that occurred on the overlay.
     *
     * @return `true` if the event was handled and should not be passed to
     * other overlays or the display itself.
     */
    fun onEvent(event: OverlayEvent): Boolean
}
