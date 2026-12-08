package com.dreamdisplays.platform.client.render.screen.visibility

import com.dreamdisplays.platform.client.compat.render.view.cameraForward
import com.dreamdisplays.platform.client.compat.render.view.configuredFovDegrees
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.world.phys.Vec3
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The view cone of the camera.
 */
internal object FrustumTest : VisibilityTest {
    private var active = false
    private var camX = 0.0
    private var camY = 0.0
    private var camZ = 0.0
    private var fwdX = 0.0
    private var fwdY = 0.0
    private var fwdZ = 1.0
    private var sinHalf = 0.0
    private var cosHalf = 0.0

    private const val FOV_HEADROOM = 1.5
    private const val SPHERE_MARGIN = 1.0
    private const val MAX_FOV_DEGREES = 179.0

    override fun begin(camera: Camera, cameraPos: Vec3) {
        active = false
        val mc = Minecraft.getInstance()
        val windowW = mc.window.width
        val windowH = mc.window.height
        if (windowW <= 0 || windowH <= 0) return

        val forward = cameraForward(camera)
        val len = sqrt(forward.x * forward.x + forward.y * forward.y + forward.z * forward.z)
        if (len < 1e-6) return

        val fovDegrees = (configuredFovDegrees(mc) * FOV_HEADROOM).coerceAtMost(MAX_FOV_DEGREES)
        val tanV = tan(Math.toRadians(fovDegrees) / 2.0)
        val tanH = tanV * windowW / windowH
        val half = atan(sqrt(tanV * tanV + tanH * tanH))

        camX = cameraPos.x
        camY = cameraPos.y
        camZ = cameraPos.z
        fwdX = forward.x / len
        fwdY = forward.y / len
        fwdZ = forward.z / len
        sinHalf = sin(half)
        cosHalf = cos(half)
        active = true
    }

    override fun isVisible(screen: DisplayScreen, sphere: DoubleArray, transformed: Boolean): Boolean {
        if (!active) return true
        val dx = sphere[0] - camX
        val dy = sphere[1] - camY
        val dz = sphere[2] - camZ
        val radius = sphere[3] + SPHERE_MARGIN
        val distSq = dx * dx + dy * dy + dz * dz
        if (distSq <= radius * radius) return true
        val along = dx * fwdX + dy * fwdY + dz * fwdZ
        val across = sqrt((distSq - along * along).coerceAtLeast(0.0))
        return across * cosHalf - along * sinHalf <= radius
    }
}
