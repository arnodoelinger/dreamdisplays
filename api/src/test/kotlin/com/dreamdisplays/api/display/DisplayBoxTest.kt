package com.dreamdisplays.api.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayFacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DisplayBoxTest {
    private val eps = 1e-9
    private val quarterTurn = DisplayTransform(0.0, 0.0, 0.0, 50.0, 0.0, 50.0, 0.0, sin(PI / 4), 0.0, cos(PI / 4))

    @Test
    fun `between reads width, height and depth from the facing like a selection`() {
        val north = DisplayBox.between(13, 66, 20, 10, 64, 20, DisplayFacing.NORTH)
        assertEquals(DisplayBox(10, 64, 20, 4, 3, DisplayFacing.NORTH), north)
        assertEquals(13, north.maxX)
        assertEquals(66, north.maxY)
        assertEquals(20, north.maxZ)

        val east = DisplayBox.between(11, 66, 23, 10, 64, 20, DisplayFacing.EAST)
        assertEquals(DisplayBox(10, 64, 20, 4, 3, DisplayFacing.EAST, depth = 2), east)
        assertEquals(2, east.sizeX)
        assertEquals(4, east.sizeZ)

        val floor = DisplayBox.between(0, 5, 0, 3, 5, 1, DisplayFacing.UP)
        assertEquals(DisplayBox(0, 5, 0, 4, 2, DisplayFacing.UP), floor)
        assertEquals(1, floor.sizeY)
        assertEquals(2.0, floor.centerX, eps)
        assertEquals(5.5, floor.centerY, eps)
        assertEquals(1.0, floor.centerZ, eps)
    }

    @Test
    fun `answers exactly like the old block math on every facing`() {
        val random = Random(42)
        repeat(2_000) {
            val facing = DisplayFacing.entries[random.nextInt(DisplayFacing.entries.size)]
            val box = DisplayBox(
                random.nextInt(-20, 20), random.nextInt(-20, 20), random.nextInt(-20, 20),
                random.nextInt(1, 6), random.nextInt(1, 6), facing, random.nextInt(1, 4),
            )
            val x = random.nextInt(-30, 30)
            val y = random.nextInt(-30, 30)
            val z = random.nextInt(-30, 30)
            val px = random.nextDouble(-30.0, 30.0)
            val py = random.nextDouble(-30.0, 30.0)
            val pz = random.nextDouble(-30.0, 30.0)
            assertEquals(OldMath.isInBounds(x, y, z, box), box.contains(x, y, z), "$box contains block $x $y $z")
            assertEquals(OldMath.distanceTo(x, y, z, box), box.distanceTo(x, y, z), eps, "$box block distance")
            assertEquals(OldMath.isInBounds(px, py, pz, box), box.contains(px, py, pz), "$box contains point")
            assertEquals(OldMath.distanceTo(px, py, pz, box), box.distanceTo(px, py, pz), eps, "$box point distance")
            val sphere = DoubleArray(4)
            box.boundingSphere(sphere)
            assertTrue(OldMath.boundingSphere(box).contentEquals(sphere), "$box bounding sphere")
        }
    }

    @Test
    fun `pose has the center and the facing axes`() {
        val pose = DisplayBox(10, 64, 20, 4, 3, DisplayFacing.NORTH).pose()
        assertEquals(12.0, pose.centerX, eps)
        assertEquals(65.5, pose.centerY, eps)
        assertEquals(20.5, pose.centerZ, eps)
        assertEquals(-1.0, pose.normalZ, eps)
        assertEquals(-1.0, pose.uAxisX, eps)
        assertEquals(1.0, pose.vAxisY, eps)
    }

    @Test
    fun `contains, distance and pose follow the transform`() {
        val box = DisplayBox(0, 0, 0, 4, 3, DisplayFacing.NORTH)
        assertTrue(box.contains(50.5, 1.5, 48.0, quarterTurn))
        assertFalse(box.contains(52.0, 1.5, 48.0, quarterTurn))
        assertEquals(0.0, box.distanceTo(50.5, 1.5, 48.0, quarterTurn), eps)
        assertEquals(5.0, box.distanceTo(50.5, 1.5, 55.0, quarterTurn), eps)
        assertEquals(3.0, box.distanceTo(54.0, 1.5, 48.0, quarterTurn), eps)

        val pose = box.pose(quarterTurn)
        assertEquals(50.5, pose.centerX, eps)
        assertEquals(1.5, pose.centerY, eps)
        assertEquals(48.0, pose.centerZ, eps)
        assertEquals(-1.0, pose.normalX, eps, "the picture now faces -x")
        assertEquals(1.0, pose.uAxisZ, eps)
        assertEquals(1.0, pose.vAxisY, eps)
    }

    @Test
    fun `distance to a box scaled differently per axis is exact`() {
        val box = DisplayBox(0, 0, 0, 1, 1, DisplayFacing.NORTH)
        val stretched = DisplayTransform.IDENTITY.withScale(2.0, 1.0, 1.0)
        assertEquals(1.0, box.distanceTo(3.0, 0.5, 0.5, stretched), eps)
        assertTrue(box.contains(1.5, 0.5, 0.5, stretched))
        val mirrored = DisplayTransform.IDENTITY.withScale(-1.0, 1.0, 1.0)
        assertEquals(0.0, box.distanceTo(-0.5, 0.5, 0.5, mirrored), eps)
        assertEquals(1.0, box.pose(mirrored).uAxisX, eps, "a mirror flips the picture's horizontal axis")
    }

    @Test
    fun `raycast meets only the front face from the front`() {
        val box = DisplayBox(0, 0, 0, 4, 3, DisplayFacing.NORTH)
        assertEquals(5.0, box.raycast(2.0, 1.5, -5.0, 0.0, 0.0, 1.0), eps)
        assertEquals(-1.0, box.raycast(2.0, 1.5, 5.0, 0.0, 0.0, -1.0), "from behind")
        assertEquals(-1.0, box.raycast(10.0, 1.5, -5.0, 0.0, 0.0, 1.0), "beside the picture")
        assertEquals(-1.0, box.raycast(2.0, 1.5, -5.0, 0.0, 0.0, -1.0), "looking away")

        assertEquals(10.0, box.raycast(40.0, 1.5, 48.0, 1.0, 0.0, 0.0, quarterTurn), eps)
        assertEquals(-1.0, box.raycast(40.0, 1.5, 48.0, 0.0, 0.0, 1.0, quarterTurn))

        val up = DisplayBox(0, 0, 0, 2, 2, DisplayFacing.UP)
        assertEquals(4.0, up.raycast(1.0, 5.0, 1.0, 0.0, -1.0, 0.0), eps)
    }

    @Test
    fun `bounding sphere follows and scales with the transform`() {
        val box = DisplayBox(0, 0, 0, 4, 3, DisplayFacing.NORTH)
        val sphere = DoubleArray(4)
        box.boundingSphere(sphere, quarterTurn.withScale(2.0))
        assertEquals(51.0, sphere[0], eps)
        assertEquals(3.0, sphere[1], eps)
        assertEquals(46.0, sphere[2], eps)
        assertEquals(sqrt(16.0 + 9.0 + 1.0), sphere[3], eps)
    }

    @Test
    fun `offset moves the box and bad sizes are refused`() {
        assertEquals(DisplayBox(11, 62, 23, 4, 3, DisplayFacing.SOUTH), DisplayBox(10, 64, 20, 4, 3, DisplayFacing.SOUTH).offset(1, -2, 3))
        assertFailsWith<IllegalArgumentException> { DisplayBox(0, 0, 0, 0, 3, DisplayFacing.NORTH) }
        assertFailsWith<IllegalArgumentException> { DisplayBox(0, 0, 0, 4, 3, DisplayFacing.NORTH, depth = 0) }
    }

    private object OldMath {
        fun bounds(box: DisplayBox): IntArray {
            var maxX = box.minX
            var maxZ = box.minZ
            var maxY = box.minY + box.height - 1
            when (box.facing) {
                DisplayFacing.NORTH, DisplayFacing.SOUTH -> { maxX += box.width - 1; maxZ += box.depth - 1 }
                DisplayFacing.EAST, DisplayFacing.WEST -> { maxZ += box.width - 1; maxX += box.depth - 1 }
                DisplayFacing.UP, DisplayFacing.DOWN -> {
                    maxX += box.width - 1
                    maxZ += box.height - 1
                    maxY = box.minY + box.depth - 1
                }
            }
            return intArrayOf(maxX, maxY, maxZ)
        }

        fun isInBounds(x: Int, y: Int, z: Int, box: DisplayBox): Boolean {
            val (maxX, maxY, maxZ) = bounds(box)
            return x in box.minX..maxX && y in box.minY..maxY && z in box.minZ..maxZ
        }

        fun isInBounds(x: Double, y: Double, z: Double, box: DisplayBox): Boolean {
            val (maxX, maxY, maxZ) = bounds(box)
            return x >= box.minX && x <= maxX + 1 && y >= box.minY && y <= maxY + 1 && z >= box.minZ && z <= maxZ + 1
        }

        fun distanceTo(x: Int, y: Int, z: Int, box: DisplayBox): Double {
            val (maxX, maxY, maxZ) = bounds(box)
            val dx = (x - min(max(x, box.minX), maxX)).toLong()
            val dy = (y - min(max(y, box.minY), maxY)).toLong()
            val dz = (z - min(max(z, box.minZ), maxZ)).toLong()
            return sqrt((dx * dx + dy * dy + dz * dz).toDouble())
        }

        fun distanceTo(x: Double, y: Double, z: Double, box: DisplayBox): Double {
            val (maxX, maxY, maxZ) = bounds(box)
            val dx = x - min(max(x, box.minX.toDouble()), maxX + 1.0)
            val dy = y - min(max(y, box.minY.toDouble()), maxY + 1.0)
            val dz = z - min(max(z, box.minZ.toDouble()), maxZ + 1.0)
            return sqrt(dx * dx + dy * dy + dz * dz)
        }

        fun boundingSphere(box: DisplayBox): DoubleArray {
            val (maxX, maxY, maxZ) = bounds(box)
            val sx = (maxX + 1 - box.minX).toDouble()
            val sy = (maxY + 1 - box.minY).toDouble()
            val sz = (maxZ + 1 - box.minZ).toDouble()
            return doubleArrayOf(
                box.minX + sx * 0.5, box.minY + sy * 0.5, box.minZ + sz * 0.5, 0.5 * sqrt(sx * sx + sy * sy + sz * sz),
            )
        }
    }
}
