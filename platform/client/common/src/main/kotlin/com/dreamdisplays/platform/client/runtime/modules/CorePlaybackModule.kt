package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.platform.client.runtime.ClientServices

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.core.playback.DefaultPlaybackService
import com.dreamdisplays.core.watchparty.DefaultWatchPartyService

/** Installs playback and watch-party services backed by the core display ports. */
object CorePlaybackModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:core_playback"

    override val dependencies: List<String> = [CoreDisplayModule.id]

    override fun install(context: ModuleContext) {
        val services = context.services
        val playbackService = DefaultPlaybackService(services.get(ClientServices.PLAYBACK_PORT))

        services.register(CoreServices.PLAYBACK, playbackService)
        services.register(CoreServices.WATCH_PARTY, DefaultWatchPartyService(services.get(ClientServices.WATCH_PARTY_PORT)))
    }
}
