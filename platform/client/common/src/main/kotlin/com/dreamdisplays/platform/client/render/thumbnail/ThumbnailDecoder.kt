package com.dreamdisplays.platform.client.render.thumbnail

import com.dreamdisplays.platform.client.compat.render.texture.setPixelAbgr
import com.dreamdisplays.platform.client.render.ambient.AmbientGrid
import com.mojang.blaze3d.platform.NativeImage
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.IOException
import javax.imageio.ImageIO

/**
 * Decodes downloaded thumbnail bytes into the sharp image,
 * its ambient backdrop and the average color.
 */
internal object ThumbnailDecoder {
    /**
     * A decoded thumbnail: the sharp [image], the blurred [ambientImage]
     * backdrop and the ARGB [avgColor].
     */
    internal class Decoded(val image: NativeImage, val avgColor: Int, val ambientImage: NativeImage)

    /**
     * Decodes [bytes] into a [Decoded] thumbnail.
     *
     * @throws [IOException] for unsupported formats.
     */
    @Throws(IOException::class)
    fun decode(bytes: ByteArray): Decoded = ByteArrayInputStream(bytes).use { input ->
        val src: BufferedImage = ImageIO.read(input) ?: run {
            val head = if (bytes.size >= 4)
                String.format(
                    "%02X %02X %02X %02X",
                    bytes[0].toInt() and 0xFF, bytes[1].toInt() and 0xFF,
                    bytes[2].toInt() and 0xFF, bytes[3].toInt() and 0xFF
                )
            else "<empty>"
            throw IOException("Unsupported image format (first bytes: $head, size=${bytes.size}).")
        }
        val w = src.width
        val h = src.height
        val image = NativeImage(NativeImage.Format.RGBA, w, h, false)
        val pixels = src.getRGB(0, 0, w, h, null, 0, w)

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        for (i in pixels.indices) {
            val argb = pixels[i]
            rSum += (argb ushr 16) and 0xFF
            gSum += (argb ushr 8) and 0xFF
            bSum += argb and 0xFF
            image.setPixelAbgr(i % w, i / w, AmbientGrid.argbToAbgr(argb))
        }

        val ambientImage = AmbientGrid.toNativeImage(AmbientGrid.fromArgbPixels(pixels, w, h))

        val n = pixels.size.coerceAtLeast(1)
        val avg = (0xFF shl 24) or (((rSum / n).toInt()) shl 16) or (((gSum / n).toInt()) shl 8) or (bSum / n).toInt()
        Decoded(image, avg, ambientImage)
    }
}
