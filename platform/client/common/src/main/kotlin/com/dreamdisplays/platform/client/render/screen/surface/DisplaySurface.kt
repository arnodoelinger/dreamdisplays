package com.dreamdisplays.platform.client.render.screen.surface

import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.render.conform.ConformingWorldMesh
import com.dreamdisplays.shared.geometry.ConformQuad
import java.util.WeakHashMap

/**
 * The picture surface of one screen in block space relative to its anchor.
 *
 * Every layer is drawn as the whole surface or a slice of it.
 */
internal interface DisplaySurface {
    val quads: List<ConformQuad>
    val overlayLift: Float

    /**
     * [quads] cut to a video-UV rectangle, cached per [slot] until
     * the surface or the rectangle changes.
     */
    fun clipped(slot: Int, u0: Float, v0: Float, u1: Float, v1: Float): List<ConformQuad>

    companion object {
        private class Entry {
            var flat: FlatSurface? = null
            var conform: ConformSurface? = null
        }

        private val entries = WeakHashMap<DisplayScreen, Entry>()

        internal const val SLOTS = 2

        const val SLOT_SUBTITLE = 0
        const val SLOT_TRACK = 1

        fun of(screen: DisplayScreen): DisplaySurface {
            val entry = entries.getOrPut(screen) { Entry() }
            val mesh = if (screen.conforming) ConformingWorldMesh.quads(screen) else null
            if (mesh != null) return (entry.conform ?: ConformSurface().also { entry.conform = it }).update(mesh)
            return (entry.flat ?: FlatSurface().also { entry.flat = it }).update(screen)
        }
    }
}
