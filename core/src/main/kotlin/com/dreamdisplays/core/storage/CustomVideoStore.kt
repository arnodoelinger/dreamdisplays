@file:OptIn(Experimental::class)

package com.dreamdisplays.core.storage

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.search.MediaSearchResult
import com.dreamdisplays.api.media.source.CustomMediaUrls
import com.dreamdisplays.api.media.source.CustomVideoRecord
import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.builtins.ListSerializer
import org.slf4j.LoggerFactory

/**
 * The player's own list of custom links, most recent first.
 *
 * Pasted links persist across sessions.
 */
class CustomVideoStore(
    private val files: JsonFileStore,
    private val fileName: String,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val entriesSerializer = ListSerializer(CustomVideoRecord.serializer())
    private val entries = ArrayList<CustomVideoRecord>()

    /**
     * Loads the remembered links from disk into memory,
     * replacing any current state.
     */
    fun load() {
        val loaded = files.readVersioned(files.file(fileName), entriesSerializer, SCHEMA_VERSION, logger)
            ?: return
        entries.clear()
        entries.addAll(loaded.sortedByDescending { it.lastUsedAtMs }.take(MAX_ENTRIES))
    }

    /**
     * The remembered links, most recently used first.
     */
    fun all(): List<CustomVideoRecord> = entries.toList()

    /**
     * `true` when nothing has been remembered yet, so the UI can show an
     * explanatory empty state.
     */
    fun isEmpty(): Boolean = entries.isEmpty()

    /**
     * Remembers [url] with an optional [title], moving it to the front
     * of the list.
     */
    fun remember(url: String, title: String? = null) {
        val normalized = CustomMediaUrls.normalize(url) ?: return
        val existing = entries.firstOrNull { it.url == normalized }
        entries.remove(existing)
        entries.add(
            0,
            CustomVideoRecord(
                url = normalized,
                title = title?.takeIf { it.isNotBlank() } ?: existing?.title ?: CustomMediaUrls.displayName(normalized),
                lastUsedAtMs = System.currentTimeMillis(),
            ),
        )
        while (entries.size > MAX_ENTRIES) entries.removeAt(entries.lastIndex)
        save()
    }

    /**
     * Forgets [url]; no-op when it was never remembered.
     */
    fun forget(url: String) {
        val normalized = CustomMediaUrls.normalize(url) ?: url
        if (entries.removeAll { it.url == normalized }) save()
    }

    /**
     * Forgets every remembered link.
     */
    fun clear() {
        if (entries.isEmpty()) return
        entries.clear()
        save()
    }

    /**
     * The remembered links as suggestion cards, ready for the panel to render.
     */
    fun asResults(): List<MediaSearchResult> = entries.map { entry ->
        MediaSearchResult(
            id = entry.url,
            title = entry.title,
            uploader = CustomMediaUrls.hostOf(entry.url),
            durationSec = null,
            viewCount = null,
            watchUrlOverride = entry.url,
            isCustom = true,
        )
    }

    private fun save() {
        if (!files.ensureDir(logger)) return
        files.writeVersioned(files.file(fileName), entriesSerializer, entries.toList(), SCHEMA_VERSION, logger)
    }

    private companion object {
        const val SCHEMA_VERSION = 1
        const val MAX_ENTRIES = 100
    }
}
