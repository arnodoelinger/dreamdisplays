package com.dreamdisplays.core.server.selection

import com.dreamdisplays.api.display.model.property.DisplayRotation

/**
 * Horizontal cardinal.
 */
enum class Cardinal {
    NORTH,
    EAST,
    SOUTH,
    WEST;

    /**
     * Maps this cardinal to the [DisplayRotation] used to orient
     * floor / ceiling content.
     */
    fun toContentRotation(): DisplayRotation = when (this) {
        NORTH -> DisplayRotation.NONE
        EAST -> DisplayRotation.RIGHT
        SOUTH -> DisplayRotation.HALF_TURN
        WEST -> DisplayRotation.LEFT
    }
}
