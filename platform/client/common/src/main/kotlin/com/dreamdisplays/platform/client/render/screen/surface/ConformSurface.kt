package com.dreamdisplays.platform.client.render.screen.surface

import com.dreamdisplays.shared.geometry.ConformQuad

/**
 * A wrapped screen: the mesh hugging the faces of the blocks behind it.
 */
internal class ConformSurface : DisplaySurface {
    private val clips = ClipCache()

    override var quads: List<ConformQuad> = []; private set

    override val overlayLift: Float get() = OVERLAY_LIFT

    override fun clipped(slot: ClipSlot, u0: Float, v0: Float, u1: Float, v1: Float): List<ConformQuad> =
        clips.clip(quads, slot, u0, v0, u1, v1)

    /** Takes the latest [mesh] of the screen. */
    fun update(mesh: List<ConformQuad>): ConformSurface {
        quads = mesh
        return this
    }

    private companion object {
        // Overlays on a wrapped screen hug the blocks closely, so they barely lift
        const val OVERLAY_LIFT = 0.002f
    }
}
