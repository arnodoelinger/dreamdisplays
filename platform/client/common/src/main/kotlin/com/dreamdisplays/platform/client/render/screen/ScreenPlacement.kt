package com.dreamdisplays.platform.client.render.screen

import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.shared.geometry.ConformQuad
import com.dreamdisplays.shared.geometry.ConformVertex
import net.minecraft.world.phys.Vec3
import org.joml.Matrix3f
import org.joml.Quaternionf

/**
 * Where one screen sits this frame: its anchor relative to the camera and,
 * for a moved display, the rotation and scale of its transform.
 *
 * Turns surface quads into camera-relative vertices.
 */
internal class ScreenPlacement {
    private var ox = 0f
    private var oy = 0f
    private var oz = 0f
    private val basis = Matrix3f()
    private val rotation = Quaternionf()

    /**
     * Places [screen] for a camera at [camera], moved by [transform] when it has one.
     */
    fun set(screen: DisplayScreen, transform: DisplayTransform?, camera: Vec3) {
        if (transform == null) {
            val pos = screen.pos
            ox = (pos.x - camera.x).toFloat()
            oy = (pos.y - camera.y).toFloat()
            oz = (pos.z - camera.z).toFloat()
            basis.identity()
            return
        }
        val box = screen.box
        val origin = transform.toWorld(box.minX.toDouble(), box.minY.toDouble(), box.minZ.toDouble())
        ox = (origin.x - camera.x).toFloat()
        oy = (origin.y - camera.y).toFloat()
        oz = (origin.z - camera.z).toFloat()
        rotation.set(
            transform.rotationX.toFloat(), transform.rotationY.toFloat(),
            transform.rotationZ.toFloat(), transform.rotationW.toFloat(),
        )
        basis.rotation(rotation).scale(transform.scaleX.toFloat(), transform.scaleY.toFloat(), transform.scaleZ.toFloat())
    }

    /**
     * Adds [quads] to [batch] as [type], lifted [lift] blocks along each corner's
     * lift direction and tinted [rgb].
     */
    fun emit(
        batch: QuadBatch, type: RenderType, quads: List<ConformQuad>, lift: Float, rgb: Int,
        solid: Boolean = false, u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f,
    ) {
        val su = 1f / (u1 - u0)
        val sv = 1f / (v1 - v0)
        for ((v01, v11, v2, v3) in quads) {
            put(batch, type, v01, lift, rgb, solid, u0, v0, su, sv)
            put(batch, type, v11, lift, rgb, solid, u0, v0, su, sv)
            put(batch, type, v2, lift, rgb, solid, u0, v0, su, sv)
            put(batch, type, v3, lift, rgb, solid, u0, v0, su, sv)
        }
    }

    private fun put(
        batch: QuadBatch, type: RenderType, c: ConformVertex, lift: Float, rgb: Int,
        solid: Boolean, u0: Float, v0: Float, su: Float, sv: Float,
    ) {
        val x = c.x + c.ox * lift
        val y = c.y + c.oy * lift
        val z = c.z + c.oz * lift
        val m = basis
        batch.vertex(
            type,
            ox + m.m00() * x + m.m10() * y + m.m20() * z,
            oy + m.m01() * x + m.m11() * y + m.m21() * z,
            oz + m.m02() * x + m.m12() * y + m.m22() * z,
            if (solid) 0f else (c.u - u0) * su,
            if (solid) 0f else (c.v - v0) * sv,
            rgb,
        )
    }
}
