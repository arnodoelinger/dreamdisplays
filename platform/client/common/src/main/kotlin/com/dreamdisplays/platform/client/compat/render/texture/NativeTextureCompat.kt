package com.dreamdisplays.platform.client.compat.render.texture

import com.mojang.blaze3d.platform.NativeImage
//? if <26.4 {
import net.minecraft.client.renderer.texture.DynamicTexture
//?}
//? if <1.21.11 {
import net.minecraft.util.FastColor
//?}

/**
 * Wraps [image] in a [DynamicTexture]; [label] names it on versions that
 * support texture names.
 */
internal fun newDynamicTexture(label: () -> String, image: NativeImage): DynamicTexture =
    //? if >=1.21.11 {
    DynamicTexture({ label() }, image)
//?} else
/*DynamicTexture(image)*/

/**
 * Sets the pixel at ([x], [y]) from a `0xAABBGGRR` value.
 */
internal fun NativeImage.setPixelAbgr(x: Int, y: Int, abgr: Int) {
    //? if >=1.21.11 {
    setPixelABGR(x, y, abgr)
    //?} else
    /*setPixelRGBA(x, y, abgr)*/
}

/**
 * Sets the pixel at ([x], [y]) from a `0xAARRGGBB` value.
 */
internal fun NativeImage.setPixelArgb(x: Int, y: Int, argb: Int) {
    //? if >=1.21.11 {
    setPixel(x, y, argb)
    //?} else
    /*val a = (argb ushr 24) and 0xFF
    val r = (argb ushr 16) and 0xFF
    val gr = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    //? if >=1.19 {
    setPixelRGBA(x, y, FastColor.ABGR32.color(a, r, gr, b))
    //?}
    //? if <1.19 {
    setPixelRGBA(x, y, NativeImage.combine(a, b, gr, r))
    //?}
    */
}
