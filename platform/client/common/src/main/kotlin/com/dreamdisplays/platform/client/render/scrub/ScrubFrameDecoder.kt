package com.dreamdisplays.platform.client.render.scrub

import com.dreamdisplays.platform.client.compat.render.texture.setPixelAbgr
import com.mojang.blaze3d.platform.NativeImage
import java.io.ByteArrayInputStream
import java.io.IOException
import javax.imageio.ImageIO

/**
 * Decodes an encoded scrub-preview frame into an RGBA [NativeImage] the GPU texture
 * can take as is.
 */
internal object ScrubFrameDecoder {
    /**
     * Decodes [bytes] (any format ImageIO reads) into a new [NativeImage].
     *
     * Throws [IOException] when it cannot.
     */
    @Throws(IOException::class)
    fun decode(bytes: ByteArray): NativeImage = ByteArrayInputStream(bytes).use { input ->
        val src = ImageIO.read(input) ?: throw IOException("Unsupported scrub frame image (size=${bytes.size}).")
        val w = src.width
        val h = src.height
        val image = NativeImage(NativeImage.Format.RGBA, w, h, false)
        val pixels = src.getRGB(0, 0, w, h, null, 0, w)
        for (i in pixels.indices) {
            val argb = pixels[i]
            val abgr = (argb and 0xFF00FF00.toInt()) or
                    ((argb shl 16) and 0x00FF0000) or
                    ((argb shr 16) and 0xFF)
            image.setPixelAbgr(i % w, i / w, abgr)
        }
        image
    }
}
