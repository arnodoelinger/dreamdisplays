package com.dreamdisplays.platform.client.render.screen.surface

import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.shared.geometry.ConformQuad
import com.dreamdisplays.shared.geometry.ConformVertex

/**
 * A flat screen: one quad covering the face of its block rectangle,
 * the picture turned in quarter steps.
 */
internal class FlatSurface : DisplaySurface {
    private val clips = ClipCache()
    private var key = -1L

    override var quads: List<ConformQuad> = []; private set

    override val overlayLift: Float get() = OVERLAY_LIFT

    override fun clipped(slot: ClipSlot, u0: Float, v0: Float, u1: Float, v1: Float): List<ConformQuad> =
        clips.clip(quads, slot, u0, v0, u1, v1)

    /** Rebuilds the quad when the facing, rotation or size of [screen] changed. */
    fun update(screen: DisplayScreen): FlatSurface {
        val turns = Math.floorMod(screen.rotation.quarterTurns, 4)
        val k = ((screen.facing.ordinal * 4L + turns) shl 40) or (screen.width.toLong() shl 20) or screen.height.toLong()
        if (k != key) {
            quads = [quad(screen.facing, screen.width.toFloat(), screen.height.toFloat(), turns)]
            key = k
        }
        return this
    }

    private companion object {
        val CORNER_X = floatArrayOf(0f, 1f, 1f, 0f)
        val CORNER_Y = floatArrayOf(0f, 0f, 1f, 1f)
        val CORNER_U = floatArrayOf(0f, 1f, 1f, 0f)
        val CORNER_V = floatArrayOf(1f, 1f, 0f, 0f)

        const val OVERLAY_LIFT = 0.01f

        /**
         * A quad for a flat screen of [w] x [h] blocks, facing [facing] and
         * rotated [turns] quarter turns.
         *
         * The quad is in block space relative to the screen's anchor.
         */
        fun quad(facing: DisplayFacing, w: Float, h: Float, turns: Int): ConformQuad {
            val c: FloatArray
            val ax: FloatArray
            val ay: FloatArray
            val n: FloatArray
            when (facing) {
                DisplayFacing.NORTH -> { c = f(w, 0f, 0f); ax = f(-w, 0f, 0f); ay = f(0f, h, 0f); n = f(0f, 0f, -1f) }
                DisplayFacing.SOUTH -> { c = f(0f, 0f, 1f); ax = f(w, 0f, 0f); ay = f(0f, h, 0f); n = f(0f, 0f, 1f) }
                DisplayFacing.EAST -> { c = f(1f, 0f, w); ax = f(0f, 0f, -w); ay = f(0f, h, 0f); n = f(1f, 0f, 0f) }
                DisplayFacing.WEST -> { c = f(0f, 0f, 0f); ax = f(0f, 0f, w); ay = f(0f, h, 0f); n = f(-1f, 0f, 0f) }
                DisplayFacing.UP -> { c = f(0f, 1f, h); ax = f(w, 0f, 0f); ay = f(0f, 0f, -h); n = f(0f, 1f, 0f) }
                DisplayFacing.DOWN -> { c = f(0f, 0f, 0f); ax = f(w, 0f, 0f); ay = f(0f, 0f, h); n = f(0f, -1f, 0f) }
            }
            fun corner(k: Int): ConformVertex {
                val x = CORNER_X[k]
                val y = CORNER_Y[k]
                val t = (k + turns) % 4
                return ConformVertex(
                    c[0] + ax[0] * x + ay[0] * y, c[1] + ax[1] * x + ay[1] * y, c[2] + ax[2] * x + ay[2] * y,
                    CORNER_U[t], CORNER_V[t], n[0], n[1], n[2],
                )
            }
            return ConformQuad(corner(0), corner(1), corner(2), corner(3), n[0], n[1], n[2])
        }

        /**
         * A float array of three elements.
         */
        fun f(x: Float, y: Float, z: Float) = floatArrayOf(x, y, z)
    }
}
