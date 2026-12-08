package com.dreamdisplays.core.overlay

/**
 * Represents events related to overlays.
 */
sealed interface OverlayEvent {
    data class CloseRequested(val animated: Boolean = true) : OverlayEvent
}
