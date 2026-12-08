package com.dreamdisplays.platform.client.render.screen.surface

import com.dreamdisplays.shared.geometry.ConformQuad
import com.dreamdisplays.shared.geometry.clipToUvRect

/**
 * Remembers the last UV clip of a surface per slot, so a clip is
 * recomputed only when the surface quads or the rectangle change.
 */
internal class ClipCache {
    private val source = arrayOfNulls<List<ConformQuad>>(ClipSlot.entries.size)
    private val rect = Array(ClipSlot.entries.size) { FloatArray(4) }
    private val pieces = arrayOfNulls<List<ConformQuad>>(ClipSlot.entries.size)

    /**
     * [quads] cut to the rectangle ([u0], [v0])..([u1], [v1]),
     * cached in [clipSlot].
     */
    fun clip(quads: List<ConformQuad>, clipSlot: ClipSlot, u0: Float, v0: Float, u1: Float, v1: Float): List<ConformQuad> {
        val slot = clipSlot.ordinal
        val r = rect[slot]
        val hit = pieces[slot]
        if (hit != null && source[slot] === quads && r[0] == u0 && r[1] == v0 && r[2] == u1 && r[3] == v1) return hit
        val result = quads.flatMap { clipToUvRect(it, u0, v0, u1, v1) }
        source[slot] = quads
        r[0] = u0; r[1] = v0; r[2] = u1; r[3] = v1
        pieces[slot] = result
        return result
    }
}
