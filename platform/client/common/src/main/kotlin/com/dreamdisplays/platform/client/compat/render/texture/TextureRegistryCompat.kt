package com.dreamdisplays.platform.client.compat.render.texture

import com.dreamdisplays.platform.client.compat.render.Identifier
//? if <26.4 {
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.AbstractTexture
//?}

/**
 * Registers [texture] with the texture manager under [id];
 * releasing [id] later closes it.
 */
internal fun registerTexture(id: Identifier, texture: AbstractTexture) {
    //? if >=26.4 {
    registerOwnedTexture(id, texture)
    //?} else
    /*Minecraft.getInstance().textureManager.register(id, texture)*/
}
