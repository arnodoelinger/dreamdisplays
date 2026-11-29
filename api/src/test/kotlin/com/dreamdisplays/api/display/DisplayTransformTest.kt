package com.dreamdisplays.api.display

import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.geometry.Vector3
import com.dreamdisplays.api.display.placement.PlacementTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DisplayTransformTest {
    private val eps = 1e-9

    private fun assertVector(expected: Vector3, actual: Vector3, tolerance: Double = eps) {
        assertEquals(expected.x, actual.x, tolerance, "x of $actual")
        assertEquals(expected.y, actual.y, tolerance, "y of $actual")
        assertEquals(expected.z, actual.z, tolerance, "z of $actual")
    }

    private fun turnAboutY(radians: Double, pivot: Vector3 = Vector3.ZERO, position: Vector3 = pivot) =
        DisplayTransform(
            pivot.x, pivot.y, pivot.z, position.x, position.y, position.z,
            0.0, sin(radians / 2), 0.0, cos(radians / 2),
        )

    @Test
    fun `identity leaves every point where it is`() {
        val identity = DisplayTransform.IDENTITY
        assertTrue(identity.isIdentity)
        assertVector(Vector3(12.5, -3.0, 7.25), identity.toWorld(12.5, -3.0, 7.25))
        assertVector(Vector3(12.5, -3.0, 7.25), identity.toLocal(12.5, -3.0, 7.25))
        assertTrue(DisplayTransform(5.0, 6.0, 7.0, 5.0, 6.0, 7.0).isIdentity, "a pivot that stays put is no move")
    }

    @Test
    fun `translation moves points by its offset`() {
        val moved = DisplayTransform.translation(100.0, 5.0, -3.0)
        assertFalse(moved.isIdentity)
        assertVector(Vector3(110.0, 69.0, 17.0), moved.toWorld(10.0, 64.0, 20.0))
    }

    @Test
    fun `the pivot lands on the position and points keep their offset from it`() {
        val t = DisplayTransform(10.0, 64.0, 20.0, 100.0, 5.0, -3.0)
        assertVector(Vector3(100.0, 5.0, -3.0), t.toWorld(10.0, 64.0, 20.0))
        assertVector(Vector3(102.0, 6.0, -2.0), t.toWorld(12.0, 65.0, 21.0))
    }

    @Test
    fun `a quarter turn about y sends x to minus z`() {
        val t = turnAboutY(PI / 2)
        assertVector(Vector3(0.0, 0.0, -1.0), t.rotate(1.0, 0.0, 0.0))
        assertVector(Vector3(1.0, 0.0, 0.0), t.inverseRotate(0.0, 0.0, -1.0))
    }

    @Test
    fun `toLocal undoes toWorld for a rotated non uniformly scaled transform`() {
        val t = DisplayTransform(10.0, 64.0, 20.0, 100.0, 5.0, -3.0, 0.1, 0.7, -0.2, 0.6, 2.0, 0.5, -1.5)
        val world = t.toWorld(13.0, 66.0, 24.0)
        assertVector(Vector3(13.0, 66.0, 24.0), t.toLocal(world.x, world.y, world.z))
    }

    @Test
    fun `stays exact far from the world origin`() {
        val t = turnAboutY(PI / 3, Vector3(30_000_000.0, 100.0, -29_999_872.0), Vector3(12.0, 70.0, -8.0))
        val world = t.toWorld(30_000_003.5, 101.0, -29_999_870.0)
        assertTrue(world.distanceTo(Vector3(12.0, 70.0, -8.0)) < 10, "lands near the shown structure: $world")
        assertVector(Vector3(30_000_003.5, 101.0, -29_999_870.0), t.toLocal(world.x, world.y, world.z), 1e-6)
    }

    @Test
    fun `the rotation is normalised and a zero quaternion means no rotation`() {
        val doubled = DisplayTransform(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 2 * sin(PI / 4), 0.0, 2 * cos(PI / 4))
        val length = sqrt(
            doubled.rotationX * doubled.rotationX + doubled.rotationY * doubled.rotationY +
                doubled.rotationZ * doubled.rotationZ + doubled.rotationW * doubled.rotationW,
        )
        assertEquals(1.0, length, eps)
        assertVector(Vector3(0.0, 0.0, -1.0), doubled.rotate(1.0, 0.0, 0.0))
        assertTrue(DisplayTransform(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0).isIdentity)
    }

    @Test
    fun `bad values are refused`() {
        assertFailsWith<IllegalArgumentException> { DisplayTransform.IDENTITY.withScale(0.0) }
        assertFailsWith<IllegalArgumentException> { DisplayTransform.translation(Double.NaN, 0.0, 0.0) }
        assertFailsWith<IllegalArgumentException> { DisplayTransform.IDENTITY.withAxisAngle(0.0, 0.0, 0.0, 1.0) }
    }

    @Test
    fun `withAxisAngle builds the same rotation as the quaternion`() {
        val byAngle = DisplayTransform.IDENTITY.withAxisAngle(0.0, 3.0, 0.0, PI / 2)
        val expected = turnAboutY(PI / 2)
        assertEquals(expected.rotationX, byAngle.rotationX, eps)
        assertEquals(expected.rotationY, byAngle.rotationY, eps)
        assertEquals(expected.rotationZ, byAngle.rotationZ, eps)
        assertEquals(expected.rotationW, byAngle.rotationW, eps)
    }

    @Test
    fun `interpolate runs from this transform to the other along the shortest arc`() {
        val from = turnAboutY(0.0).withPosition(0.0, 0.0, 0.0)
        val to = turnAboutY(PI / 2).withPosition(10.0, 0.0, 0.0).withScale(3.0)
        assertEquals(from, from.interpolate(to, 0.0))
        assertVector(to.toWorld(1.0, 2.0, 3.0), from.interpolate(to, 1.0).toWorld(1.0, 2.0, 3.0))

        val half = from.interpolate(to, 0.5)
        assertVector(Vector3(5.0, 0.0, 0.0), half.toWorld(0.0, 0.0, 0.0))
        assertEquals(2.0, half.scaleX, eps)
        assertVector(Vector3(cos(PI / 4), 0.0, -sin(PI / 4)), half.rotate(1.0, 0.0, 0.0))

        val flipped = DisplayTransform(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, -to.rotationX, -to.rotationY, -to.rotationZ, -to.rotationW)
        assertVector(half.rotate(1.0, 0.0, 0.0), from.interpolate(flipped, 0.5).rotate(1.0, 0.0, 0.0))
    }

    @Test
    fun `equal transforms have equal hashes, also for minus zero`() {
        val a = DisplayTransform.translation(0.0, 1.0, 2.0)
        val b = DisplayTransform.translation(-0.0, 1.0, 2.0)
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Suppress("DEPRECATION")
    @Test
    fun `an old placement transform maps points exactly like its DisplayTransform`() {
        val q = turnAboutY(PI / 3)
        val old = PlacementTransform(10, 64, 20, 100.0, 5.0, -3.0, q.rotationX, q.rotationY, q.rotationZ, q.rotationW, 2.0, 1.0, 0.5)
        val new = old.toDisplayTransform()
        val oldWorld = old.toWorld(13.0, 66.0, 24.0)
        assertVector(Vector3(oldWorld.x, oldWorld.y, oldWorld.z), new.toWorld(13.0, 66.0, 24.0))
        val oldLocal = old.toLocal(1.0, 2.0, 3.0)
        assertVector(Vector3(oldLocal.x, oldLocal.y, oldLocal.z), new.toLocal(1.0, 2.0, 3.0))
    }
}
