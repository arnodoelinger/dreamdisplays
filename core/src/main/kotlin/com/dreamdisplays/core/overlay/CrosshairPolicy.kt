package com.dreamdisplays.core.overlay

/**
 * Determines whether the crosshair should be suppressed.
 */
fun interface CrosshairPolicy {
    /**
     * @return `true` if the crosshair should be suppressed.
     */
    fun shouldSuppressCrosshair(): Boolean
}
