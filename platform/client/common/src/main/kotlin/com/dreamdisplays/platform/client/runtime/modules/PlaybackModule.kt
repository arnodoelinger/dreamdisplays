package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.core.playback.DefaultPlaybackService
import com.dreamdisplays.core.watchparty.DefaultWatchPartyService

/**
 * Installs playback and watch-party services backed by the core display ports.
 */
object PlaybackModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:core_playback"

    override val dependencies: List<String> = [DisplayModule.id]

    override fun install(context: ModuleContext) {
        val services = context.services
        val playbackService = DefaultPlaybackService(services.get(ServiceKeys.PLAYBACK_PORT))

        services.register(CoreServices.PLAYBACK, playbackService)
        services.register(CoreServices.WATCH_PARTY, DefaultWatchPartyService(services.get(ServiceKeys.WATCH_PARTY_PORT)))
    }
}
