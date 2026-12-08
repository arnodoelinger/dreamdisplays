package com.dreamdisplays.core.overlay

import com.dreamdisplays.api.display.model.property.DisplayId

/**
 * Manages overlays for displays.
 */
interface OverlayManager {
    val isEmpty: Boolean

    /**
     * Opens a new overlay for the specified display.
     *
     * @return the created overlay, or `null` if an overlay for that
     * display already exists.
     */
    fun openPip(displayId: DisplayId): Overlay?

    /**
     * Closes the overlay associated with the specified display,
     * if it exists.
     */
    fun closePip(displayId: DisplayId)

    /**
     * @return the overlay associated with the specified display,
     * or `null` if no such overlay exists.
     */
    fun getOverlay(displayId: DisplayId): Overlay?

    /**
     * @return a list of all currently open overlays.
     */
    fun listOverlays(): List<Overlay>

    /**
     * Renders all open overlays.
     *
     * This should be called during the overlay rendering phase of the render loop.
     */
    fun renderAll(context: OverlayRenderContext)

    /**
     * Dispatches an event to the overlay at the specified screen coordinates.
     *
     * @return `true` if the event was handled by an overlay.
     */
    fun dispatchEvent(event: OverlayEvent, atX: Float, atY: Float): Boolean

    /**
     * Closes all open overlays.
     */
    fun closeAll()
}
