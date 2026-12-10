package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.kit.renderChild
//? if >=1.21.11 {
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox

/**
 * A plain text filter box for [com.dreamdisplays.platform.client.ui.menu.SettingsSection]'s row
 * list -- typing narrows the settings panel down to rows whose label matches, so a long settings
 * list stays easy to scan. Deliberately simpler than [SuggestionsPanel]'s search row (no clear /
 * sort / search buttons): there's no server round-trip here to kick off explicitly, every
 * keystroke just filters the already-known row list live, so a single plain box is enough.
 */
class SettingsSearchBox : UiWidget(ClientMessage.UI_SETTINGS_SEARCH.component()) {
    private val editBox: EditBox = EditBox(
        Minecraft.getInstance().font, 0, 0, 100, 14,
        ClientMessage.UI_SETTINGS_SEARCH.component(),
    ).also {
        //? if >=1.19.3 {
        it.setHint(ClientMessage.UI_SETTINGS_SEARCH.component())
        //?}
        it.setMaxLength(100)
    }

    /** The current filter text, as typed (callers trim/blank-check it themselves). */
    val value: String get() = editBox.value

    /** True while this box has keyboard focus -- callers use this to suppress hotkeys while typing. */
    val isTyping: Boolean get() = editBox.isFocused

    /**
     * Drops this box's keyboard focus. Unlike a widget nested inside a composite (e.g.
     * [SuggestionsPanel]'s own search row, which notices a click elsewhere within its own bounds),
     * this box is a standalone screen child -- clicking a slider or the video preview never calls
     * into it at all, so the host screen calls this explicitly whenever a click lands outside it.
     */
    fun unfocus() {
        //? if >=1.19.4 {
        editBox.isFocused = false
        //?}
        //? if <1.19.4 {
        /*editBox.setFocus(false)*/
        //?}
    }

    override fun handlesWholeWidgetCursor(): Boolean = false

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        editBox.x = x
        editBox.y = y
        editBox.width = width
        editBox.height = height
        editBox.renderChild(g, mouseX, mouseY, partialTick)
    }

    //? if >=1.21.11 {
    override fun mouseClicked(event: MouseButtonEvent, dbl: Boolean): Boolean {
        val handled = editBox.mouseClicked(event, dbl)
        editBox.isFocused = editBox.isMouseOver(event.x(), event.y())
        return handled
    }

    override fun keyPressed(event: KeyEvent): Boolean =
        if (editBox.isFocused) editBox.keyPressed(event) else super.keyPressed(event)

    override fun charTyped(event: CharacterEvent): Boolean =
        if (editBox.isFocused) editBox.charTyped(event) else super.charTyped(event)
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val handled = editBox.mouseClicked(mouseX, mouseY, button)
        editBox.setFocus(editBox.isMouseOver(mouseX, mouseY))
        return handled
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        if (editBox.isFocused) editBox.keyPressed(keyCode, scanCode, modifiers)
        else super.keyPressed(keyCode, scanCode, modifiers)

    override fun charTyped(chr: Char, modifiers: Int): Boolean =
        if (editBox.isFocused) editBox.charTyped(chr, modifiers) else super.charTyped(chr, modifiers)*/
}
