package com.dreamdisplays.platform.client.platform

import com.dreamdisplays.platform.client.runtime.ServiceKeys

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.api.media.player.*
import com.dreamdisplays.api.media.source.MediaResolverRegistry
import com.dreamdisplays.api.media.stream.StreamSelector
import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.media.source.direct.DirectStreamResolver
import com.dreamdisplays.media.source.platform.Platforms
import com.dreamdisplays.media.source.youtube.NewPipeResolver
import com.dreamdisplays.media.source.youtube.YtDlp
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import com.dreamdisplays.platform.client.render.upload.GpuFrameUploader
import net.minecraft.client.Minecraft

/**
 * Minecraft-client implementation of [PlaybackEnvironment].
 */
object MinecraftPlaybackEnvironment : PlaybackEnvironment {
    override val config: PlaybackConfig = object : PlaybackConfig {
        override val defaultDisplayVolume: Double get() = ClientState.current.config.defaultDisplayVolume

        override val useHwAccel: Boolean get() = ClientState.current.config.useHwAccel

        override val isPremium: Boolean get() = ClientState.current.isPremium

        override val gpuYuvActive: Boolean get() = DisplayRenderTypes.active
    }

    override val renderExecutor: RenderExecutor =
        RenderExecutor { task -> Minecraft.getInstance().execute(task) }

    override val uploaderFactory: FrameUploaderFactory = FrameUploaderFactory { GpuFrameUploader() as FrameUploader }

    override val cacheInvalidator: CacheInvalidator = CacheInvalidator { url ->
        NewPipeResolver.invalidate(url)
        YtDlp.invalidateCache(url)
        Platforms.invalidate(url)
        DirectStreamResolver.invalidate(url)
    }

    override fun resolverChain(): MediaResolverRegistry = DreamServices.registry.get(CoreServices.RESOLVER_REGISTRY)

    override fun streamSelector(): StreamSelector = DreamServices.registry.get(ServiceKeys.STREAM_SELECTOR)
}
