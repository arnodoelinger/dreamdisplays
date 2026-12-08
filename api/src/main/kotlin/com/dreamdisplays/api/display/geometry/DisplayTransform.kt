package com.dreamdisplays.api.display.geometry

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * How a display's stored block space maps into the world.
 *
 * Example:
 * ```
 * val transform = DisplayTransform(
 *     pivotX = anchor.x.toDouble(),
 *     pivotY = anchor.y.toDouble(),
 *     pivotZ = anchor.z.toDouble(),
 *     positionX = world.x,
 *     positionY = world.y,
 *     positionZ = world.z,
 *     rotationX = q.x,
 *     rotationY = q.y,
 *     rotationZ = q.z,
 *     rotationW = q.w,
 * )
 * transform.toWorld(12.5, 65.0, 20.0)
 * ```
 *
 * The rotation is normalized (a zero quaternion means no rotation); the scale may be negative but not zero.
 *
 * @since 1.10.x
 */
class DisplayTransform @JvmOverloads constructor(
    /**
     * X of the stored-space point the transform turns around.
     */
    val pivotX: Double,

    /**
     * Y of the stored-space point the transform turns around.
     */
    val pivotY: Double,

    /**
     * Z of the stored-space point the transform turns around.
     */
    val pivotZ: Double,

    /**
     * World X of the pivot.
     */
    val positionX: Double,

    /**
     * World Y of the pivot.
     */
    val positionY: Double,

    /**
     * World Z of the pivot.
     */
    val positionZ: Double,

    rotationX: Double = 0.0,
    rotationY: Double = 0.0,
    rotationZ: Double = 0.0,
    rotationW: Double = 1.0,

    /**
     * Scale along the stored X axis, applied before the rotation.
     */
    val scaleX: Double = 1.0,

    /**
     * Scale along the stored Y axis, applied before the rotation.
     */
    val scaleY: Double = 1.0,

    /**
     * Scale along the stored Z axis, applied before the rotation.
     */
    val scaleZ: Double = 1.0,
) {
    /**
     * X of the rotation quaternion.
     */
    val rotationX: Double

    /**
     * Y of the rotation quaternion.
     */
    val rotationY: Double

    /**
     * Z of the rotation quaternion.
     */
    val rotationZ: Double

    /**
     * W of the rotation quaternion.
     */
    val rotationW: Double

    /**
     * `true` when the transform leaves every point where it is.
     */
    val isIdentity: Boolean
        get() = rotationX == 0.0 && rotationY == 0.0 && rotationZ == 0.0 && abs(rotationW) == 1.0 &&
            scaleX == 1.0 && scaleY == 1.0 && scaleZ == 1.0 &&
            positionX == pivotX && positionY == pivotY && positionZ == pivotZ

    init {
        require(
            pivotX.isFinite() && pivotY.isFinite() && pivotZ.isFinite() &&
                    positionX.isFinite() && positionY.isFinite() && positionZ.isFinite() &&
                    rotationX.isFinite() && rotationY.isFinite() && rotationZ.isFinite() && rotationW.isFinite() &&
                    scaleX.isFinite() && scaleY.isFinite() && scaleZ.isFinite(),
        ) { "Display transform values must be finite." }
        require(scaleX != 0.0 && scaleY != 0.0 && scaleZ != 0.0) { "Display transform scale must not be zero." }
        val length = sqrt(rotationX * rotationX + rotationY * rotationY + rotationZ * rotationZ + rotationW * rotationW)
        if (length < MIN_QUATERNION_LENGTH) {
            this.rotationX = 0.0
            this.rotationY = 0.0
            this.rotationZ = 0.0
            this.rotationW = 1.0
        } else {
            this.rotationX = rotationX / length
            this.rotationY = rotationY / length
            this.rotationZ = rotationZ / length
            this.rotationW = rotationW / length
        }
    }

    /**
     * The world position of the stored-space point ([x], [y], [z]).
     */
    fun toWorld(x: Double, y: Double, z: Double): Vector3 =
        rotateBy((x - pivotX) * scaleX, (y - pivotY) * scaleY, (z - pivotZ) * scaleZ, rotationX, rotationY, rotationZ, rotationW) { rx, ry, rz ->
            Vector3(positionX + rx, positionY + ry, positionZ + rz)
        }

    /**
     * The stored-space position of the world point ([x], [y], [z]); undoes [toWorld].
     */
    fun toLocal(x: Double, y: Double, z: Double): Vector3 =
        rotateBy(x - positionX, y - positionY, z - positionZ, -rotationX, -rotationY, -rotationZ, rotationW) { rx, ry, rz ->
            Vector3(pivotX + rx / scaleX, pivotY + ry / scaleY, pivotZ + rz / scaleZ)
        }

    /**
     * Turns the direction ([x], [y], [z]) by the rotation only (no move, no scale).
     */
    fun rotate(x: Double, y: Double, z: Double): Vector3 =
        rotateBy(x, y, z, rotationX, rotationY, rotationZ, rotationW) { rx, ry, rz -> Vector3(rx, ry, rz) }

    /**
     * Undoes [rotate].
     */
    fun inverseRotate(x: Double, y: Double, z: Double): Vector3 =
        rotateBy(x, y, z, -rotationX, -rotationY, -rotationZ, rotationW) { rx, ry, rz -> Vector3(rx, ry, rz) }

    /**
     * A copy turning around the stored-space point ([x], [y], [z]) instead.
     */
    fun withPivot(x: Double, y: Double, z: Double): DisplayTransform =
        DisplayTransform(x, y, z, positionX, positionY, positionZ, rotationX, rotationY, rotationZ, rotationW, scaleX, scaleY, scaleZ)

    /**
     * A copy that puts the pivot at the world point ([x], [y], [z]) instead.
     */
    fun withPosition(x: Double, y: Double, z: Double): DisplayTransform =
        DisplayTransform(pivotX, pivotY, pivotZ, x, y, z, rotationX, rotationY, rotationZ, rotationW, scaleX, scaleY, scaleZ)

    /**
     * A copy with the rotation quaternion ([x], [y], [z], [w]) instead.
     */
    fun withRotation(x: Double, y: Double, z: Double, w: Double): DisplayTransform =
        DisplayTransform(pivotX, pivotY, pivotZ, positionX, positionY, positionZ, x, y, z, w, scaleX, scaleY, scaleZ)

    /**
     * A copy turned [radians] around the axis ([axisX], [axisY], [axisZ])
     * instead of its own rotation.
     */
    fun withAxisAngle(axisX: Double, axisY: Double, axisZ: Double, radians: Double): DisplayTransform {
        val length = sqrt(axisX * axisX + axisY * axisY + axisZ * axisZ)
        require(length > 0.0) { "Rotation axis must not be zero." }
        val s = sin(radians / 2) / length
        return withRotation(axisX * s, axisY * s, axisZ * s, cos(radians / 2))
    }

    /**
     * A copy with the per-axis scale ([x], [y], [z]) instead.
     */
    fun withScale(x: Double, y: Double, z: Double): DisplayTransform =
        DisplayTransform(pivotX, pivotY, pivotZ, positionX, positionY, positionZ, rotationX, rotationY, rotationZ, rotationW, x, y, z)

    /**
     * A copy scaled by [scale] on every axis instead.
     */
    fun withScale(scale: Double): DisplayTransform = withScale(scale, scale, scale)

    /**
     * The transform [t] of the way from this one to [to] (`0` = this, `1` = [to]):
     * points, pivot and scale move in a straight line, the rotation along the shortest arc.
     */
    fun interpolate(to: DisplayTransform, t: Double): DisplayTransform {
        var bx = to.rotationX
        var by = to.rotationY
        var bz = to.rotationZ
        var bw = to.rotationW
        var dot = rotationX * bx + rotationY * by + rotationZ * bz + rotationW * bw
        if (dot < 0) {
            bx = -bx; by = -by; bz = -bz; bw = -bw
            dot = -dot
        }
        val from: Double
        val toward: Double
        if (dot > SLERP_LINEAR_THRESHOLD) {
            from = 1 - t
            toward = t
        } else {
            val theta = acos(dot.coerceAtMost(1.0))
            val sinTheta = sin(theta)
            from = sin((1 - t) * theta) / sinTheta
            toward = sin(t * theta) / sinTheta
        }
        return DisplayTransform(
            lerp(pivotX, to.pivotX, t), lerp(pivotY, to.pivotY, t), lerp(pivotZ, to.pivotZ, t),
            lerp(positionX, to.positionX, t), lerp(positionY, to.positionY, t), lerp(positionZ, to.positionZ, t),
            rotationX * from + bx * toward, rotationY * from + by * toward,
            rotationZ * from + bz * toward, rotationW * from + bw * toward,
            lerp(scaleX, to.scaleX, t), lerp(scaleY, to.scaleY, t), lerp(scaleZ, to.scaleZ, t),
        )
    }

    override fun equals(other: Any?): Boolean =
        other is DisplayTransform &&
            pivotX == other.pivotX && pivotY == other.pivotY && pivotZ == other.pivotZ &&
            positionX == other.positionX && positionY == other.positionY && positionZ == other.positionZ &&
            rotationX == other.rotationX && rotationY == other.rotationY && rotationZ == other.rotationZ &&
            rotationW == other.rotationW &&
            scaleX == other.scaleX && scaleY == other.scaleY && scaleZ == other.scaleZ

    override fun hashCode(): Int =
        [pivotX, pivotY, pivotZ, positionX, positionY, positionZ, rotationX, rotationY, rotationZ, rotationW, scaleX, scaleY, scaleZ]
            .fold(17) { hash, value -> 31 * hash + (value + 0.0).hashCode() }

    override fun toString(): String =
        "DisplayTransform(pivot=($pivotX, $pivotY, $pivotZ), position=($positionX, $positionY, $positionZ), " +
            "rotation=($rotationX, $rotationY, $rotationZ, $rotationW), scale=($scaleX, $scaleY, $scaleZ))"

    companion object {
        private const val MIN_QUATERNION_LENGTH = 1e-12
        private const val SLERP_LINEAR_THRESHOLD = 0.9995

        @JvmField
        val IDENTITY: DisplayTransform = DisplayTransform(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

        @JvmStatic
        fun translation(x: Double, y: Double, z: Double): DisplayTransform = DisplayTransform(0.0, 0.0, 0.0, x, y, z)

        private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t
    }
}

/**
 * Rotates ([x], [y], [z]) by the unit quaternion ([qx], [qy], [qz], [qw])
 * and hands the result to [block].
 */
internal inline fun <T> rotateBy(
    x: Double, y: Double, z: Double,
    qx: Double, qy: Double, qz: Double, qw: Double,
    block: (Double, Double, Double) -> T,
): T {
    val tx = 2 * (qy * z - qz * y)
    val ty = 2 * (qz * x - qx * z)
    val tz = 2 * (qx * y - qy * x)
    return block(
        x + qw * tx + (qy * tz - qz * ty),
        y + qw * ty + (qz * tx - qx * tz),
        z + qw * tz + (qx * ty - qy * tx),
    )
}
