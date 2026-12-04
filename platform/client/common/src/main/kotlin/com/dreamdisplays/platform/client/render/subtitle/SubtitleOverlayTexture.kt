package com.dreamdisplays.platform.client.render.subtitle

import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.compat.render.texture.newDynamicTexture
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import com.dreamdisplays.platform.client.render.screen.ScreenRenderer
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.DynamicTexture
import java.util.concurrent.atomic.AtomicInteger

/**
 * Rasterizes the current subtitle line into a small opaque GPU texture (a dark box behind
 * white text, sized to the wrapped text itself) that [ScreenRenderer] draws as a quad over
 * the bottom of the display.
 *
 * Regenerated only when the text changes.
 */
class SubtitleOverlayTexture {
    private var lastText: String? = null
    private var identifier: Identifier? = null
    private var texture: DynamicTexture? = null
    private var cachedRenderType: RenderType? = null

    var aspectRatio: Float = 1f; private set

    /**
     * Updates the texture if [text] differs from what's currently baked.
     *
     * Render thread only.
     */
    fun update(text: String?) {
        val normalized = text?.takeIf { it.isNotBlank() }
        if (normalized == lastText) return
        lastText = normalized

        texture?.close()
        texture = null
        cachedRenderType = null
        if (normalized == null) return

        val image = SubtitleRasterizer.rasterize(normalized)
        aspectRatio = image.width.toFloat() / image.height.toFloat()
        val native = SubtitleRasterizer.toNativeImage(image)
        val id = identifier ?: com.dreamdisplays.platform.client.utils.identifier(
            Initializer.MOD_ID,
            "dynamic/subtitle_${INSTANCE_ID.incrementAndGet()}",
        ).also { identifier = it }

        val dynamic = newDynamicTexture({ "dreamdisplays-subtitle" }, native)
        dynamic.upload()
        Minecraft.getInstance().textureManager.register(id, dynamic)
        texture = dynamic
    }

    /**
     * `true` while a cue is currently baked and ready to draw.
     */
    @Suppress("UNUSED")
    fun hasContent(): Boolean = texture != null

    /**
     * The unlit [RenderType] sampling the current texture, or `null` when there's
     * nothing to show.
     */
    fun renderType(): RenderType? {
        val id = identifier ?: return null
        if (texture == null) return null
        return cachedRenderType ?: DisplayRenderTypes.unlit("dream-displays-subtitle", id).also { cachedRenderType = it }
    }

    /**
     * Releases the GPU texture.
     *
     * Call once when the owning display is unregistered.
     */
    fun dispose() {
        texture?.close()
        texture = null
        cachedRenderType = null
        lastText = null
    }

    companion object {
        private val INSTANCE_ID = AtomicInteger(0)
    }
}
