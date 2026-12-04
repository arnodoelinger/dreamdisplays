package com.dreamdisplays.platform.client.render.upload

import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.api.media.player.FrameUploader
import com.dreamdisplays.api.media.player.GpuTextureRef
import com.dreamdisplays.platform.client.compat.render.texture.TextureUploadCompat
import java.nio.ByteBuffer

/**
 * Uploads decoded video frames to GPU textures asynchronously, using a ring of PBOs.
 */
class GpuFrameUploader : FrameUploader {
    private var interleaved: AsyncTextureUploader? = null
    private var planar: AsyncTextureUploader? = null
    private var rgbaScratch: ByteBuffer? = null
    private val interleavedUploader = { interleaved ?: AsyncTextureUploader(stateCache = true).also { interleaved = it } }
    private val planarUploader = { planar ?: AsyncTextureUploader(stateCache = true).also { planar = it } }
    private val keepRgbaScratch: (ByteBuffer) -> Unit = { rgbaScratch = it }

    override fun canUpload(): Boolean = TextureUploadCompat.canUpload()

    override fun uploadInterleaved(target: GpuTextureRef, src: ByteBuffer, format: FramePixelFormat): Boolean {
        TextureUploadCompat.uploadInterleaved(target, src, format.toUploadFormat(), interleavedUploader, rgbaScratch, keepRgbaScratch)
        return true
    }

    override fun uploadPlanar(y: GpuTextureRef, u: GpuTextureRef, v: GpuTextureRef, src: ByteBuffer): Boolean =
        TextureUploadCompat.uploadPlanar(y, u, v, src, planarUploader)

    override fun cleanup() {
        interleaved?.cleanup()
        planar?.cleanup()
        interleaved = null
        planar = null
        rgbaScratch = null
    }
}
