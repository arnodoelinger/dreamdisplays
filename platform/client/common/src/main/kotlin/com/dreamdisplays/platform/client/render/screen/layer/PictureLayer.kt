package com.dreamdisplays.platform.client.render.screen.layer

import com.dreamdisplays.platform.client.display.screen.DisplayScreen

/**
 * The video frame, faded in on first appearance; YUV frames also carry the screen's brightness.
 */
internal object PictureLayer : ScreenLayer {
    override fun draw(screen: DisplayScreen, canvas: LayerCanvas) {
        if (!screen.showsPicture) return
        val type = screen.renderType ?: return
        val base = if (screen.isYuvTexture) screen.brightness.coerceIn(0f, 1f) * 255f else 255f
        val c = (base * screen.appearProgress()).toInt().coerceIn(0, 255)
        canvas.emit(type, canvas.surface.quads, 0f, gray(c))
    }
}
