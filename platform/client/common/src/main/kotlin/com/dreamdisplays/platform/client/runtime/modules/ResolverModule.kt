package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.media.source.DefaultMediaResolverProvider
import com.dreamdisplays.media.source.DefaultMediaResolverRegistry
import com.dreamdisplays.media.source.DefaultStreamSelector
import com.dreamdisplays.media.source.YtDlpSearchService
import com.dreamdisplays.media.source.youtube.ResolverConfig
import com.dreamdisplays.platform.client.runtime.ClientState

/**
 * Installs the media resolver chain, search service, and stream selector.
 */
object ResolverModule : DreamDisplaysModule {
    override val id: String = "dreamdisplays:media_resolver"

    override fun install(context: ModuleContext) {
        ResolverConfig.provider = object : ResolverConfig.Provider {
            override val ytdlpProxy: String get() = ClientState.current.config.ytdlpProxy
            override val ytdlpCookieSource get() = ClientState.current.config.ytdlpCookieSource
            override val ytdlpJsRuntime: String get() = ClientState.current.config.ytdlpJsRuntime
        }

        val resolverChain = DefaultMediaResolverRegistry().apply {
            DefaultMediaResolverProvider.resolvers().forEach(::register)
        }

        val services = context.services
        services.register(CoreServices.RESOLVER_REGISTRY, resolverChain)
        services.register(CoreServices.SEARCH, YtDlpSearchService())
        services.register(ServiceKeys.STREAM_SELECTOR, DefaultStreamSelector())
    }
}
