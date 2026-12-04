package com.dreamdisplays.platform.client.compat.render.texture

//? if >=26.3 {
import com.dreamdisplays.platform.client.compat.render.GpuTexture
//?}
import com.dreamdisplays.api.media.player.GpuTextureRef
//? if >=1.21.11 <26.3 {
import com.mojang.blaze3d.textures.GpuTexture
//?}

/**
 * Platform implementation of [GpuTextureRef].
 */
//? if >=1.21.11 {
@JvmInline
value class GpuTextureHandle(val texture: GpuTexture) : GpuTextureRef
//?} else
/*data class GpuTextureHandle(val textureId: Int, val width: Int, val height: Int) : GpuTextureRef*/
