package com.dreamdisplays.api.display.geometry

import com.dreamdisplays.api.display.model.property.DisplayFacing
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The blocks a display occupies in its stored block space: the minimum
 * corner block, the width and height of the picture in blocks, the way
 * it faces and its depth (blocks it extends away from the wall, `1` for
 * a flat display).
 *
 * Example:
 * ```
 * val box = DisplayBox.between(10, 64, 20, 13, 66, 20, DisplayFacing.NORTH) // Box
 * box.contains(12, 65, 20) // true
 * box.distanceTo(eye.x, eye.y, eye.z, display.transform) // Distance
 * ```
 *
 * @since 1.10.x
 */
class DisplayBox @JvmOverloads constructor(
    /**
     * X of the minimum corner block.
     */
    val minX: Int,

    /**
     * Y of the minimum corner block.
     */
    val minY: Int,

    /**
     * Z of the minimum corner block.
     */
    val minZ: Int,

    /**
     * Width of the picture in blocks.
     */
    val width: Int,

    /**
     * Height of the picture in blocks.
     */
    val height: Int,

    /**
     * The way the picture faces.
     */
    val facing: DisplayFacing,

    /**
     * Blocks the display extends away from [facing]; `1` for a flat display.
     */
    val depth: Int = 1,
) {
    init {
        require(width > 0 && height > 0 && depth > 0) { "Display size must be positive, got ${width}x${height}x$depth." }
    }

    /**
     * Blocks along the world X axis.
     */
    val sizeX: Int
        get() = when (facing) {
            DisplayFacing.EAST, DisplayFacing.WEST -> depth
            else -> width
        }

    /**
     * Blocks along the world Y axis.
     */
    val sizeY: Int
        get() = when (facing) {
            DisplayFacing.UP, DisplayFacing.DOWN -> depth
            else -> height
        }

    /**
     * Blocks along the world Z axis.
     */
    val sizeZ: Int
        get() = when (facing) {
            DisplayFacing.NORTH, DisplayFacing.SOUTH -> depth
            DisplayFacing.EAST, DisplayFacing.WEST -> width
            DisplayFacing.UP, DisplayFacing.DOWN -> height
        }

    /**
     * X of the maximum corner block.
     */
    val maxX: Int get() = minX + sizeX - 1

    /**
     * Y of the maximum corner block.
     */
    val maxY: Int get() = minY + sizeY - 1

    /**
     * Z of the maximum corner block.
     */
    val maxZ: Int get() = minZ + sizeZ - 1

    /**
     * X of the center of the box.
     */
    val centerX: Double get() = minX + sizeX / 2.0

    /**
     * Y of the center of the box.
     */
    val centerY: Double get() = minY + sizeY / 2.0

    /**
     * Z of the center of the box.
     */
    val centerZ: Double get() = minZ + sizeZ / 2.0

    /**
     * `true` when the block ([x], [y], [z]) is one of the display's blocks.
     */
    fun contains(x: Int, y: Int, z: Int): Boolean = x in minX..maxX && y in minY..maxY && z in minZ..maxZ

    /**
     * `true` when the point ([x], [y], [z]) lies inside the box placed by [transform].
     */
    @JvmOverloads
    fun contains(x: Double, y: Double, z: Double, transform: DisplayTransform = DisplayTransform.IDENTITY): Boolean {
        if (transform.isIdentity) return containsLocal(x, y, z)
        val local = transform.toLocal(x, y, z)
        return containsLocal(local.x, local.y, local.z)
    }

    /**
     * Distance from the block ([x], [y], [z]) to the nearest block of the display;
     * `0` for its own blocks.
     */
    fun distanceTo(x: Int, y: Int, z: Int): Double {
        val dx = (x - x.coerceIn(minX, maxX)).toLong()
        val dy = (y - y.coerceIn(minY, maxY)).toLong()
        val dz = (z - z.coerceIn(minZ, maxZ)).toLong()
        return sqrt((dx * dx + dy * dy + dz * dz).toDouble())
    }

    /**
     * Distance from the point ([x], [y], [z]) to the box placed by [transform];
     * `0` inside it.
     */
    @JvmOverloads
    fun distanceTo(x: Double, y: Double, z: Double, transform: DisplayTransform = DisplayTransform.IDENTITY): Double {
        val t = transform
        return rotateBy(
            x - t.positionX,
            y - t.positionY,
            z - t.positionZ,
            -t.rotationX,
            -t.rotationY,
            -t.rotationZ,
            t.rotationW
        ) { vx, vy, vz ->
            val dx = gap(vx, (minX - t.pivotX) * t.scaleX, (maxX + 1 - t.pivotX) * t.scaleX)
            val dy = gap(vy, (minY - t.pivotY) * t.scaleY, (maxY + 1 - t.pivotY) * t.scaleY)
            val dz = gap(vz, (minZ - t.pivotZ) * t.scaleZ, (maxZ + 1 - t.pivotZ) * t.scaleZ)
            sqrt(dx * dx + dy * dy + dz * dz)
        }
    }

    /**
     * The display's center and axes, placed by [transform]. Block precision with no offset from the surface:
     * it's good for a sound source or an effect, but definitely not for drawing.
     */
    @JvmOverloads
    fun pose(transform: DisplayTransform = DisplayTransform.IDENTITY): DisplayPose {
        val n = facing
        val u = uAxis()
        val v = vAxis()
        if (transform.isIdentity) {
            return DisplayPose(
                centerX, centerY, centerZ,
                n.stepX.toDouble(), n.stepY.toDouble(), n.stepZ.toDouble(),
                u[0], u[1], u[2], v[0], v[1], v[2],
            )
        }
        val center = transform.toWorld(centerX, centerY, centerZ)
        val normal = axisDirection(transform, n.stepX.toDouble(), n.stepY.toDouble(), n.stepZ.toDouble())
        val uWorld = axisDirection(transform, u[0], u[1], u[2])
        val vWorld = axisDirection(transform, v[0], v[1], v[2])
        return DisplayPose(
            center.x, center.y, center.z, normal.x, normal.y, normal.z,
            uWorld.x, uWorld.y, uWorld.z, vWorld.x, vWorld.y, vWorld.z,
        )
    }

    /**
     * Writes the center (`out[0..2]`) and radius (`out[3]`) of the sphere around the box placed by [transform] into
     * [out], without allocating when there is no transform.
     */
    @JvmOverloads
    fun boundingSphere(out: DoubleArray, transform: DisplayTransform = DisplayTransform.IDENTITY) {
        val sx = sizeX * abs(transform.scaleX)
        val sy = sizeY * abs(transform.scaleY)
        val sz = sizeZ * abs(transform.scaleZ)
        out[3] = 0.5 * sqrt(sx * sx + sy * sy + sz * sz)
        if (transform.isIdentity) {
            out[0] = centerX
            out[1] = centerY
            out[2] = centerZ
            return
        }
        val center = transform.toWorld(centerX, centerY, centerZ)
        out[0] = center.x
        out[1] = center.y
        out[2] = center.z
    }

    /**
     * Where the ray from ([originX], [originY], [originZ]) along ([dirX], [dirY], [dirZ]) meets the front face of the
     * box placed by [transform]: the ray parameter (the distance for a unit direction), or `-1` when it misses or
     * arrives from behind.
     */
    @JvmOverloads
    fun raycast(
        originX: Double, originY: Double, originZ: Double,
        dirX: Double, dirY: Double, dirZ: Double,
        transform: DisplayTransform = DisplayTransform.IDENTITY,
    ): Double {
        val o = if (transform.isIdentity) Vector3(originX, originY, originZ) else transform.toLocal(
            originX,
            originY,
            originZ
        )
        val d = if (transform.isIdentity) {
            Vector3(dirX, dirY, dirZ)
        } else {
            val r = transform.inverseRotate(dirX, dirY, dirZ)
            Vector3(r.x / transform.scaleX, r.y / transform.scaleY, r.z / transform.scaleZ)
        }
        return when (facing) {
            DisplayFacing.NORTH -> hitFace(o.z, d.z, minZ.toDouble(), -1, o.x, d.x, minX, maxX, o.y, d.y, minY, maxY)
            DisplayFacing.SOUTH -> hitFace(o.z, d.z, maxZ + 1.0, 1, o.x, d.x, minX, maxX, o.y, d.y, minY, maxY)
            DisplayFacing.WEST -> hitFace(o.x, d.x, minX.toDouble(), -1, o.z, d.z, minZ, maxZ, o.y, d.y, minY, maxY)
            DisplayFacing.EAST -> hitFace(o.x, d.x, maxX + 1.0, 1, o.z, d.z, minZ, maxZ, o.y, d.y, minY, maxY)
            DisplayFacing.DOWN -> hitFace(o.y, d.y, minY.toDouble(), -1, o.x, d.x, minX, maxX, o.z, d.z, minZ, maxZ)
            DisplayFacing.UP -> hitFace(o.y, d.y, maxY + 1.0, 1, o.x, d.x, minX, maxX, o.z, d.z, minZ, maxZ)
        }
    }

    /**
     * The same box moved by ([dx], [dy], [dz]) blocks.
     */
    fun offset(dx: Int, dy: Int, dz: Int): DisplayBox =
        DisplayBox(minX + dx, minY + dy, minZ + dz, width, height, facing, depth)

    /**
     * `true` when this box and [other] sit immediately next to each other: aligned (overlapping
     * or touching) on two axes, and separated by at most one block -- touching directly, or
     * across a single wall's thickness -- on the third. Diagonal neighbors, and boxes separated
     * by more than one block along their facing axis, are not adjacent. Does not consider which
     * world either box is in; callers with more than one world must check that themselves first.
     */
    fun isAdjacentTo(other: DisplayBox): Boolean {
        val gaps = [
            axisGap(minX, maxX, other.minX, other.maxX),
            axisGap(minY, maxY, other.minY, other.maxY),
            axisGap(minZ, maxZ, other.minZ, other.maxZ),
        ]
        return gaps.count { it > 0 } <= 1 && gaps.all { it <= 1 }
    }

    override fun equals(other: Any?): Boolean =
        other is DisplayBox && minX == other.minX && minY == other.minY && minZ == other.minZ &&
                width == other.width && height == other.height && facing == other.facing && depth == other.depth

    override fun hashCode(): Int {
        var hash = minX
        hash = 31 * hash + minY
        hash = 31 * hash + minZ
        hash = 31 * hash + width
        hash = 31 * hash + height
        hash = 31 * hash + facing.hashCode()
        return 31 * hash + depth
    }

    override fun toString(): String =
        "DisplayBox(min=($minX, $minY, $minZ), ${width}x${height}x$depth, facing=$facing)"

    private fun containsLocal(x: Double, y: Double, z: Double): Boolean =
        x >= minX && x <= maxX + 1 && y >= minY && y <= maxY + 1 && z >= minZ && z <= maxZ + 1

    private fun uAxis(): DoubleArray = when (facing) {
        DisplayFacing.NORTH -> doubleArrayOf(-1.0, 0.0, 0.0)
        DisplayFacing.SOUTH -> doubleArrayOf(1.0, 0.0, 0.0)
        DisplayFacing.EAST -> doubleArrayOf(0.0, 0.0, -1.0)
        DisplayFacing.WEST -> doubleArrayOf(0.0, 0.0, 1.0)
        DisplayFacing.UP, DisplayFacing.DOWN -> doubleArrayOf(1.0, 0.0, 0.0)
    }

    private fun vAxis(): DoubleArray = when (facing) {
        DisplayFacing.UP, DisplayFacing.DOWN -> doubleArrayOf(0.0, 0.0, 1.0)
        else -> doubleArrayOf(0.0, 1.0, 0.0)
    }

    private fun axisDirection(transform: DisplayTransform, x: Double, y: Double, z: Double): Vector3 {
        val r = transform.rotate(x * sign(transform.scaleX), y * sign(transform.scaleY), z * sign(transform.scaleZ))
        val length = r.length
        return if (length == 0.0) r else Vector3(r.x / length, r.y / length, r.z / length)
    }

    private fun hitFace(
        o: Double, d: Double, plane: Double, outward: Int,
        oa: Double, da: Double, minA: Int, maxA: Int,
        ob: Double, db: Double, minB: Int, maxB: Int,
    ): Double {
        if (d * outward >= 0) return MISS
        val t = (plane - o) / d
        if (t < 0) return MISS
        val a = oa + da * t
        val b = ob + db * t
        if (a < minA || a > maxA + 1 || b < minB || b > maxB + 1) return MISS
        return t
    }

    companion object {
        private const val MISS = -1.0

        @JvmStatic
        fun between(x1: Int, y1: Int, z1: Int, x2: Int, y2: Int, z2: Int, facing: DisplayFacing): DisplayBox {
            val sx = abs(x1 - x2) + 1
            val sy = abs(y1 - y2) + 1
            val sz = abs(z1 - z2) + 1
            val (w, h, d) = when (facing) {
                DisplayFacing.NORTH, DisplayFacing.SOUTH -> Triple(sx, sy, sz)
                DisplayFacing.EAST, DisplayFacing.WEST -> Triple(sz, sy, sx)
                DisplayFacing.UP, DisplayFacing.DOWN -> Triple(sx, sz, sy)
            }
            return DisplayBox(min(x1, x2), min(y1, y2), min(z1, z2), w, h, facing, d)
        }

        private fun gap(value: Double, a: Double, b: Double): Double {
            val low = min(a, b)
            val high = max(a, b)
            return when {
                value < low -> low - value
                value > high -> value - high
                else -> 0.0
            }
        }

        private fun sign(value: Double): Double = if (value < 0) -1.0 else 1.0

        /**
         * Blocks strictly between integer ranges `[aMin, aMax]` and `[bMin, bMax]` along one
         * axis; `0` when they touch or overlap.
         */
        private fun axisGap(aMin: Int, aMax: Int, bMin: Int, bMax: Int): Int = when {
            aMax < bMin -> bMin - aMax - 1
            bMax < aMin -> aMin - bMax - 1
            else -> 0
        }
    }
}
