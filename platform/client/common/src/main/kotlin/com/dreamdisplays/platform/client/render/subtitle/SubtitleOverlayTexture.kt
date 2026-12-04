package com.dreamdisplays.platform.client.render.subtitle

import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import com.dreamdisplays.platform.client.render.screen.ScreenRenderer
import com.dreamdisplays.platform.client.render.texture.RegisteredTexture
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.texture.DynamicTexture
//?} else
/*import net.minecraft.client.renderer.texture.DynamicTexture*/
import java.util.concurrent.atomic.AtomicInteger

/**
 * Rasterizes the current subtitle line into a small opaque GPU texture (a dark box behind
 * white text, sized to the wrapped text itself) that [ScreenRenderer] draws as a quad over
 * the bottom of the display.
 *
 * Regenerated only when the text changes.
 */
class SubtitleOverlayTexture {
    private val path = "dynamic/subtitle_${INSTANCE_ID.incrementAndGet()}"
    private var lastText: String? = null
    private var texture: RegisteredTexture<DynamicTexture>? = null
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

        clear()
        if (normalized == null) return

        val image = SubtitleRasterizer.rasterize(normalized)
        aspectRatio = image.width.toFloat() / image.height.toFloat()
        texture = RegisteredTexture.dynamic(path, SubtitleRasterizer.toNativeImage(image), bilinear = false)
            .also { it.texture.upload() }
    }

    /**
     * The unlit [RenderType] sampling the current texture, or `null` when there's
     * nothing to show.
     */
    fun renderType(): RenderType? {
        val id = texture?.id ?: return null
        return cachedRenderType ?: DisplayRenderTypes.unlit("dream-displays-subtitle", id).also { cachedRenderType = it }
    }

    /**
     * Releases the GPU texture.
     *
     * Call once when the owning display is unregistered.
     */
    fun dispose() {
        clear()
        lastText = null
    }

    private fun clear() {
        texture?.release()
        texture = null
        cachedRenderType = null
    }

    companion object {
        private val INSTANCE_ID = AtomicInteger(0)
    }
}
