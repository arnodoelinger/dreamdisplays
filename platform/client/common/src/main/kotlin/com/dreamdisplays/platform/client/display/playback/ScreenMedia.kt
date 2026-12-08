@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.source.MediaSource
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.protocol.common.packets.ReportDuration
import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.platform.MinecraftPlaybackEnvironment
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.platform.client.lifecycle.scope.ClientScopes
import com.dreamdisplays.platform.client.lifecycle.scope.MainThread
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Owns the media / player lifecycle for a single [DisplayScreen].
 */
internal class ScreenMedia(private val screen: DisplayScreen) {
    private val generation = atomic(0L)

    @Volatile
    private var loadScope: CoroutineScope? = null

    @Volatile
    var player: MediaPlayer? = null; private set

    var videoStarted: Boolean = false; private set

    val generationNow: Long get() = generation.value

    /**
     * Loads a new video into the screen, tearing down any existing player and
     * invalidating any pending callbacks.
     */
    fun load(videoUrl: String, lang: String, preservePausedState: Boolean) {
        if (videoUrl == "") return

        DreamServices.registry.getOrNull(CoreServices.RESOLVER_REGISTRY)?.prefetch(MediaSource.from(videoUrl))

        val expected = generation.incrementAndGet()
        loadScope?.cancel()
        val scope = ClientScopes.child("DD-Load-${screen.uuid}").also { loadScope = it }
        val oldPlayer = player
        player = null
        videoStarted = false
        screen.mediaError = null
        screen.timelineFollower.reset()
        oldPlayer?.stop()

        screen.onVideoSwapped(videoUrl, lang)
        LiveDisplays.current.recordScreen(screen)
        val shouldBePaused = preservePausedState && screen.paused
        val audioStage = DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.registerSource(screen.uuid)
        val newPlayer = MediaPlayer(
            videoUrl, lang, ScreenHost(screen), MinecraftPlaybackEnvironment,
            screen.takeReplayBootstrap(videoUrl), audioStage,
        )
        player = newPlayer
        screen.timelineFollower.onPlayerCreated()
        // Set the effective volume (incl. distance) now, before the bridge prelude (which starts at
        // construction) becomes audible. Otherwise, its first moment plays at the un-attenuated level.
        screen.primeNewPlayerVolume(newPlayer)
        screen.prepareTextureDimensions()

        screen.attachPopout(newPlayer)

        whenInitialized(expected) {
            start()
            if (shouldBePaused) {
                screen.paused = true
                player?.pause()
            }
            reportDurationIfNeeded()
        }

        scope.launch(MainThread) { screen.createTexture() }
    }

    /**
     * Applies volume, brightness, and paused state to the player,
     * then seeks to the saved position.
     */
    fun start() {
        val mp = player ?: return
        videoStarted = true
        (screen.videoUrl?.let(MediaSource::from) as? MediaSource.YouTube)?.let { Stores.watched.markWatched(it.videoId) }
        screen.applyEffectiveVolume()
        mp.setBrightness(screen.brightness)
        // The distance / size steps may have moved while the stream resolved;
        // a no-op when they didn't.
        screen.reloadQuality()
        if (screen.paused) mp.pause() else {
            mp.play()
            screen.paused = false
        }
        // A replay-bootstrap player already resumes at the saved position; restoreSavedTime()'s
        // corrective seek would cold-restart the session and destroy the seamless replay -> live bridge.
        if (!mp.isResumingFromReplay()) screen.restoreSavedTime()
        LiveDisplays.current.recordScreen(screen)
    }

    /**
     * Detaches the current player and invalidates pending callbacks,
     * returns it for final teardown.
     */
    fun shutdown(): MediaPlayer? {
        generation.incrementAndGet()
        loadScope?.cancel()
        loadScope = null
        videoStarted = false
        val current = player
        player = null
        return current
    }

    /**
     * Runs [action] once the current player is initialized; guards against stale generations.
     */
    fun whenInitialized(action: () -> Unit) = whenInitialized(generation.value, action)

    private fun whenInitialized(expectedGeneration: Long, action: () -> Unit) {
        val mp = player ?: return
        mp.whenInitialized {
            if (expectedGeneration != generation.value) return@whenInitialized
            if (mp !== player) return@whenInitialized
            if (screen.errored) return@whenInitialized
            action()
        }
    }

    private fun reportDurationIfNeeded() {
        val mode = screen.effectiveMode
        if (mode != PlaybackMode.SYNCED && mode != PlaybackMode.BROADCAST) return
        val durationNanos = screen.mediaPlayerDurationNanos
        if (durationNanos <= 0L) return // 0 for live streams and any not-yet-resolved case
        DreamDisplaysInit.sendPacket(ReportDuration(screen.uuid, durationNanos / 1_000_000L))
    }
}
