package com.dreamdisplays.api.display.model.property

/**
 * The bounds of a display: its minimum corner block, size and facing,
 * as stored.
 *
 * `Display.box` has the exact blocks (with depth) and `Display.transform`
 * where they really are.
 *
 * @since 1.8.x
 */
data class DisplayBounds(
    /**
     * The [x] coordinate of the display's minimum corner block.
     */
    val x: Double,

    /**
     * The [y] coordinate of the display's minimum corner block.
     */
    val y: Double,

    /**
     * The [z] coordinate of the display's minimum corner block.
     */
    val z: Double,

    /**
     * The width of the display, in world units.
     */
    val width: Int,

    /**
     * The height of the display, in world units.
     */
    val height: Int,

    /**
     * The direction the display is facing.
     */
    val facing: DisplayFacing,
)
