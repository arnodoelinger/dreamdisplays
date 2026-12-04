package com.dreamdisplays.platform.client.compat.render.texture

//? if >=26.3 {
import com.dreamdisplays.platform.client.compat.render.GlTexture
import com.dreamdisplays.platform.client.compat.render.GlStateManager
//?}
//? if >=26.4 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.backend.opengl.GlDevice
import com.mojang.renderpearl.frontend.FrontendGpuDevice
//?}
//? if >=1.21.11 <26.3 {
import com.mojang.blaze3d.opengl.GlStateManager
import com.mojang.blaze3d.opengl.GlTexture
//?}
//? if <1.21.11 {
import com.mojang.blaze3d.platform.GlStateManager
//?}
//? if <26.4 {
import net.minecraft.client.renderer.texture.AbstractTexture
//?}
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL15

/**
 * Binds buffer [id] to [target], going through Minecraft's GL state cache
 * when [stateCache] is set.
 */
internal fun bindBufferCached(stateCache: Boolean, target: Int, id: Int) {
    //? if >=26.4 {
    GL15.glBindBuffer(target, id)
    //?} else
    /*if (stateCache) GlStateManager._glBindBuffer(target, id) else GL15.glBindBuffer(target, id)*/
}

/**
 * Sets a pixel-store parameter, going through Minecraft's GL state cache
 * when [stateCache] is set.
 */
internal fun pixelStoreCached(stateCache: Boolean, name: Int, value: Int) {
    //? if >=26.4 {
    GL11.glPixelStorei(name, value)
    //?} else
    /*if (stateCache) GlStateManager._pixelStore(name, value) else GL11.glPixelStorei(name, value)*/
}

/**
 * Copies a `w` x `h` sub-image from the bound unpack buffer at byte [offset] into
 * the bound 2D texture.
 */
internal fun texSubImage2DCached(stateCache: Boolean, w: Int, h: Int, glFormat: Int, offset: Long) {
    //? if >=26.4 {
    GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, glFormat, GL11.GL_UNSIGNED_BYTE, offset)
    //?} else
    /*if (stateCache) {
        GlStateManager._texSubImage2D(
            GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, glFormat, GL11.GL_UNSIGNED_BYTE, offset,
        )
    } else {
        GL11.glTexSubImage2D(
            GL11.GL_TEXTURE_2D, 0, 0, 0, w, h, glFormat, GL11.GL_UNSIGNED_BYTE, offset,
        )
    }*/
}

/**
 * Binds a `GL_TEXTURE_2D` without desynchronizing Minecraft's texture binding cache.
 *
 * @see <a href="https://github.com/arnodoelinger/dreamdisplays/issues/229">Game crash when open the video control GUI on Linux issue</a>
 */
internal fun bindTexture2D(stateCache: Boolean, id: Int) {
    if (!stateCache) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id)
        return
    }
    //? if >=26.4 {
    val cache = glStateManager()
    if (cache == null) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id)
        return
    }
    cache._bindTexture(0)
    cache._bindTexture(id)
    //?} else
    /*GlStateManager._bindTexture(0)
    GlStateManager._bindTexture(id)*/
}
//? if >=26.4 {

private fun glStateManager(): GlStateManager? =
    ((RenderSystem.getDevice() as? FrontendGpuDevice)?.backend as? GlDevice)?.stateManager()
//?}

/**
 * GL texture ID behind [this] texture, or `null` when the backend does not expose one.
 */
internal fun AbstractTexture.glTextureId(): Int? =
    //? if >=1.21.11 {
    (getTexture() as? GlTexture)?.glId()
//?} else
/*getId()*/
