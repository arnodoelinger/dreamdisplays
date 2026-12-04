package com.dreamdisplays.platform.client.render.texture

import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.render.upload.AsyncTextureUploader
import com.dreamdisplays.platform.client.render.upload.UploadPixelFormat
import com.dreamdisplays.platform.client.compat.render.texture.TextureUploadCompat
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.texture.DynamicTexture
//?} else
/*import net.minecraft.client.renderer.texture.DynamicTexture*/
import com.dreamdisplays.platform.client.render.upload.FrameDoubleBuffer
import java.nio.ByteBuffer
import java.util.*

/**
 * A small GPU texture that holds the latest decoded video frame for a given display,
 * used to draw the preview in the scrubber and the display screen itself.
 */
class PreviewFrameTexture(private val uuid: UUID) {
    private val frames = FrameDoubleBuffer()

    @Volatile
    private var frameW = 0

    @Volatile
    private var frameH = 0

    @Volatile
    private var frameFormat = UploadPixelFormat.RGB24

    @Volatile
    private var frameVersion = 0L
    private var uploadedVersion = 0L
    private var registered: RegisteredTexture<DynamicTexture>? = null
    private var uploader: AsyncTextureUploader? = null
    private var rgbaUploadBuffer: ByteBuffer? = null

    val textureId: Identifier? get() = registered?.id
    var texW = 0; private set
    var texH = 0; private set

    /**
     * Stores a new decoded frame of [w] x [h] pixels in [format] for
     * the next [uploadFrame] call.
     */
    fun updateFrame(buf: ByteBuffer, w: Int, h: Int, format: UploadPixelFormat) {
        val size = w * h * format.bytesPerPixel
        if (size <= 0 || buf.remaining() < size) return
        frames.publish(buf, size)
        frameW = w
        frameH = h
        frameFormat = format
        frameVersion++
    }

    /**
     * Uploads the latest stored frame to the GPU texture, reallocating it when
     * the frame size changed.
     */
    fun uploadFrame() {
        val fw = frameW
        val fh = frameH
        val version = frameVersion
        if (version == uploadedVersion) return
        val buf = frames.front
        val format = frameFormat
        val size = fw * fh * format.bytesPerPixel
        if (fw <= 0 || fh <= 0 || buf.remaining() < size) return

        var current = registered
        if (current == null || texW != fw || texH != fh) {
            current?.release()
            current = RegisteredTexture.dynamic("preview/$uuid-${UUID.randomUUID()}", NativeImage(NativeImage.Format.RGBA, fw, fh, false))
            registered = current
            texW = fw
            texH = fh
        }

        TextureUploadCompat.uploadDynamicTexture(
            texture = current.texture,
            src = buf,
            w = fw,
            h = fh,
            format = format,
            glUploader = { uploader ?: AsyncTextureUploader(stateCache = true).also { uploader = it } },
            rgbaScratch = rgbaUploadBuffer,
            setRgbaScratch = { rgbaUploadBuffer = it },
        )
        uploadedVersion = version
    }

    /**
     * Releases the GPU texture / uploader immediately.
     *
     * Render thread only.
     */
    fun close() {
        uploader?.close()
        uploader = null
        registered?.release()
        registered = null
    }

    /**
     * Releases the GPU texture asynchronously on the render thread;
     * safe to call from teardown paths that don't run on it.
     */
    fun closeAsync() {
        Minecraft.getInstance().execute { close() }
    }
}
