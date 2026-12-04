package com.dreamdisplays.platform.client.render.screen.surface

import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.shared.geometry.ConformQuad
import com.dreamdisplays.shared.geometry.ConformVertex

/**
 * A flat screen: one quad covering the face of its block rectangle,
 * the picture turned in quarter steps.
 */
internal class FlatSurface : DisplaySurface {
    private val clips = ClipCache()
    private var key = -1L

    private class Basis(val x: IntArray, val y: IntArray, val n: IntArray)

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
        val CORNER_X: FloatArray = [0f, 1f, 1f, 0f]
        val CORNER_Y: FloatArray = [0f, 0f, 1f, 1f]
        val CORNER_U: FloatArray = [0f, 1f, 1f, 0f]
        val CORNER_V: FloatArray = [1f, 1f, 0f, 0f]

        const val OVERLAY_LIFT = 0.01f

        val BASES: Map<DisplayFacing, Basis> = mapOf(
            DisplayFacing.NORTH to Basis([-1, 0, 0], [0, 1, 0], [0, 0, -1]),
            DisplayFacing.SOUTH to Basis([1, 0, 0], [0, 1, 0], [0, 0, 1]),
            DisplayFacing.EAST to Basis([0, 0, -1], [0, 1, 0], [1, 0, 0]),
            DisplayFacing.WEST to Basis([0, 0, 1], [0, 1, 0], [-1, 0, 0]),
            DisplayFacing.UP to Basis([1, 0, 0], [0, 0, -1], [0, 1, 0]),
            DisplayFacing.DOWN to Basis([1, 0, 0], [0, 0, 1], [0, -1, 0]),
        )

        /**
         * A quad for a flat screen of [w] x [h] blocks, facing [facing] and rotated [turns] quarter turns,
         * in block space relative to the screen's anchor.
         */
        fun quad(facing: DisplayFacing, w: Float, h: Float, turns: Int): ConformQuad {
            val b = BASES.getValue(facing)
            val origin = FloatArray(3) { i ->
                b.n[i].coerceAtLeast(0) - b.x[i].coerceAtMost(0) * w - b.y[i].coerceAtMost(0) * h
            }
            val n0 = b.n[0].toFloat()
            val n1 = b.n[1].toFloat()
            val n2 = b.n[2].toFloat()
            fun corner(k: Int): ConformVertex {
                val x = CORNER_X[k] * w
                val y = CORNER_Y[k] * h
                val t = (k + turns) % 4
                return ConformVertex(
                    origin[0] + b.x[0] * x + b.y[0] * y,
                    origin[1] + b.x[1] * x + b.y[1] * y,
                    origin[2] + b.x[2] * x + b.y[2] * y,
                    CORNER_U[t], CORNER_V[t], n0, n1, n2,
                )
            }
            return ConformQuad(corner(0), corner(1), corner(2), corner(3), n0, n1, n2)
        }
    }
}
