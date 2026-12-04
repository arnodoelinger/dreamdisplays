package com.dreamdisplays.platform.client.render.subtitle

import com.dreamdisplays.platform.client.compat.render.texture.setPixelArgb
import com.mojang.blaze3d.platform.NativeImage
import java.awt.Color
import java.awt.Font
import java.awt.FontMetrics
import java.awt.RenderingHints
import java.awt.image.BufferedImage

/**
 * Lays out and rasterizes subtitle text with plain AWT: bold sans text, wrapped to at most [MAX_LINES] lines,
 * centered on an opaque black box sized to the wrapped text.
 */
internal object SubtitleRasterizer {
    private const val FONT_SIZE_PX = 34
    private const val PADDING_X = 18
    private const val PADDING_Y = 10
    private const val MAX_TEXT_WIDTH_PX = 900
    private const val MAX_LINES = 3
    private val BACKGROUND_COLOR = Color(0, 0, 0)

    /**
     * Draws [text] onto a transparent-backed image sized to the wrapped lines.
     */
    fun rasterize(text: String): BufferedImage {
        val font = Font(Font.SANS_SERIF, Font.BOLD, FONT_SIZE_PX)
        val probe = BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)
        val metrics = probe.createGraphics().let { g ->
            g.font = font
            g.fontMetrics.also { g.dispose() }
        }

        val lines = wrap(text, metrics)
        val lineHeight = metrics.height
        val textWidth = lines.maxOf { metrics.stringWidth(it) }
        val width = (textWidth + PADDING_X * 2).coerceAtLeast(1)
        val height = (lineHeight * lines.size + PADDING_Y * 2).coerceAtLeast(1)

        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = BACKGROUND_COLOR
        g.fillRect(0, 0, width, height)
        g.font = font
        g.color = Color.WHITE
        var y = PADDING_Y + metrics.ascent
        for (line in lines) {
            val lineWidth = metrics.stringWidth(line)
            g.drawString(line, (width - lineWidth) / 2, y)
            y += lineHeight
        }
        g.dispose()
        return image
    }

    /**
     * Copies a rasterized [image] into a one-shot [NativeImage] for upload.
     */
    fun toNativeImage(image: BufferedImage): NativeImage {
        val w = image.width
        val h = image.height
        val native = NativeImage(NativeImage.Format.RGBA, w, h, false)
        for (y in 0 until h) {
            for (x in 0 until w) {
                native.setPixelArgb(x, y, image.getRGB(x, y))
            }
        }
        return native
    }

    private fun wrap(text: String, metrics: FontMetrics): List<String> {
        val out = ArrayList<String>()
        for (rawLine in text.split('\n')) {
            var current = StringBuilder()
            for (word in rawLine.split(Regex("\\s+")).filter { it.isNotEmpty() }) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (metrics.stringWidth(candidate) > MAX_TEXT_WIDTH_PX && current.isNotEmpty()) {
                    out.add(current.toString())
                    current = StringBuilder(word)
                } else {
                    current = StringBuilder(candidate)
                }
            }
            if (current.isNotEmpty()) out.add(current.toString())
        }
        return out.ifEmpty { [""] }.take(MAX_LINES)
    }
}
