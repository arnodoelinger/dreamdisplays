package com.dreamdisplays.platform.client.render.screen.visibility

import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import net.minecraft.client.Camera
import net.minecraft.world.phys.Vec3

/**
 * A visibility test for a single frame.
 */
internal interface VisibilityTest {
    /**
     * Captures the camera's position and view direction for this frame.
     *
     * Must be called before [isVisible].
     */
    fun begin(camera: Camera, cameraPos: Vec3)

    /**
     * Checks whether [screen] is visible from the camera captured in [begin].
     */
    fun isVisible(screen: DisplayScreen, sphere: DoubleArray, transformed: Boolean): Boolean
}
