package com.dreamdisplays.platform.client.render.texture

import com.dreamdisplays.platform.client.compat.render.pipeline.DisplayPipelines
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.compat.render.texture.glTextureId
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import com.dreamdisplays.platform.client.render.types.YuvMode
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.texture.AbstractTexture
import com.dreamdisplays.platform.client.compat.render.texture.DynamicTexture
//?} else
/*import net.minecraft.client.renderer.texture.AbstractTexture
import net.minecraft.client.renderer.texture.DynamicTexture*/
import java.util.UUID

/**
 * Manages the GPU textures backing a display pipeline, including the RGBA or
 * YUV textures and the render type.
 */
class DisplayTextureResource(private val uuid: UUID) {
    class Allocation internal constructor(
        val width: Int,
        val height: Int,
        private val textures: List<RegisteredTexture<*>>,
        val renderType: RenderType,
        val mode: YuvMode,
    ) {
        private var released = false

        val isYuv: Boolean get() = mode != YuvMode.OFF

        /**
         * Turns the planes into the RGBA texture when [mode] is [YuvMode.CONVERTED];
         * `false` when that failed. Render thread only.
         */
        fun convert(): Boolean {
            if (mode != YuvMode.CONVERTED || released) return true
            val y = this[TextureSlot.Y].glTextureId() ?: return false
            val u = this[TextureSlot.U].glTextureId() ?: return false
            val v = this[TextureSlot.V].glTextureId() ?: return false
            val target = this[TextureSlot.CONVERTED].glTextureId() ?: return false
            return YuvConversionPass.convert(y, u, v, target, width, height)
        }

        /**
         * @return the RGBA texture, or `null` on the YUV path.
         */
        fun rgba(): DynamicTexture? = if (isYuv) null else this[TextureSlot.RGBA] as? DynamicTexture

        /**
         * The registered ID of the RGBA texture, or `null` on the YUV path.
         */
        val rgbaId: Identifier? get() = if (isYuv) null else id(TextureSlot.RGBA)

        /**
         * Closes the textures and unregisters them.
         *
         * Render thread only; idempotent.
         */
        internal fun release() {
            if (released) return
            released = true
            textures.forEach { it.release() }
        }

        /**
         * Approximate GPU bytes, without driver overhead.
         */
        internal fun estimatedBytes(): Long {
            val pixels = width.toLong() * height
            val planes = pixels + 2L * ((width + 1) / 2L) * ((height + 1) / 2L)
            return when (mode) {
                YuvMode.OFF -> pixels * 4L
                YuvMode.DIRECT -> planes
                YuvMode.CONVERTED -> planes + pixels * 4L
            }
        }

        /**
         * @return the texture in [slot]; never `null`.
         */
        internal operator fun get(slot: TextureSlot): AbstractTexture = textures[slot.index].texture

        /**
         * The registered ID of the texture in [slot].
         */
        internal fun id(slot: TextureSlot): Identifier = textures[slot.index].id
    }

    @Volatile
    var current: Allocation? = null; private set

    @Volatile
    var pending: Allocation? = null; private set

    @Volatile
    var width: Int = 0; private set

    @Volatile
    var height: Int = 0; private set

    /**
     * Approximate GPU bytes of the current and the staged allocation.
     */
    fun estimatedBytes(): Long = (current?.estimatedBytes() ?: 0L) + (pending?.estimatedBytes() ?: 0L)

    /**
     * Sets [width] and [height] for a [blockWidth] x [blockHeight] screen at [qualityHeight] pixels,
     * without touching the GPU.
     */
    fun prepareDimensions(blockWidth: Int, blockHeight: Int, qualityHeight: Int) {
        width = evenWidth(blockWidth, blockHeight, qualityHeight)
        height = even(qualityHeight)
    }

    /**
     * Replaces every allocation with fresh textures for the given size.
     *
     * Render thread only.
     */
    fun allocate(blockWidth: Int, blockHeight: Int, qualityHeight: Int) {
        discardPending()
        prepareDimensions(blockWidth, blockHeight, qualityHeight)
        current?.release()
        current = build(width, height)
    }

    /**
     * Stages textures for the given size next to the live ones.
     *
     * Render thread only.
     */
    fun allocatePending(blockWidth: Int, blockHeight: Int, qualityHeight: Int) {
        discardPending()
        pending = build(evenWidth(blockWidth, blockHeight, qualityHeight), even(qualityHeight))
    }

    /**
     * Makes the staged allocation current; it must already hold a frame.
     *
     * Render thread only.
     */
    fun promotePending() {
        val next = pending ?: return
        pending = null
        current?.release()
        current = next
        width = next.width
        height = next.height
    }

    /**
     * Releases the staged allocation.
     *
     * Render thread only.
     */
    fun discardPending() {
        pending?.release()
        pending = null
    }

    /**
     * Drops the staged allocation from any thread.
     *
     * Render thread only.
     */
    fun discardPendingAsync() {
        val p = pending ?: return
        pending = null
        // The render thread may promote p concurrently; release it only if it never went live.
        Minecraft.getInstance().execute { if (p !== current) p.release() }
    }

    /**
     * Releases every allocation.
     *
     * Render thread only.
     */
    fun release() {
        discardPending()
        current?.release()
        current = null
    }

    /**
     * Clears both allocations now and releases them on the render thread;
     * safe during teardown.
     *
     * Render thread only.
     */
    fun releaseAsync() {
        val c = current
        val p = pending
        current = null
        pending = null
        if (c == null && p == null) return
        Minecraft.getInstance().execute {
            c?.release()
            p?.release()
        }
    }

    private fun build(w: Int, h: Int): Allocation {
        val mode = DisplayRenderTypes.yuvMode
        val textures = when (mode) {
            YuvMode.OFF -> [RegisteredTexture.dynamic(path("screen-main"), NativeImage(NativeImage.Format.RGBA, w, h, false))]
            YuvMode.DIRECT -> planes(w, h)
            YuvMode.CONVERTED -> planes(w, h) + RegisteredTexture.of(path("screen-converted"), DisplayPipelines.targetTexture("dreamdisplays converted $uuid", w, h))
        }
        val renderType = if (mode == YuvMode.DIRECT) {
            DisplayRenderTypes.yuv(textures[0].id, textures[1].id, textures[2].id)
        } else {
            DisplayRenderTypes.unlit("dream-displays", textures.last().id)
        }
        return Allocation(w, h, textures, renderType, mode)
    }

    private fun planes(w: Int, h: Int): List<RegisteredTexture<*>> {
        val cw = (w + 1) / 2
        val ch = (h + 1) / 2
        return [plane("y", w, h), plane("u", cw, ch), plane("v", cw, ch)]
    }

    private fun plane(name: String, w: Int, h: Int): RegisteredTexture<*> =
        RegisteredTexture.of(path("screen-$name-plane"), DisplayPipelines.planeTexture("dreamdisplays $name plane $uuid", w, h))

    private fun path(name: String): String = "$name-$uuid-${UUID.randomUUID()}"

    private fun evenWidth(blockWidth: Int, blockHeight: Int, qualityHeight: Int): Int =
        even(((blockWidth / blockHeight.toDouble()) * qualityHeight).toInt())

    private fun even(value: Int): Int = (value and 1.inv()).coerceAtLeast(2)
}
