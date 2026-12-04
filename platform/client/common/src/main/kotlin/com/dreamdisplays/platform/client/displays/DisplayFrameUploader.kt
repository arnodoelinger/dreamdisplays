package com.dreamdisplays.platform.client.displays

import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.platform.client.render.texture.DisplayTextureResource
import com.dreamdisplays.platform.client.render.texture.TextureSlot
import com.dreamdisplays.platform.client.compat.render.texture.TextureUploadCompat.handle
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import org.slf4j.LoggerFactory
import java.util.*

/**
 * Render-thread bridge that pushes the media player's decoded frames into
 * a display's GPU textures.
 */
internal class DisplayFrameUploader(private val uuid: UUID) {

    private var yuvRebuildRequested = false

    /**
     * Uploads the latest decoded frame(s) from [mp] into [tex], invoking [onRendered]
     * whenever a frame actually lands.
     *
     * Render thread only.
     */
    fun upload(mp: MediaPlayer, tex: DisplayTextureResource, onRendered: () -> Unit) {
        val mode = tex.current?.mode
        if (mode != null && !DisplayRenderTypes.stillDraws(mode)) {
            if (!yuvRebuildRequested) {
                yuvRebuildRequested = true
                mp.restartVideoPipeline()
            }
            return
        }
        yuvRebuildRequested = false

        runCatching {
            val live = tex.current
            if (live != null && upload(mp, live, incoming = false) && live.convert()) onRendered()

            // Quality switch: the new resolution warms up in a parallel channel. Feed its frames into
            // the staged texture; the instant the first one lands, promote channel and texture together
            // so the picture snaps to the new quality with no freeze and no blank.
            val staged = tex.pending
            val canPromote = staged != null && mp.hasIncomingVideo() && upload(mp, staged, incoming = true) && staged.convert()
            if (canPromote) {
                if (mp.promoteIncomingVideo()) {
                    tex.promotePending()
                    onRendered()
                    if (MediaPlayer.DEBUG) logger.debug(
                        "{} promoted quality handoff texture {} x {}.",
                        uuid,
                        tex.width,
                        tex.height
                    )
                } else {
                    if (MediaPlayer.DEBUG) logger.debug(
                        "{} discarded staged quality handoff after incoming abort.",
                        uuid
                    )
                    tex.discardPendingAsync()
                }
            }
        }.onFailure { e ->
            logger.warn("$uuid fitTexture failed: ${e.message ?: e::class.java.name}")
        }
    }

    private fun upload(mp: MediaPlayer, allocation: DisplayTextureResource.Allocation, incoming: Boolean): Boolean {
        val w = allocation.width
        val h = allocation.height
        if (!allocation.isYuv) {
            val texture = handle(allocation.rgba() ?: return false, w, h)
            return if (incoming) mp.updateIncomingFrame(texture, w, h) else mp.updateFrame(texture, w, h)
        }
        val cw = (w + 1) / 2
        val ch = (h + 1) / 2
        val y = handle(allocation[TextureSlot.Y], w, h)
        val u = handle(allocation[TextureSlot.U], cw, ch)
        val v = handle(allocation[TextureSlot.V], cw, ch)
        return if (incoming) mp.updateIncomingFramePlanar(y, u, v, w, h) else mp.updateFramePlanar(y, u, v, w, h)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(javaClass)
    }
}
