package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.platform.client.display.mode.DisplayMode
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.api.media.model.DreamMediaException
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.player.PlaybackHost
import com.dreamdisplays.api.playback.model.PlaybackMode
import java.util.*

/**
 * Adapts a Minecraft [DisplayScreen] to the platform-agnostic [PlaybackHost] the media
 * player drives.
 *
 * Keeps the player decoupled from the screen's full surface;
 * all calls delegate to [screen].
 */
class ScreenHost(private val screen: DisplayScreen) : PlaybackHost {
    override val uuid: UUID get() = screen.uuid

    override val quality: VideoQuality get() = screen.playbackQuality

    override val textureWidth: Int get() = screen.textureWidth

    override val textureHeight: Int get() = screen.textureHeight

    override val isPaused: Boolean get() = screen.isPaused

    override val effectiveMode: PlaybackMode get() = screen.effectiveMode

    override val shouldLoopOnEnd: Boolean
        get() = (screen.displayMode as? DisplayMode.Fullscreen)?.loop ?: screen.loop

    override var videoContentAspect: Double
        get() = screen.videoContentAspect
        set(value) {
            screen.videoContentAspect = value
        }

    override var mediaError: DreamMediaException?
        get() = screen.mediaError
        set(value) {
            screen.mediaError = value
        }

    override fun afterSeek() = screen.afterSeek()

    override fun beginQualityHandoff() = screen.beginQualityHandoff()

    override fun cancelQualityHandoff() = screen.cancelQualityHandoff()

    override fun reloadTexture() = screen.createTexture()

    override fun onPlaybackEnded(positionNanos: Long) = screen.onPlaybackEnded(positionNanos)
}
