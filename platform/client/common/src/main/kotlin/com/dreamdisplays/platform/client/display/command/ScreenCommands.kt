package com.dreamdisplays.platform.client.display.command

import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.settings.DisplaySettings
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.display.DisplayExecutor
import com.dreamdisplays.core.protocol.common.packets.DisplayDelete
import com.dreamdisplays.core.protocol.common.packets.QueueAdd
import com.dreamdisplays.core.protocol.common.packets.ReportDisplay
import com.dreamdisplays.core.protocol.common.packets.SetLocked
import com.dreamdisplays.core.protocol.common.packets.SetLoop
import com.dreamdisplays.core.protocol.common.packets.SetPowered
import com.dreamdisplays.core.protocol.common.packets.SetAudioRange
import com.dreamdisplays.core.storage.DisplayStorage
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.display.command.DisplayCommand.*
import com.dreamdisplays.platform.client.display.mapping.toDisplay
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.Stores

/**
 * Client-side [DisplayExecutor].
 *
 * @return the updated snapshot, or `null` when the display is not loaded.
 */
class ScreenCommands : DisplayExecutor {
    override fun updateSettings(id: DisplayId, settings: DisplaySettings): DisplayInfo? = update(UPDATE_SETTINGS, id) { screen ->
        screen.volume = settings.volume
        screen.quality = settings.quality
        screen.brightness = settings.brightness
        screen.mute(settings.muted)
        screen.setPaused(settings.paused)
        val override = settings.urlOverride
        if (!override.isNullOrBlank()) {
            screen.playSuggestedVideo(override, settings.audioTrackName ?: screen.lang ?: "")
        }
    }

    override fun setUrl(id: DisplayId, url: String?, lang: String?): DisplayInfo? = update(SET_URL, id) { screen ->
        if (!url.isNullOrBlank()) screen.playSuggestedVideo(url, lang ?: screen.lang ?: "")
    }

    override fun setAccess(id: DisplayId, access: DisplayAccess): DisplayInfo? = update(SET_ACCESS, id) { screen ->
        screen.access = access
        screen.isLocked = access != DisplayAccess.EVERYONE
        // TODO: remove this in 2.0.0
        // locked is filled in as well so a pre-1.10 server still gets the closest thing it understands
        DreamDisplaysInit.sendPacket(SetLocked(id.uuid, access != DisplayAccess.EVERYONE, access.wire))
    }

    override fun setLoop(id: DisplayId, loop: Boolean): DisplayInfo? = update(SET_LOOP, id) { screen ->
        screen.loop = loop
        DreamDisplaysInit.sendPacket(SetLoop(id.uuid, loop))
    }

    override fun setPowered(id: DisplayId, powered: Boolean): DisplayInfo? = update(SET_POWERED, id) { screen ->
        screen.powered = powered
        DreamDisplaysInit.sendPacket(SetPowered(id.uuid, powered))
    }

    override fun setAudioRange(id: DisplayId, range: Int?): DisplayInfo? = update(SET_AUDIO_RANGE, id) { screen ->
        screen.audioRange = range
        DreamDisplaysInit.sendPacket(SetAudioRange(id.uuid, range ?: -1))
    }

    // No local field to update optimistically -- the queue itself isn't tracked client-side, so
    // this just fires the request and returns the display's unchanged current snapshot. The
    // server sends a chat confirmation (or refusal) back, same as `/display queue add`.
    override fun queueAdd(id: DisplayId, url: String, lang: String?): DisplayInfo? = update(QUEUE_ADD, id) { screen ->
        DreamDisplaysInit.sendPacket(QueueAdd(id.uuid, url, lang ?: screen.lang ?: ""))
    }

    override fun delete(id: DisplayId): Boolean = execute(DELETE, id) { screen ->
        DisplayStorage.removeDisplay(id.uuid)
        LiveDisplays.current.unregisterScreen(screen)
        DreamDisplaysInit.sendPacket(DisplayDelete(id.uuid))
    }

    override fun report(id: DisplayId): DisplayInfo? = update(REPORT, id) {
        DreamDisplaysInit.sendPacket(ReportDisplay(id.uuid))
    }

    override fun play(displayId: DisplayId): DisplayInfo? = update(PLAY, displayId) { it.setPaused(false) }

    override fun pause(displayId: DisplayId): DisplayInfo? = update(PAUSE, displayId) { it.setPaused(true) }

    override fun stop(displayId: DisplayId): Boolean = execute(STOP, displayId) {
        LiveDisplays.current.unregisterScreen(it)
    }

    override fun seek(displayId: DisplayId, positionMs: Long): DisplayInfo? =
        update(SEEK, displayId) { it.seekToMillis(positionMs) }

    override fun seekRelative(displayId: DisplayId, deltaMs: Long): DisplayInfo? =
        update(SEEK_RELATIVE, displayId) { it.seekVideoRelative(deltaMs / 1000.0) }

    override fun setVolume(displayId: DisplayId, volume: Float): DisplayInfo? =
        update(SET_VOLUME, displayId) { it.volume = volume }

    override fun setQuality(displayId: DisplayId, quality: VideoQuality): DisplayInfo? =
        update(SET_QUALITY, displayId) { it.setQualityByViewer(quality) }

    override fun setAudioTrack(displayId: DisplayId, trackUrl: String): DisplayInfo? = update(SET_AUDIO_TRACK, displayId) { screen ->
        screen.audioTrack = trackUrl
        val lang = screen.audioTrackList.firstOrNull { it.url == trackUrl }?.audioIdentity
        Stores.settings.setAudioTrackLang(displayId.uuid, lang)
    }

    override fun setSubtitleTrack(displayId: DisplayId, lang: String?): DisplayInfo? = update(SET_SUBTITLE_TRACK, displayId) {
        it.subtitleTrack = lang
        Stores.settings.setSubtitleTrackLang(displayId.uuid, lang)
    }

    override fun setBrightness(displayId: DisplayId, brightness: Float): DisplayInfo? =
        update(SET_BRIGHTNESS, displayId) { it.brightness = brightness }

    override fun mute(displayId: DisplayId, muted: Boolean): DisplayInfo? =
        update(MUTE, displayId) { it.mute(muted) }

    override fun restart(displayId: DisplayId): DisplayInfo? = update(RESTART, displayId) { screen ->
        val url = screen.videoUrl
        if (screen.canSeekHere && url != null) screen.loadVideo(url, screen.lang ?: "")
    }

    override fun setMode(displayId: DisplayId, mode: PlaybackMode): DisplayInfo? =
        update(SET_MODE, displayId) { it.requestMode(mode) }

    override fun retry(displayId: DisplayId): DisplayInfo? = update(RETRY, displayId) { it.retryVideo() }

    override fun startWatchParty(displayId: DisplayId, url: String?): DisplayInfo? {
        val screen = screen(displayId) ?: return null
        if (!screen.canStartWatchPartyHere) return null
        return update(START_WATCH_PARTY, displayId) { it.startWatchParty(url ?: it.videoUrl ?: "") }
    }

    override fun setWatchPartyReady(displayId: DisplayId, ready: Boolean): DisplayInfo? =
        update(SET_WATCH_PARTY_READY, displayId) { it.setWatchPartyReady(ready) }

    override fun beginWatchParty(displayId: DisplayId): DisplayInfo? =
        update(BEGIN_WATCH_PARTY, displayId) { it.beginWatchParty() }

    override fun endWatchParty(displayId: DisplayId): DisplayInfo? =
        update(END_WATCH_PARTY, displayId) { it.endWatchParty() }

    override fun restartWatchParty(displayId: DisplayId): DisplayInfo? =
        update(RESTART_WATCH_PARTY, displayId) { it.restartWatchParty() }

    override fun closeWatchParty(displayId: DisplayId): DisplayInfo? =
        update(CLOSE_WATCH_PARTY, displayId) { it.closeWatchParty() }

    private fun screen(id: DisplayId): DisplayScreen? = LiveDisplays.current.screens[id.uuid]

    // A vetoed command leaves the display as is, so callers still get its current snapshot
    private inline fun update(command: DisplayCommand, id: DisplayId, block: (DisplayScreen) -> Unit): DisplayInfo? {
        val screen = screen(id) ?: return null
        val handlers = DisplayCommandHandlers.current
        if (!handlers.allows(command, id)) return screen.toDisplay()
        block(screen)
        handlers.completed(command, id)
        return screen.toDisplay()
    }

    private inline fun execute(command: DisplayCommand, id: DisplayId, block: (DisplayScreen) -> Unit): Boolean {
        val screen = screen(id) ?: return false
        val handlers = DisplayCommandHandlers.current
        if (!handlers.allows(command, id)) return false
        block(screen)
        handlers.completed(command, id)
        return true
    }
}
