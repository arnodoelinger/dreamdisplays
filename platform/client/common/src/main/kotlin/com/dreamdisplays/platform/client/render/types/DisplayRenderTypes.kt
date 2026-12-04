package com.dreamdisplays.platform.client.render.types

import com.dreamdisplays.media.player.nativebridge.NativeMedia
import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.compat.render.pipeline.DisplayPipelines
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.compat.render.texture.newDynamicTexture
import com.dreamdisplays.platform.client.compat.render.texture.setPixelAbgr
import com.dreamdisplays.platform.client.render.backend.ShaderPackCompat
import com.dreamdisplays.platform.client.utils.identifier
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft

/**
 * A collection of display render types that the game can use to draw display pipelines.
 */
object DisplayRenderTypes {
    val active: Boolean get() = DisplayPipelines.yuvAvailable && NativeMedia.isAvailable && !ShaderPackCompat.isShaderPackActive

    @Volatile
    private var solid: RenderType? = null

    /** An unlit render type named [name] sampling texture [id]. */
    fun unlit(name: String, id: Identifier): RenderType = DisplaySolidPhase.mark(DisplayPipelines.unlit(name, id))

    /** The GPU-YUV render type sampling the [y], [u] and [v] plane textures. */
    fun yuv(y: Identifier, u: Identifier, v: Identifier): RenderType = DisplaySolidPhase.mark(DisplayPipelines.yuv(y, u, v))

    /**
     * The unlit render type sampling a 1 x 1 white texture, used to draw the dark box
     * behind subtitles.
     *
     * Render thread only.
     */
    fun solidColorType(): RenderType = solid ?: run {
        val image = NativeImage(NativeImage.Format.RGBA, 1, 1, false)
        image.setPixelAbgr(0, 0, -1)
        val texture = newDynamicTexture({ "dreamdisplays:white" }, image)
        texture.upload()
        val id = identifier(Initializer.MOD_ID, "screen-white")
        Minecraft.getInstance().textureManager.register(id, texture)
        unlit("dream-displays-fallback", id).also { solid = it }
    }
}
