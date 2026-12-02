package com.dreamdisplays.platform.client.managers

import com.dreamdisplays.platform.client.core.ClientServices

import com.dreamdisplays.core.services.keys.PlatformServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.source.youtube.cache.FormatDiskCache
import com.dreamdisplays.media.source.youtube.YtDlp
import com.dreamdisplays.platform.client.Config
import com.dreamdisplays.platform.client.Focuser
import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.core.ClientApplication
import com.dreamdisplays.platform.client.core.DefaultClientApplication
import com.dreamdisplays.platform.client.core.DefaultClientContext
import com.dreamdisplays.platform.client.core.DreamServices
import com.dreamdisplays.platform.client.core.modules.*
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.storage.ClientSettingsStore
import com.dreamdisplays.platform.client.storage.CustomVideoStore
import com.dreamdisplays.platform.client.storage.WatchedVideoStore
import kotlinx.coroutines.*
import org.slf4j.LoggerFactory
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

/**
 * Handles client bootstrapping and background maintenance coroutines.
 */
object ClientStartupManager {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** The client configuration, loaded from the mod's config directory. */
    val config: Config = Config(File("./config/${Initializer.MOD_ID}"))

    private val qualityRefreshInterval = 2500.milliseconds
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val defaultModules: List<DreamDisplaysModule> = [
        CoreDisplayModule,
        CorePlaybackModule,
        ClientAudioModule,
        MediaResolverModule,
        ClientOverlayModule,
        ClientInputModule,
        ClientCapabilityModule,
    ]

    /** Loads config, wires services, hosts the application, prewarms backends, and launches maintenance loops. */
    fun start() {
        config.reload()
        ClientStateManager.displaysEnabled = config.displaysEnabled
        ClientSettingsStore.load()
        WatchedVideoStore.load()
        CustomVideoStore.load()

        val platform = DreamServices.registry.get(PlatformServices.PLATFORM)
        val application = DefaultClientApplication(DefaultClientContext(platform))
        DreamServices.registry.register(ClientServices.APPLICATION, application)
        defaultModules.forEach(application::registerModule)
        application.start()

        YtDlp.prewarmAsync()
        FFmpegBinary.prewarmAsync()
        NativeMedia.prewarmAsync()

        scope.launch {
            runCatching { FormatDiskCache.sweepExpired() }
                .onFailure { e -> logger.warn("Cache sweep failed.", e) }
        }
        Focuser().start()
        scope.launch {
            while (isActive) {
                runCatching { DisplayRegistry.getScreens().forEach(DisplayScreen::reloadQuality) }
                    .onFailure { e -> logger.warn("Quality refresh failed.", e) }
                delay(qualityRefreshInterval)
            }
        }
    }

    /** Cancels the background refresh / sweep coroutines. Safe to call multiple times. */
    fun stop() {
        scope.cancel()
    }
}
