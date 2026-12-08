//? if >=26.4 {
package com.dreamdisplays.platform.client.compat.render.texture

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.ExternalTextureProvider
import net.minecraft.client.renderer.texture.TextureHandle
import net.minecraft.client.renderer.texture.TextureProvider
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import java.nio.file.Path
import java.util.function.Supplier

/**
 * A texture that is owned by the mod and will be automatically released when no longer needed.
 *
 * This is used for textures that are registered with [registerOwnedTexture].
 */
abstract class AbstractTexture : TextureHandle, AutoCloseable {
    protected var gpuTexture: GpuTexture? = null
    protected var gpuTextureView: GpuTextureView? = null
    protected var gpuSampler: GpuSampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)

    /**
     * The backing GPU texture; throws once closed.
     */
    fun getTexture(): GpuTexture = checkNotNull(gpuTexture) { "Texture does not exist, can't get it before something initializes it." }

    override fun textureView(): GpuTextureView = checkNotNull(gpuTextureView) { "Texture view does not exist." }

    override fun sampler(): GpuSampler = gpuSampler

    override fun close() {
        gpuTexture?.close()
        gpuTexture = null
        gpuTextureView?.close()
        gpuTextureView = null
    }
}

/**
 * Stand-in for Minecraft's `DynamicTexture`, removed in 26.4:
 * a CPU-side [NativeImage] mirrored into an RGBA texture.
 */
class DynamicTexture(label: Supplier<String>, private var pixels: NativeImage) : AbstractTexture() {
    init {
        val device = RenderSystem.getDevice()
        val texture = device.createTexture(
            label, GpuTexture.USAGE_COPY_DST or GpuTexture.USAGE_TEXTURE_BINDING,
            GpuFormat.RGBA8_UNORM, pixels.width, pixels.height, 1, 1,
        )
        gpuTexture = texture
        gpuTextureView = device.createTextureView(texture)
        upload()
    }

    /**
     * Copies [pixels] into the GPU texture.
     */
    fun upload() {
        val texture = gpuTexture ?: return
        pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture)
    }

    override fun close() {
        pixels.close()
        super.close()
    }
}

/**
 * Registers [texture] under [id] so `RenderType`s can sample it by name.
 */
internal fun registerOwnedTexture(id: Identifier, texture: AbstractTexture) {
    Minecraft.getInstance().textureManager.registerProvider(id, OwnedTextureProvider(texture))
}

private class OwnedTextureProvider(
    private val texture: AbstractTexture,
) : TextureProvider<ExternalTextureProvider.ExternalTexture, TextureHandle> {
    private var released = false

    override fun prepareState(resourceManager: ResourceManager, identifier: Identifier) =
        ExternalTextureProvider.ExternalTexture(texture)

    override fun missingState() = ExternalTextureProvider.ExternalTexture(texture)

    override fun createTexture(state: ExternalTextureProvider.ExternalTexture, identifier: Identifier): TextureHandle {
        released = false
        return state.handle()
    }

    override fun dumpContents(identifier: Identifier, outputDirectory: Path, texture: TextureHandle) {}

    override fun releaseTexture(texture: TextureHandle) {
        released = true
        Minecraft.getInstance().schedule { if (released) this.texture.close() }
    }
}
//?}
