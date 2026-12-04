package com.dreamdisplays.platform.client.render.texture

import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.compat.render.pipeline.DisplayPipelines
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.compat.render.texture.glTextureId
import com.dreamdisplays.platform.client.compat.render.texture.newDynamicTexture
import com.dreamdisplays.platform.client.render.types.DisplayRenderTypes
import com.dreamdisplays.platform.client.render.types.YuvMode
import com.dreamdisplays.platform.client.utils.TextureUploadUtil
import com.dreamdisplays.platform.client.utils.identifier
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.AbstractTexture
import net.minecraft.client.renderer.texture.DynamicTexture
import java.util.UUID

/**
 * Manages the GPU textures backing a display pipeline, including the RGBA or YUV textures
 * and the render type.
 */
class DisplayTextureResource(private val uuid: UUID) {
    private class Allocation(
        val width: Int,
        val height: Int,
        val textures: List<AbstractTexture>,
        val ids: List<Identifier>,
        val renderType: RenderType,
        val mode: YuvMode,
    ) {
        private var released = false

        val isYuv: Boolean get() = mode != YuvMode.OFF

        /**
         * Closes the textures and unregisters them.
         *
         * Render thread only; idempotent.
         */
        fun release() {
            if (released) return
            released = true
            val manager = Minecraft.getInstance().textureManager
            textures.forEach { it.close() }
            ids.forEach { runCatching { manager.release(it) } }
        }

        /** Approximate GPU bytes, without driver overhead. */
        fun estimatedBytes(): Long {
            val pixels = width.toLong() * height
            val planes = pixels + 2L * ((width + 1) / 2L) * ((height + 1) / 2L)
            return when (mode) {
                YuvMode.OFF -> pixels * 4L
                YuvMode.DIRECT -> planes
                YuvMode.CONVERTED -> planes + pixels * 4L
            }
        }

        /**
         * Turns the planes into the RGBA texture when [mode] is [YuvMode.CONVERTED];
         * `false` when that failed. Render thread only.
         */
        fun convert(): Boolean {
            if (mode != YuvMode.CONVERTED || released) return true
            val y = textures[0].glTextureId() ?: return false
            val u = textures[1].glTextureId() ?: return false
            val v = textures[2].glTextureId() ?: return false
            val target = textures[3].glTextureId() ?: return false
            return YuvConversionPass.convert(y, u, v, target, width, height)
        }

        /**
         * @return the RGBA texture, or `null` on the YUV path.
         */
        fun rgba(): DynamicTexture? = if (isYuv) null else textures[0] as DynamicTexture

        /**
         * @return the YUV plane texture at the given index, or `null` on the RGBA path.
         */
        fun plane(i: Int): AbstractTexture? = if (isYuv) textures[i] else null
    }

    @Volatile
    private var current: Allocation? = null

    @Volatile
    private var pending: Allocation? = null

    @Volatile
    var width: Int = 0; private set

    @Volatile
    var height: Int = 0; private set

    val texture: DynamicTexture? get() = current?.rgba()
    val textureId: Identifier? get() = current?.takeUnless { it.isYuv }?.ids?.get(0)
    val renderType: RenderType? get() = current?.renderType
    val yPlane: AbstractTexture? get() = current?.plane(0)
    val uPlane: AbstractTexture? get() = current?.plane(1)
    val vPlane: AbstractTexture? get() = current?.plane(2)
    val isYuv: Boolean get() = current?.isYuv == true
    val yuvMode: YuvMode get() = current?.mode ?: YuvMode.OFF
    val hasTexture: Boolean get() = current != null
    val hasPending: Boolean get() = pending != null
    val pendingWidth: Int get() = pending?.width ?: 0
    val pendingHeight: Int get() = pending?.height ?: 0
    val pendingTexture: DynamicTexture? get() = pending?.rgba()
    val pendingYPlane: AbstractTexture? get() = pending?.plane(0)
    val pendingUPlane: AbstractTexture? get() = pending?.plane(1)
    val pendingVPlane: AbstractTexture? get() = pending?.plane(2)

    /**
     * Converts the planes of the live allocation after a frame landed in them;
     * `false` when that failed.
     *
     * Render thread only.
     */
    fun convertCurrent(): Boolean = current?.convert() ?: true

    /**
     * Converts the planes of the staged allocation after a frame landed in them;
     * `false` when that failed.
     *
     * Render thread only.
     */
    fun convertPending(): Boolean = pending?.convert() ?: true

    /** Approximate GPU bytes of the current and the staged allocation. */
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
     * Drops the staged allocation from any thread; the GPU release runs on the render thread.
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
     * Clears both allocations now and releases them on the render thread; safe during teardown.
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

    private fun build(w: Int, h: Int): Allocation = when (val mode = DisplayRenderTypes.yuvMode) {
        YuvMode.OFF -> buildRgba(w, h)
        else -> buildYuv(w, h, mode)
    }

    private fun buildRgba(w: Int, h: Int): Allocation {
        val texture = newDynamicTexture({ "dreamdisplays screen $uuid" }, NativeImage(NativeImage.Format.RGBA, w, h, false))
        val id = register("screen-main-texture", texture)
        TextureUploadUtil.applyBilinearFilter(texture)
        return Allocation(w, h, [texture], [id], DisplayRenderTypes.unlit("dream-displays", id), YuvMode.OFF)
    }

    private fun buildYuv(w: Int, h: Int, mode: YuvMode): Allocation {
        val cw = (w + 1) / 2
        val ch = (h + 1) / 2
        val planes: List<AbstractTexture> = [
            DisplayPipelines.planeTexture("dreamdisplays y plane $uuid", w, h),
            DisplayPipelines.planeTexture("dreamdisplays u plane $uuid", cw, ch),
            DisplayPipelines.planeTexture("dreamdisplays v plane $uuid", cw, ch),
        ]
        val names: List<String> = ["screen-y-plane", "screen-u-plane", "screen-v-plane", "screen-converted-texture"]
        if (mode != YuvMode.CONVERTED) {
            val ids = names.zip(planes) { name, plane -> register(name, plane) }
            return Allocation(w, h, planes, ids, DisplayRenderTypes.yuv(ids[0], ids[1], ids[2]), mode)
        }
        val textures = planes + DisplayPipelines.targetTexture("dreamdisplays converted $uuid.", w, h)
        val ids = names.zip(textures) { name, texture -> register(name, texture) }
        return Allocation(w, h, textures, ids, DisplayRenderTypes.unlit("dream-displays", ids[3]), mode)
    }

    private fun register(name: String, texture: AbstractTexture): Identifier =
        identifier(Initializer.MOD_ID, "$name-$uuid-${UUID.randomUUID()}").also {
            Minecraft.getInstance().textureManager.register(it, texture)
        }

    private fun evenWidth(blockWidth: Int, blockHeight: Int, qualityHeight: Int): Int =
        even(((blockWidth / blockHeight.toDouble()) * qualityHeight).toInt())

    private fun even(value: Int): Int = (value and 1.inv()).coerceAtLeast(2)
}
