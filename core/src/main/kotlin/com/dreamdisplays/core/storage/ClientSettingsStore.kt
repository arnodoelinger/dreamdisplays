package com.dreamdisplays.core.storage

import com.dreamdisplays.api.display.model.settings.ClientDisplaySettings
import com.dreamdisplays.api.display.model.settings.ClientSettingsStorage
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.slf4j.LoggerFactory
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory cache and JSON persistence for per-display.
 */
class ClientSettingsStore(
    private val files: JsonFileStore,
    private val fileName: String,
    private val defaultQuality: () -> String,
) : ClientSettingsStorage {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val settingsSerializer = MapSerializer(String.serializer(), ClientDisplaySettings.serializer())
    private val settings = ConcurrentHashMap<UUID, ClientDisplaySettings>()

    override fun load() {
        val loaded: Map<String, ClientDisplaySettings> =
            files.readVersioned(files.file(fileName), settingsSerializer, SCHEMA_VERSION, logger) ?: return
        settings.clear()
        loaded.forEach { (key, value) ->
            runCatching { settings[UUID.fromString(key)] = value }
                .onFailure { logger.error("Invalid UUID in client display settings: $key.") }
        }
    }

    override fun save() {
        if (!files.ensureDir(logger)) return
        val toSave = settings.entries.associate { (k, v) -> k.toString() to v }
        files.writeVersioned(files.file(fileName), settingsSerializer, toSave, SCHEMA_VERSION, logger)
    }

    override fun getSettings(
        displayUuid: UUID,
        defaultVolume: Float,
    ): ClientDisplaySettings =
        settings.computeIfAbsent(displayUuid) {
            ClientDisplaySettings(
                volume = defaultVolume.coerceIn(0f, 1f),
                quality = defaultQuality(),
            )
        }

    override fun updateSettings(
        displayUuid: UUID,
        volume: Float,
        quality: VideoQuality,
        brightness: Float,
        muted: Boolean,
        paused: Boolean,
    ) {
        val s = getSettings(displayUuid)
        s.volume = volume
        s.quality = quality.serialize()
        s.brightness = brightness
        s.muted = muted
        s.paused = paused
        save()
    }

    override fun setUrlOverride(displayUuid: UUID, url: String?, lang: String?) {
        val s = getSettings(displayUuid)
        s.urlOverride = url
        s.langOverride = lang
        save()
    }

    override fun setAudioTrackLang(displayUuid: UUID, lang: String?) {
        val s = getSettings(displayUuid)
        s.audioTrackLang = lang
        save()
    }

    override fun setSubtitleTrackLang(displayUuid: UUID, lang: String?) {
        val s = getSettings(displayUuid)
        s.subtitleTrackLang = lang
        s.subtitlesEnabled = lang != null
        save()
    }

    override fun setSavedTimeNanos(displayUuid: UUID, nanos: Long) {
        val s = getSettings(displayUuid)
        s.savedTimeNanos = nanos
        save()
    }

    override fun setPipOpen(displayUuid: UUID, open: Boolean) {
        val s = getSettings(displayUuid)
        s.pipOpen = open
        save()
    }

    override fun setAcousticsEnabled(displayUuid: UUID, enabled: Boolean) {
        val s = getSettings(displayUuid)
        s.acousticsEnabled = enabled
        save()
    }

    override fun remove(displayUuid: UUID): Boolean {
        val removed = settings.remove(displayUuid) != null
        if (removed) save()
        return removed
    }

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
