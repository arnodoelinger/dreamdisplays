package com.dreamdisplays.core.display


import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.display.event.DisplayEvent
import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayState
import com.dreamdisplays.api.display.model.settings.DisplaySettings
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.watchparty.WatchPartySession
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Default implementation of [DisplaySystem].
 */
class DefaultDisplaySystem(
    private val commands: DisplayExecutor = DisplayExecutor.Noop,
) : DisplaySystem {
    private val displays = ConcurrentHashMap<DisplayId, DisplayInfo>()
    private val listeners = CopyOnWriteArrayList<(DisplayEvent) -> Unit>()

    override fun getDisplay(id: DisplayId): DisplayInfo? = displays[id]

    override fun listDisplays(): List<DisplayInfo> = displays.values.sortedBy { it.id.uuid.toString() }

    override fun onDisplayEvent(listener: (DisplayEvent) -> Unit): AutoCloseable {
        listeners += listener
        return AutoCloseable { listeners -= listener }
    }

    override fun recordDisplay(display: DisplayInfo) {
        val previous = displays.put(display.id, display)
        if (previous == null) {
            publish(DisplayEvent.Created(display.id, display))
            return
        }

        publishChanges(previous, display)
    }

    override fun removeDisplay(id: DisplayId) {
        if (displays.remove(id) != null) {
            publish(DisplayEvent.Removed(id))
        }
    }

    override fun clearDisplays() {
        displays.keys.toList().forEach(::removeDisplay)
    }

    override fun publish(event: DisplayEvent) {
        listeners.forEach { it(event) }
    }

    override fun updateSettings(id: DisplayId, settings: DisplaySettings) {
        apply(commands.updateSettings(id, settings))
    }

    override fun setUrl(id: DisplayId, url: String?, lang: String?) {
        apply(commands.setUrl(id, url, lang))
    }

    override fun setAccess(id: DisplayId, access: DisplayAccess) {
        apply(commands.setAccess(id, access))
    }

    override fun delete(id: DisplayId) {
        if (commands.delete(id)) removeDisplay(id)
    }

    override fun report(id: DisplayId) {
        apply(commands.report(id))
    }

    override fun play(displayId: DisplayId) {
        apply(commands.play(displayId))
    }

    override fun pause(displayId: DisplayId) {
        apply(commands.pause(displayId))
    }

    override fun stop(displayId: DisplayId) {
        if (commands.stop(displayId)) removeDisplay(displayId)
    }

    override fun seek(displayId: DisplayId, positionMs: Long) {
        apply(commands.seek(displayId, positionMs))
    }

    override fun seekRelative(displayId: DisplayId, deltaMs: Long) {
        apply(commands.seekRelative(displayId, deltaMs))
    }

    override fun setVolume(displayId: DisplayId, volume: Float) {
        apply(commands.setVolume(displayId, volume))
    }

    override fun setQuality(displayId: DisplayId, quality: VideoQuality) {
        apply(commands.setQuality(displayId, quality))
    }

    override fun setAudioTrack(displayId: DisplayId, trackUrl: String) {
        apply(commands.setAudioTrack(displayId, trackUrl))
    }

    override fun setSubtitleTrack(displayId: DisplayId, lang: String?) {
        apply(commands.setSubtitleTrack(displayId, lang))
    }

    override fun setBrightness(displayId: DisplayId, brightness: Float) {
        apply(commands.setBrightness(displayId, brightness))
    }

    override fun mute(displayId: DisplayId, muted: Boolean) {
        apply(commands.mute(displayId, muted))
    }

    override fun getState(displayId: DisplayId): DisplayState =
        displays[displayId]?.state ?: DisplayState.OutOfRange

    override fun restart(displayId: DisplayId) {
        apply(commands.restart(displayId))
    }

    override fun getMode(displayId: DisplayId): PlaybackMode =
        displays[displayId]?.mode ?: PlaybackMode.LOCAL

    override fun setMode(displayId: DisplayId, mode: PlaybackMode) {
        apply(commands.setMode(displayId, mode))
    }

    override fun retry(displayId: DisplayId) {
        apply(commands.retry(displayId))
    }

    override fun start(displayId: DisplayId, url: String?): Boolean {
        val display = commands.startWatchParty(displayId, url) ?: return false
        recordDisplay(display)
        return true
    }

    override fun setReady(displayId: DisplayId, ready: Boolean) {
        apply(commands.setWatchPartyReady(displayId, ready))
    }

    override fun begin(displayId: DisplayId) {
        apply(commands.beginWatchParty(displayId))
    }

    override fun end(displayId: DisplayId) {
        apply(commands.endWatchParty(displayId))
    }

    override fun restartSession(displayId: DisplayId) {
        apply(commands.restartWatchParty(displayId))
    }

    override fun close(displayId: DisplayId) {
        apply(commands.closeWatchParty(displayId))
    }

    override fun getSession(displayId: DisplayId): WatchPartySession? =
        displays[displayId]?.watchParty

    private fun apply(display: DisplayInfo?) {
        if (display != null) recordDisplay(display)
    }

    private fun publishChanges(previous: DisplayInfo, current: DisplayInfo) {
        if (previous.settings != current.settings) {
            publish(DisplayEvent.SettingsChanged(current.id, previous.settings, current.settings))
        }
        if (previous.state != current.state) {
            publish(DisplayEvent.StateChanged(current.id, previous.state, current.state))
        }
        if (previous.url != current.url) {
            publish(DisplayEvent.UrlChanged(current.id, current.url))
        }
        val changedKeys = changedDataKeys(previous.customData, current.customData)
        if (changedKeys.isNotEmpty()) {
            publish(DisplayEvent.CustomDataChanged(current.id, changedKeys))
        }
    }

    private fun changedDataKeys(before: Map<String, ByteArray>, after: Map<String, ByteArray>): Set<String> {
        if (before.isEmpty() && after.isEmpty()) return emptySet()
        return (before.keys + after.keys).filterTo(HashSet()) { key ->
            val old = before[key]
            val new = after[key]
            old == null || new == null || !old.contentEquals(new)
        }
    }
}
