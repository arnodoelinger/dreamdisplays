package com.dreamdisplays.platform.client.compat.render.texture

//? if >=26.3 {
import com.dreamdisplays.platform.client.compat.render.GpuTexture
import com.dreamdisplays.platform.client.compat.render.GlTexture
//?}
import com.dreamdisplays.api.media.player.GpuTextureRef
import com.dreamdisplays.platform.client.render.backend.RenderBackendCompat
import com.dreamdisplays.platform.client.render.upload.AsyncTextureUploader
import com.dreamdisplays.platform.client.render.upload.UploadPixelFormat
import com.mojang.blaze3d.platform.NativeImage
//? if <26.4 {
import net.minecraft.client.renderer.texture.AbstractTexture
import net.minecraft.client.renderer.texture.DynamicTexture
//?}
import java.nio.ByteBuffer
import java.nio.ByteOrder
//? if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Minecraft
//? if <26.3 {
import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.blaze3d.textures.GpuTexture
//?}
//?}

/**
 * Frame uploads per version: straight to GL through [AsyncTextureUploader] where
 * the backend allows it, through the command encoder everywhere else.
 */
internal object TextureUploadCompat {
    /**
     * `true` when the window is in a state that accepts texture uploads.
     */
    fun canUpload(): Boolean =
        //? if >=1.21.11 {
        //? if >=26.3 {
        !Minecraft.getInstance().window.isIconified
        //?} else
        /*!Minecraft.getInstance().window.isMinimized*/
        //?} else
        /*true*/

    /**
     * The handle the media player writes [texture] through; [width] and [height]
     * are its pixel size.
     */
    fun handle(texture: AbstractTexture, width: Int, height: Int): GpuTextureHandle =
        //? if >=1.21.11 {
        GpuTextureHandle(texture.getTexture())
        //?} else
        /*GpuTextureHandle(texture.getId(), width, height)*/

    /**
     * Uploads a [w] x [h] frame in [format] from [src] into [texture].
     */
    fun uploadDynamicTexture(
        texture: DynamicTexture, src: ByteBuffer, w: Int, h: Int, format: UploadPixelFormat,
        glUploader: () -> AsyncTextureUploader, rgbaScratch: ByteBuffer?, setRgbaScratch: (ByteBuffer) -> Unit,
    ) {
        //? if >=1.21.11 {
        upload(texture.getTexture(), src, w, h, format, glUploader, rgbaScratch, setRgbaScratch)
        //?} else
        /*glUploader().upload(texture.getId(), src, w, h, format)*/
    }

    /**
     * Uploads an interleaved frame from [src] into the texture behind [target].
     */
    fun uploadInterleaved(
        target: GpuTextureRef, src: ByteBuffer, format: UploadPixelFormat,
        glUploader: () -> AsyncTextureUploader, rgbaScratch: ByteBuffer?, setRgbaScratch: (ByteBuffer) -> Unit,
    ) {
        //? if >=1.21.11 {
        val texture = (target as GpuTextureHandle).texture
        upload(texture, src, texture.getWidth(0), texture.getHeight(0), format, glUploader, rgbaScratch, setRgbaScratch)
        //?} else
        /*val texture = target as GpuTextureHandle
        glUploader().upload(texture.textureId, src, texture.width, texture.height, format)*/
    }

    /**
     * Uploads a packed I420 frame from [src] into the three planes;
     * `false` when the version has no planar path.
     */
    fun uploadPlanar(y: GpuTextureRef, u: GpuTextureRef, v: GpuTextureRef, src: ByteBuffer, glUploader: () -> AsyncTextureUploader): Boolean {
        //? if >=1.21.11 {
        val planes = arrayOf((y as GpuTextureHandle).texture, (u as GpuTextureHandle).texture, (v as GpuTextureHandle).texture)
        if (planes.any { it.isClosed }) return true
        if (planes.all { it is GlTexture } && RenderBackendCompat.canUseDirectOpenGl()) {
            val (py, pu, pv) = planes.map { it as GlTexture }
            glUploader().uploadPlanar(
                py.glId(), py.getWidth(0), py.getHeight(0),
                pu.glId(), pu.getWidth(0), pu.getHeight(0),
                pv.glId(), pv.getWidth(0), pv.getHeight(0),
                src,
            )
            return true
        }
        var offset = src.position()
        for (plane in planes) {
            val w = plane.getWidth(0)
            val h = plane.getHeight(0)
            val view = src.duplicate()
            view.position(offset).limit(offset + w * h)
            writeToTexture(plane, view, w, h, UploadPixelFormat.R8.nativeImageFormat)
            offset += w * h
        }
        return true
        //?} else
        /*return false*/
    }

    //? if >=1.21.11 {
    private fun upload(
        texture: GpuTexture, src: ByteBuffer, w: Int, h: Int, format: UploadPixelFormat,
        glUploader: () -> AsyncTextureUploader, rgbaScratch: ByteBuffer?, setRgbaScratch: (ByteBuffer) -> Unit,
    ) {
        if (texture.isClosed) return
        if (texture is GlTexture && RenderBackendCompat.canUseDirectOpenGl()) {
            glUploader().upload(texture.glId(), src, texture.getWidth(0), texture.getHeight(0), format)
            return
        }
        if (format != UploadPixelFormat.RGB24) {
            writeToTexture(texture, src, w, h, format.nativeImageFormat)
            return
        }
        // The encoder has no RGB24 target, so the frame is widened to RGBA first.
        val size = w * h * 4
        val rgba = rgbaScratch?.takeIf { it.capacity() >= size }
            ?: ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder()).also(setRgbaScratch)
        if (!rgbToRgba(src, rgba, w, h)) return
        writeToTexture(texture, rgba, w, h, NativeImage.Format.RGBA)
    }

    private fun writeToTexture(texture: GpuTexture, pixels: ByteBuffer, w: Int, h: Int, format: NativeImage.Format) {
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        //? if >=26.2 {
        encoder.writeToTexture(texture, pixels, 0, 0, 0, 0, w, h)
        //?} else
        /*encoder.writeToTexture(texture, pixels, format, 0, 0, 0, 0, w, h)*/
    }

    private fun rgbToRgba(src: ByteBuffer, dst: ByteBuffer, w: Int, h: Int): Boolean {
        val size = w * h * 3
        if (size <= 0 || src.remaining() < size) return false
        val start = src.position()
        dst.clear()
        for (i in start until start + size step 3) {
            dst.put(src.get(i))
            dst.put(src.get(i + 1))
            dst.put(src.get(i + 2))
            dst.put(0xFF.toByte())
        }
        dst.flip()
        return true
    }
    //?}
}
