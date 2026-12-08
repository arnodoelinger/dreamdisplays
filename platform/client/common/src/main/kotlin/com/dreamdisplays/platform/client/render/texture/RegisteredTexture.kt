package com.dreamdisplays.platform.client.render.texture

import com.dreamdisplays.platform.client.compat.render.texture.registerTexture
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.texture.newDynamicTexture
import com.dreamdisplays.platform.client.compat.render.texture.applyBilinearFilter
import com.dreamdisplays.platform.client.compat.minecraft.resource.identifier
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.texture.AbstractTexture
import com.dreamdisplays.platform.client.compat.render.texture.DynamicTexture
//?} else
/*import net.minecraft.client.renderer.texture.AbstractTexture
import net.minecraft.client.renderer.texture.DynamicTexture*/

/**
 * A [texture] registered with the texture manager under [id].
 *
 * Render thread only.
 */
class RegisteredTexture<T : AbstractTexture>(val texture: T, val id: Identifier) {
    /**
     * Closes the texture and unregisters [id]; safe to call twice.
     */
    fun release() {
        texture.close()
        release(id)
    }

    companion object {
        /**
         * Registers [texture] under `dreamdisplays:[path]`.
         */
        fun <T : AbstractTexture> of(path: String, texture: T): RegisteredTexture<T> {
            val id = identifier(DreamDisplaysInit.MOD_ID, path)
            registerTexture(id, texture)
            return RegisteredTexture(texture, id)
        }

        /**
         * Wraps [image] in a dynamic texture, registers it under `dreamdisplays:[path]`
         * and filters it bilinearly.
         */
        fun dynamic(path: String, image: NativeImage, bilinear: Boolean = true): RegisteredTexture<DynamicTexture> =
            of(path, newDynamicTexture({ "dreamdisplays:$path" }, image)).also {
                if (bilinear) it.texture.applyBilinearFilter()
            }

        /**
         * Unregisters [id], closing whatever texture it held.
         */
        fun release(id: Identifier) {
            runCatching { Minecraft.getInstance().textureManager.release(id) }
        }
    }
}
