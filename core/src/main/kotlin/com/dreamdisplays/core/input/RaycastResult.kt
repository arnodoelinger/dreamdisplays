package com.dreamdisplays.core.input

import com.dreamdisplays.api.display.model.property.DisplayId

/**
 * Represents the result of a ray-cast against the displays.
 */
sealed interface RaycastResult {
    data object Miss : RaycastResult

    data class Hit(
        val displayId: DisplayId,
        val hitX: Double,
        val hitY: Double,
        val hitZ: Double,
        val distanceSq: Double,
    ) : RaycastResult
}
