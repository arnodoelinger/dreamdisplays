@file:Suppress("DEPRECATION")

package com.dreamdisplays.api.display.placement

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.DisplayTransformProvider
import com.dreamdisplays.api.display.transform.DisplayTransforms

/**
 * A point or vector in 3D space.
 *
 * *Deprecated. Use [com.dreamdisplays.api.display.geometry.Vector3].*
 *
 * @since 1.10.x
 */
@Experimental
@Deprecated(
    "Use Vector3.",
    ReplaceWith("Vector3", "com.dreamdisplays.api.display.geometry.Vector3"),
)
data class Vec3(val x: Double, val y: Double, val z: Double)

/**
 * How a display's own block space maps into the world at one moment.
 *
 * *Deprecated. Use [DisplayTransform].*
 *
 * @since 1.10.x
 */
@Experimental
@Deprecated("Use DisplayTransform.")
class PlacementTransform @JvmOverloads constructor(
    val anchorX: Int, val anchorY: Int, val anchorZ: Int,
    val originX: Double, val originY: Double, val originZ: Double,
    val rotationX: Double = 0.0, val rotationY: Double = 0.0, val rotationZ: Double = 0.0, val rotationW: Double = 1.0,
    val scaleX: Double = 1.0, val scaleY: Double = 1.0, val scaleZ: Double = 1.0,
) {
    /**
     * Rotates the vector ([x], [y], [z]) by the transform's rotation
     * (no move, no scale).
     */
    fun rotate(x: Double, y: Double, z: Double): Vec3 = rotateBy(x, y, z, rotationX, rotationY, rotationZ, rotationW)

    /**
     * Undoes [rotate].
     */
    fun inverseRotate(x: Double, y: Double, z: Double): Vec3 = rotateBy(x, y, z, -rotationX, -rotationY, -rotationZ, rotationW)

    /**
     * The world position of the local-space point ([x], [y], [z]).
     */
    fun toWorld(x: Double, y: Double, z: Double): Vec3 {
        val r = rotate((x - anchorX) * scaleX, (y - anchorY) * scaleY, (z - anchorZ) * scaleZ)
        return Vec3(originX + r.x, originY + r.y, originZ + r.z)
    }

    /**
     * The local-space position of the world point ([x], [y], [z]).
     */
    fun toLocal(x: Double, y: Double, z: Double): Vec3 {
        val r = inverseRotate(x - originX, y - originY, z - originZ)
        return Vec3(anchorX + r.x / scaleX, anchorY + r.y / scaleY, anchorZ + r.z / scaleZ)
    }

    /**
     * The same mapping as a [DisplayTransform].
     */
    fun toDisplayTransform(): DisplayTransform = DisplayTransform(
        anchorX.toDouble(), anchorY.toDouble(), anchorZ.toDouble(), originX, originY, originZ,
        rotationX, rotationY, rotationZ, rotationW, scaleX, scaleY, scaleZ,
    )

    private fun rotateBy(x: Double, y: Double, z: Double, qx: Double, qy: Double, qz: Double, qw: Double): Vec3 {
        val tx = 2 * (qy * z - qz * y)
        val ty = 2 * (qz * x - qx * z)
        val tz = 2 * (qx * y - qy * x)
        return Vec3(
            x + qw * tx + (qy * tz - qz * ty),
            y + qw * ty + (qz * tx - qx * tz),
            z + qw * tz + (qx * ty - qy * tx),
        )
    }
}

/**
 * Says where one display really is right now.
 *
 * *Deprecated. Return a [DisplayTransform].*
 *
 * @since 1.10.x
 */
@Experimental
@Deprecated("Return a DisplayTransform.")
fun interface DisplayPlacement {
    /**
     * The transform at [partialTick] (0..1 between game ticks).
     *
     * Called every frame.
     */
    fun transform(partialTick: Float): PlacementTransform
}

/**
 * Supplies placements. Asked for every display, often (every frame), so look the display up in a map
 * and answer `null` when it is not yours.
 *
 * *Deprecated. Use [DisplayTransformProvider].*
 *
 * @since 1.10.x
 */
@Experimental
@Deprecated("Use DisplayTransformProvider.")
fun interface DisplayPlacementProvider {
    /**
     * The placement of [displayId], or `null` when the display sits at its
     * stored coordinates.
     */
    fun placementOf(displayId: DisplayId): DisplayPlacement?
}

/**
 * Where [DisplayPlacementProvider]s are registered.
 *
 * *Deprecated. Use [DisplayTransforms].*
 *
 * @since 1.10.x
 */
@Experimental
@Deprecated("Use DisplayTransforms.")
interface DisplayPlacements {
    /**
     * Registers [provider]; close the handle (or end the session that owns
     * it) to remove it.
     */
    fun register(provider: DisplayPlacementProvider): AutoCloseable
}

/**
 * Serves the old placement providers through [DisplayTransforms].
 */
@OptIn(Experimental::class)
internal class LegacyPlacements(private val transforms: DisplayTransforms) : DisplayPlacements {
    override fun register(provider: DisplayPlacementProvider): AutoCloseable =
        transforms.register(
            DisplayTransformProvider { display, partialTick ->
                provider.placementOf(display.id)?.transform(partialTick)?.toDisplayTransform()
            },
        )
}
