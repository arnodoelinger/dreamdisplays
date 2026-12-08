package com.dreamdisplays.core.playback

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayState
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.playback.model.PlaybackMode

/**
 * Default core implementation of [PlaybackService].
 */
class DefaultPlaybackService(
    private val playback: PlaybackPort,
) : PlaybackService {
    override fun play(displayId: DisplayId) = playback.play(displayId)
    override fun pause(displayId: DisplayId) = playback.pause(displayId)
    override fun stop(displayId: DisplayId) = playback.stop(displayId)
    override fun seek(displayId: DisplayId, positionMs: Long) = playback.seek(displayId, positionMs)
    override fun seekRelative(displayId: DisplayId, deltaMs: Long) = playback.seekRelative(displayId, deltaMs)
    override fun setVolume(displayId: DisplayId, volume: Float) = playback.setVolume(displayId, volume)
    override fun setQuality(displayId: DisplayId, quality: VideoQuality) = playback.setQuality(displayId, quality)
    override fun setAudioTrack(displayId: DisplayId, trackUrl: String) = playback.setAudioTrack(displayId, trackUrl)
    override fun setSubtitleTrack(displayId: DisplayId, lang: String?) = playback.setSubtitleTrack(displayId, lang)
    override fun setBrightness(displayId: DisplayId, brightness: Float) = playback.setBrightness(displayId, brightness)
    override fun mute(displayId: DisplayId, muted: Boolean) = playback.mute(displayId, muted)
    override fun getState(displayId: DisplayId): DisplayState = playback.getState(displayId)
    override fun restart(displayId: DisplayId) = playback.restart(displayId)
    override fun getMode(displayId: DisplayId): PlaybackMode = playback.getMode(displayId)
    override fun setMode(displayId: DisplayId, mode: PlaybackMode) = playback.setMode(displayId, mode)
    override fun retry(displayId: DisplayId) = playback.retry(displayId)
}
