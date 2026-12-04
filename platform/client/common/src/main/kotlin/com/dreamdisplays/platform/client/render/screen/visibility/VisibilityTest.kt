package com.dreamdisplays.platform.client.render.screen.visibility

import net.minecraft.client.Camera
import net.minecraft.world.phys.Vec3

/**
 * A visibility test for a single frame.
 */
internal interface VisibilityTest {
    /**
     * Captures what the test needs for the frame seen from
     * [camera] at [cameraPos].
     */
    fun begin(camera: Camera, cameraPos: Vec3)

    /**
     * `false` only when the bounding [sphere] (center x / y / z, radius) surely cannot
     * be seen this frame.
     */
    fun isVisible(sphere: DoubleArray): Boolean
}
