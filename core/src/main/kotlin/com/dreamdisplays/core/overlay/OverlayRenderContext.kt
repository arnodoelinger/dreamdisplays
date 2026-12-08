package com.dreamdisplays.core.overlay

/**
 * Context for rendering an overlay.
 */
interface OverlayRenderContext {
    val screenWidth: Int
    val screenHeight: Int
    val scaleFactor: Double
    val partialTick: Float
}
