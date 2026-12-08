package com.dreamdisplays.api.display.geometry

import com.dreamdisplays.api.display.model.property.DisplayFacing

/**
 * The block-space math `Dream Displays` itself uses for its displays: how far a point is from
 * a display, whether it is inside one, where a display's center and axes are.
 *
 * A display is described by its minimum corner block, its width and height in blocks, its facing
 * and its depth (blocks it extends away from the wall, `1` for a flat display).
 *
 * *Deprecated. Use [DisplayBox].*
 *
 * @since 1.10.x
 */
@Deprecated("Use DisplayBox.")
object DisplayGeometry {
    private fun box(minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int) =
        DisplayBox(minX, minY, minZ, width.coerceAtLeast(1), height.coerceAtLeast(1), facing, depth.coerceAtLeast(1))

    /**
     * `true` when the block ([x], [y], [z]) is one of the display's blocks.
     */
    @Deprecated(
        "Use DisplayBox.contains.",
        ReplaceWith(
            "DisplayBox(minX, minY, minZ, width, height, facing, depth).contains(x, y, z)",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    @JvmStatic
    @JvmOverloads
    fun isInBounds(
        x: Int, y: Int, z: Int,
        minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int = 1,
    ): Boolean = box(minX, minY, minZ, width, height, facing, depth).contains(x, y, z)

    /**
     * `true` when the point ([x], [y], [z]) lies inside the display's box.
     */
    @Deprecated(
        "Use DisplayBox.contains.",
        ReplaceWith(
            "DisplayBox(minX, minY, minZ, width, height, facing, depth).contains(x, y, z)",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    @JvmStatic
    @JvmOverloads
    fun isInBounds(
        x: Double, y: Double, z: Double,
        minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int = 1,
    ): Boolean = box(minX, minY, minZ, width, height, facing, depth).contains(x, y, z)

    /**
     * `true` when the point ([x], [y], [z]) is the nearest point to
     * the display's box.
     */
    @Deprecated(
        "Use DisplayBox.distanceTo.",
        ReplaceWith(
            "DisplayBox(minX, minY, minZ, width, height, facing, depth).distanceTo(x, y, z)",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    @JvmStatic
    @JvmOverloads
    fun distanceTo(
        x: Int, y: Int, z: Int,
        minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int = 1,
    ): Double = box(minX, minY, minZ, width, height, facing, depth).distanceTo(x, y, z)

    /**
     * Distance from the point ([x], [y], [z]) to the display's box; `0`
     * inside it.
     */
    @Deprecated(
        "Use DisplayBox.distanceTo.",
        ReplaceWith(
            "DisplayBox(minX, minY, minZ, width, height, facing, depth).distanceTo(x, y, z)",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    @JvmStatic
    @JvmOverloads
    fun distanceTo(
        x: Double, y: Double, z: Double,
        minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int = 1,
    ): Double = box(minX, minY, minZ, width, height, facing, depth).distanceTo(x, y, z)

    /**
     * Writes the center (`out[0..2]`) and radius (`out[3]`) of the sphere
     * around the display's box into [out], without allocating.
     *
     * Used for per-frame culling.
     */
    @Deprecated(
        "Use DisplayBox.boundingSphere.",
        ReplaceWith(
            "DisplayBox(minX, minY, minZ, width, height, facing, depth).boundingSphere(out)",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    @JvmStatic
    fun boundingSphere(
        minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int, out: DoubleArray,
    ): Unit = box(minX, minY, minZ, width, height, facing, depth).boundingSphere(out)

    /**
     * The display's center and axes. Block-center precision with no offset
     * from the surface: it's good for placing a sound source or an effect,
     * but, obviously, not for drawing the picture.
     */
    @Deprecated(
        "Use DisplayBox.pose.",
        ReplaceWith(
            "DisplayBox(minX, minY, minZ, width, height, facing, depth).pose()",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    @JvmStatic
    @JvmOverloads
    fun pose(
        minX: Int, minY: Int, minZ: Int, width: Int, height: Int, facing: DisplayFacing, depth: Int = 1,
    ): DisplayPose = box(minX, minY, minZ, width, height, facing, depth).pose()
}
