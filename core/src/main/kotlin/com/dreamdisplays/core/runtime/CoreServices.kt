package com.dreamdisplays.core.runtime

import com.dreamdisplays.api.media.audio.AudioAcousticsService
import com.dreamdisplays.api.media.search.MediaSearchService
import com.dreamdisplays.api.media.source.MediaResolverRegistry
import com.dreamdisplays.api.platform.identity.Platform
import com.dreamdisplays.api.watchparty.WatchPartyService
import com.dreamdisplays.core.display.DisplayService
import com.dreamdisplays.core.display.StoredDisplayLookup
import com.dreamdisplays.core.playback.PlaybackService

/**
 * Keys for the services the core runtime binds.
 *
 * The IDs are fixed; do not rename them.
 */
object CoreServices {
    /**
     * The single acoustics engine instance for the client.
     */
    val ACOUSTICS: ServiceKey<AudioAcousticsService> =
        ServiceKey("dreamdisplays:audio_acoustics", AudioAcousticsService::class.java)

    /**
     * Ordered resolver chain for media sources.
     */
    val RESOLVER_REGISTRY: ServiceKey<MediaResolverRegistry> =
        ServiceKey("dreamdisplays:media_resolver_registry", MediaResolverRegistry::class.java)

    /**
     * Search and related-video lookup service.
     */
    val SEARCH: ServiceKey<MediaSearchService> =
        ServiceKey("dreamdisplays:media_search", MediaSearchService::class.java)

    /**
     * Platform identity service.
     */
    val PLATFORM: ServiceKey<Platform> =
        ServiceKey("dreamdisplays:platform", Platform::class.java)

    /**
     * Public display registry and command surface.
     */
    val DISPLAY: ServiceKey<DisplayService> =
        ServiceKey("dreamdisplays:display", DisplayService::class.java)

    /**
     * Displays as this side stores them, for transforms and world geometry.
     */
    val STORED_DISPLAYS: ServiceKey<StoredDisplayLookup> =
        ServiceKey("dreamdisplays:stored_displays", StoredDisplayLookup::class.java)

    /**
     * Public display playback command surface.
     */
    val PLAYBACK: ServiceKey<PlaybackService> =
        ServiceKey("dreamdisplays:playback", PlaybackService::class.java)

    /**
     * Public watch party session command surface.
     */
    val WATCH_PARTY: ServiceKey<WatchPartyService> =
        ServiceKey("dreamdisplays:watch_party", WatchPartyService::class.java)
}
