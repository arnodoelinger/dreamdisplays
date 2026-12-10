package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft

/**
 * A small track-and-knob on/off switch, hand-drawn with flat fills (track + a sliding knob)
 * instead of a texture: unlike [IconButton]'s icon-swap pattern -- which Loop uses, since a
 * matching two-state icon pair (`loop` / `loop_off`) already exists -- no icon asset exists for a
 * generic boolean toggle, so this widget draws its own.
 */
class ToggleSwitch(
    private val value: () -> Boolean,
    private val onToggle: (Boolean) -> Unit,
) : UiWidget(emptyText()) {

    override fun handlesWholeWidgetCursor(): Boolean = false

    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        onToggle(!value())
        playDownSound(Minecraft.getInstance().soundManager)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        onToggle(!value())
        playDownSound(Minecraft.getInstance().soundManager)
        return true
    }*/

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        val on = value()
        val trackColor = when {
            !active -> UiTheme.TEXT_SECONDARY
            on -> UiTheme.ACCENT
            else -> UiTheme.CARD_BG_HOVER
        }
        val pad = 2
        g.fill(x, y + pad, x + width, y + height - pad, trackColor)

        val knobSize = (height - 2 * pad - 2).coerceAtLeast(1)
        val knobY = y + pad + 1
        val knobX = if (on) x + width - pad - knobSize - 1 else x + pad + 1
        g.fill(knobX, knobY, knobX + knobSize, knobY + knobSize, UiTheme.TEXT_PRIMARY)

        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }
}
