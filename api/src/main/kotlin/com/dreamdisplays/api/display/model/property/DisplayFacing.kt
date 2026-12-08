package com.dreamdisplays.api.display.model.property

import kotlinx.serialization.Serializable

/**
 * Facing direction of a display; [byte] is stable wire encoding
 * (not ordinal-derived).
 *
 * @since 1.0.x
 */
@Serializable
enum class DisplayFacing(val byte: Byte) {
    /**
     * Facing north (−Z).
     */
    NORTH(0),

    /**
     * Facing east (+X).
     */
    EAST(1),

    /**
     * Facing south (+Z).
     */
    SOUTH(2),

    /**
     * Facing west (−X).
     */
    WEST(3),

    /**
     * Facing up (+Y); display lies flat on the floor, visible from above.
     */
    UP(4),

    /**
     * Facing down (−Y); display lies flat on the ceiling, visible from below.
     */
    DOWN(5);

    /**
     * X of the unit vector this facing points along.
     */
    val stepX: Int
        get() = when (this) {
            EAST -> 1
            WEST -> -1
            else -> 0
        }

    /**
     * Y of the unit vector this facing points along.
     */
    val stepY: Int
        get() = when (this) {
            UP -> 1
            DOWN -> -1
            else -> 0
        }

    /**
     * Z of the unit vector this facing points along.
     */
    val stepZ: Int
        get() = when (this) {
            SOUTH -> 1
            NORTH -> -1
            else -> 0
        }

    /**
     * The facing 180 degrees from this one.
     */
    val opposite: DisplayFacing
        get() = when (this) {
            NORTH -> SOUTH
            SOUTH -> NORTH
            EAST -> WEST
            WEST -> EAST
            UP -> DOWN
            DOWN -> UP
        }

    companion object {
        fun fromByte(byte: Byte): DisplayFacing =
            entries.firstOrNull { it.byte == byte } ?: error("Unknown facing byte: $byte.")
    }
}
