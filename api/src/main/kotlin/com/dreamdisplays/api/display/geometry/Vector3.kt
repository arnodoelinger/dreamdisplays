package com.dreamdisplays.api.display.geometry

import kotlin.math.sqrt

/**
 * A point or direction in 3D space, in blocks.
 *
 * @since 1.10.x
 */
data class Vector3(val x: Double, val y: Double, val z: Double) {
    /**
     * Length of this vector.
     */
    val length: Double get() = sqrt(x * x + y * y + z * z)

    /**
     * This vector plus [other].
     */
    operator fun plus(other: Vector3): Vector3 = Vector3(x + other.x, y + other.y, z + other.z)

    /**
     * This vector minus [other].
     */
    operator fun minus(other: Vector3): Vector3 = Vector3(x - other.x, y - other.y, z - other.z)

    /**
     * This vector scaled by [factor].
     */
    operator fun times(factor: Double): Vector3 = Vector3(x * factor, y * factor, z * factor)

    /**
     * Distance from this point to [other].
     */
    fun distanceTo(other: Vector3): Double = (this - other).length

    companion object {
        /**
         * The origin, `(0, 0, 0)`.
         */
        @JvmField
        val ZERO: Vector3 = Vector3(0.0, 0.0, 0.0)
    }
}
