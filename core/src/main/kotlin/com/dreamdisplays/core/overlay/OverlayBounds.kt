package com.dreamdisplays.core.overlay

/**
 * Represents the bounds of an overlay on the display.
 */
data class OverlayBounds(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val anchor: OverlayAnchor = OverlayAnchor.FREE,
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height

    /**
     * @return `true` if the given point (in pixels) is within the bounds of the overlay.
     */
    fun contains(px: Float, py: Float): Boolean = px in x..right && py in y..bottom
}
