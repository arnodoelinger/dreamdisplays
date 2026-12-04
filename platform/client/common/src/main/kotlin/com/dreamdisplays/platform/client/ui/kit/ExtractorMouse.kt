//? if >=26.4 {
package com.dreamdisplays.platform.client.ui.kit

import net.minecraft.client.gui.GuiGraphicsExtractor

/**
 * Runs [block] with [this] extractor reporting the mouse at ([x], [y]).
 */
inline fun <T> GuiGraphicsExtractor.withMouse(x: Int, y: Int, block: () -> T): T {
    val prevX = mouseX
    val prevY = mouseY
    mouseX = x
    mouseY = y
    try {
        return block()
    } finally {
        mouseX = prevX
        mouseY = prevY
    }
}
//?}
