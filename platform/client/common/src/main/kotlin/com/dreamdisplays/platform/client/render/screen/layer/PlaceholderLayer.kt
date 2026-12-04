package com.dreamdisplays.platform.client.render.screen.layer

import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.render.screen.surface.DisplaySurface
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import com.dreamdisplays.shared.geometry.clipToUvRect
import kotlin.math.sin

/**
 * Draws a placeholder for a display that has no picture yet, or is errored.
 */
internal object PlaceholderLayer : ScreenLayer {
    private const val TRACK_U0 = 0.06f
    private const val TRACK_U1 = 0.94f
    private const val TRACK_V0 = 1f - 0.075f
    private const val TRACK_V1 = 1f - 0.045f
    private const val ACCENT_WIDTH = 0.28f
    private const val ACCENT_PERIOD_NANOS = 1_300_000_000L
    private const val BREATHE_PERIOD_SECONDS = 2.0
    private const val ERROR_BACKDROP = 0x1C0606
    private const val ERROR_TRACK = 0x781E1E
    private const val TRACK = 0x161822
    private const val ACCENT = 0x286EFF

    override fun draw(screen: DisplayScreen, canvas: LayerCanvas) {
        if (screen.showsPicture) return
        val type = DisplayRenderTypes.solidColorType()
        val surface = canvas.surface
        val lift = canvas.overlayLift
        val backdrop = if (screen.errored) {
            ERROR_BACKDROP
        } else {
            val breathe = (sin(System.nanoTime() / 1e9 / BREATHE_PERIOD_SECONDS * 2.0 * Math.PI).toFloat() + 1f) * 0.5f
            gray((8 + breathe * 6f).toInt())
        }
        canvas.emit(type, surface.quads, 0f, backdrop, solid = true)

        val track = surface.clipped(DisplaySurface.SLOT_TRACK, TRACK_U0, TRACK_V0, TRACK_U1, TRACK_V1)
        canvas.emit(type, track, lift, if (screen.errored) ERROR_TRACK else TRACK, solid = true)
        if (screen.errored) return

        // An accent sweeping along the track, clipped at its ends so it grows in and shrinks out
        val phase = (System.nanoTime() % ACCENT_PERIOD_NANOS).toFloat() / ACCENT_PERIOD_NANOS
        val start = TRACK_U0 - ACCENT_WIDTH + (TRACK_U1 - TRACK_U0 + ACCENT_WIDTH) * phase
        val a0 = start.coerceIn(TRACK_U0, TRACK_U1)
        val a1 = (start + ACCENT_WIDTH).coerceIn(TRACK_U0, TRACK_U1)
        if (a1 <= a0) return
        val accent = track.flatMap { clipToUvRect(it, a0, TRACK_V0, a1, TRACK_V1) }
        canvas.emit(type, accent, lift * 2f, ACCENT, solid = true)
    }
}
