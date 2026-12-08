package com.dreamdisplays.platform.client.compat.render.texture

import com.dreamdisplays.platform.client.render.backend.RenderBackendCompat
//? if <26.4 {
import net.minecraft.client.renderer.texture.DynamicTexture
//?}
import org.lwjgl.opengl.GL11

/**
 * Switches [this] texture to bilinear filtering (Minecraft defaults to nearest);
 * a no-op where direct `OpenGL` is unavailable.
 */
internal fun DynamicTexture.applyBilinearFilter() {
    if (!RenderBackendCompat.canUseDirectOpenGl()) return
    val glId = glTextureId() ?: return
    bindTexture2D(stateCache = true, id = glId)
    GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR)
    GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR)
    bindTexture2D(stateCache = true, id = 0)
}
