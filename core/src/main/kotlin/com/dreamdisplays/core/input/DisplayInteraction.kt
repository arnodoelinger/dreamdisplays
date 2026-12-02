package com.dreamdisplays.core.input

import com.dreamdisplays.api.display.model.property.DisplayId

/**
 * Represents an interaction with a display, such as right-clicking or looking at it.
 *
 * Used for input handling and event dispatching.
 */
sealed interface DisplayInteraction {
    data class RightClicked(val displayId: DisplayId) : DisplayInteraction
    data class Looked(val displayId: DisplayId) : DisplayInteraction
    data class LookedAway(val displayId: DisplayId) : DisplayInteraction
}
