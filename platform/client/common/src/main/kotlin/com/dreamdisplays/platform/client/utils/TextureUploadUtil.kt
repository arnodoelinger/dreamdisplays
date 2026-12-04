package com.dreamdisplays.platform.client.utils

import com.dreamdisplays.platform.client.compat.render.texture.TextureUploadCompat
import com.dreamdisplays.platform.client.compat.render.texture.bindTexture2D
import com.dreamdisplays.platform.client.compat.render.texture.glTextureId
import com.dreamdisplays.platform.client.render.backend.RenderBackendCompat
import com.dreamdisplays.platform.client.render.upload.AsyncTextureUploader
import com.dreamdisplays.platform.client.render.upload.UploadPixelFormat
import net.minecraft.client.renderer.texture.DynamicTexture
import org.lwjgl.opengl.GL11
import java.nio.ByteBuffer

/**
 * Uploads raw video frames to Minecraft textures on `OpenGL` and backend-neutral renderers.
 */
object TextureUploadUtil {
    /**
     * Enables bilinear filtering on a texture (default is nearest-neighbor).
     */
    fun applyBilinearFilter(tex: DynamicTexture) {
        if (!RenderBackendCompat.canUseDirectOpenGl()) return
        val glId = tex.glTextureId() ?: return
        // Bind through the state cache
        bindTexture2D(stateCache = true, id = glId)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR)
        bindTexture2D(stateCache = true, id = 0)
    }

    /**
     * Uploads a decoded video frame from [src] into the given [texture].
     */
    fun uploadDynamicTexture(
        texture: DynamicTexture,
        src: ByteBuffer,
        w: Int,
        h: Int,
        format: UploadPixelFormat,
        glUploader: () -> AsyncTextureUploader,
        rgbaScratch: ByteBuffer?,
        setRgbaScratch: (ByteBuffer) -> Unit,
    ) = TextureUploadCompat.uploadDynamicTexture(
        texture = texture,
        src = src,
        w = w,
        h = h,
        format = format,
        glUploader = glUploader,
        rgbaScratch = rgbaScratch,
        setRgbaScratch = setRgbaScratch,
    )
}
