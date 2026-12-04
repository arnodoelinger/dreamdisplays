package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.source.youtube.NewPipeResolver
import com.dreamdisplays.media.source.youtube.YtDlp
import com.dreamdisplays.media.source.youtube.cache.FormatDiskCache
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Warms media tools at startup and the resolver connection on join,
 * so the first video starts fast.
 */
object Prewarm : ClientSystem("prewarm", Stage.BACKGROUND) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStart() {
        YtDlp.prewarmAsync()
        FFmpegBinary.prewarmAsync()
        NativeMedia.prewarmAsync()
        scope.launch {
            runCatching { FormatDiskCache.sweepExpired() }
                .onFailure { e -> logger.warn("Cache sweep failed.", e) }
        }
    }

    override fun onWorldJoin(serverId: String) {
        NewPipeResolver.warmConnection()
    }

    override fun onStop() {
        scope.cancel()
    }
}
