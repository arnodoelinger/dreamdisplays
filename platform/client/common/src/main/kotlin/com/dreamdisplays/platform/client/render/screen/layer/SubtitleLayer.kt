package com.dreamdisplays.platform.client.render.screen.layer

import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.render.screen.surface.DisplaySurface

/**
 * The current subtitle line, centered near the bottom of the picture
 * and kept at its own aspect ratio.
 */
internal object SubtitleLayer : ScreenLayer {
    private const val MAX_HEIGHT = 0.16f
    private const val MAX_WIDTH = 0.86f
    private const val MARGIN = 0.05f
    private const val WHITE = 0xFFFFFF

    override fun draw(screen: DisplayScreen, canvas: LayerCanvas) {
        val overlay = screen.subtitleOverlayTexture()
        overlay.update(if (screen.subtitlesEnabled) screen.currentSubtitleText else null)
        val type = overlay.renderType() ?: return
        val aspect = screen.height.toFloat() / screen.width.toFloat()
        var h = MAX_HEIGHT
        var w = h * aspect * overlay.aspectRatio
        if (w > MAX_WIDTH) {
            w = MAX_WIDTH
            h = w / aspect / overlay.aspectRatio
        }
        val u0 = 0.5f - w / 2f
        val u1 = 0.5f + w / 2f
        val v0 = 1f - (MARGIN + h)
        val v1 = 1f - MARGIN
        val pieces = canvas.surface.clipped(DisplaySurface.SLOT_SUBTITLE, u0, v0, u1, v1)
        canvas.emit(type, pieces, canvas.overlayLift, WHITE, u0 = u0, v0 = v0, u1 = u1, v1 = v1)
    }
}
