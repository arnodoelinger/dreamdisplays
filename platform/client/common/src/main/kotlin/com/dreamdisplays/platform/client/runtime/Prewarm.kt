package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.source.youtube.NewPipeResolver
import com.dreamdisplays.media.source.youtube.YtDlp
import com.dreamdisplays.media.source.youtube.cache.FormatDiskCache
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import com.dreamdisplays.platform.client.lifecycle.scope.ClientScopes
import kotlinx.coroutines.launch

/**
 * Warms media tools at startup and the resolver connection on join,
 * so the first video starts fast.
 */
object Prewarm : ClientSystem("prewarm", Stage.BACKGROUND) {
    override fun onStart() {
        YtDlp.prewarmAsync()
        FFmpegBinary.prewarmAsync()
        NativeMedia.prewarmAsync()
        ClientScopes.client.launch {
            runCatching { FormatDiskCache.sweepExpired() }
                .onFailure { e -> logger.warn("Cache sweep failed.", e) }
        }
    }

    override fun onWorldJoin(serverId: String) {
        NewPipeResolver.warmConnection()
    }
}
