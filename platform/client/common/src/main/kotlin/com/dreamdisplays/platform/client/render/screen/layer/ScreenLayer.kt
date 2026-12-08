package com.dreamdisplays.platform.client.render.screen.layer

import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.render.screen.QuadBatch
import com.dreamdisplays.platform.client.render.screen.ScreenPlacement
import com.dreamdisplays.platform.client.render.screen.surface.DisplaySurface
import com.dreamdisplays.shared.geometry.ConformQuad

/**
 * One layer of a screen (picture, placeholder, subtitles, ...).
 *
 * Layers draw in list order, each on top of the previous one;
 * a layer that does not apply right now draws nothing.
 */
internal interface ScreenLayer {
    /**
     * Adds this layer of [screen] to [canvas].
     */
    fun draw(screen: DisplayScreen, canvas: LayerCanvas)
}

/**
 * What a [ScreenLayer] draws onto: the screen's surface,
 * already placed for this frame.
 */
internal class LayerCanvas(private val batch: QuadBatch, private val placement: ScreenPlacement) {
    lateinit var surface: DisplaySurface; private set
    private var clearance = 0f

    val overlayLift: Float get() = surface.overlayLift

    /**
     * Points the canvas at [surface], [clearance] blocks off the screen's blocks.
     */
    fun set(surface: DisplaySurface, clearance: Float) {
        this.surface = surface
        this.clearance = clearance
    }

    /**
     * Draws [quads] with [type] and [rgb] color, lifted [lift] blocks
     * off the screen's blocks.
     */
    fun emit(
        type: RenderType, quads: List<ConformQuad>, lift: Float, rgb: Int,
        solid: Boolean = false, u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f,
    ) = placement.emit(batch, type, quads, clearance + lift, rgb, solid, u0, v0, u1, v1)
}

/**
 * `true` while [this] screen shows its video rather than the placeholder.
 */
internal val DisplayScreen.showsPicture: Boolean
    get() = isVideoStarted && hasTexture && renderType != null

/**
 * An opaque gray `0xRRGGBB` of brightness [v] (0..255).
 */
internal fun gray(v: Int): Int = (v shl 16) or (v shl 8) or v
