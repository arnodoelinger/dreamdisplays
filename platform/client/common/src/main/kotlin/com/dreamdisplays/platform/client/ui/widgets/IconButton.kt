package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.compat.minecraft.resource.identifier
import com.dreamdisplays.platform.client.compat.minecraft.resource.vanillaIdentifier
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.UiWidget
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
//?}
import net.minecraft.client.Minecraft
//? if >=1.20.2 {
import net.minecraft.client.gui.components.WidgetSprites
//?} else
/*import com.dreamdisplays.platform.client.ui.WidgetSprites
import com.dreamdisplays.platform.client.ui.blitSprite*/
//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent
//? if >=26.4 {
import com.dreamdisplays.platform.client.compat.render.RenderPipelines
//?}
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines
//?}
//?}
import net.minecraft.network.chat.Component
//? if >=1.21.11 {
import net.minecraft.resources.Identifier
//?} else
/*import net.minecraft.resources.ResourceLocation as Identifier*/
//? if >=1.21.11 {
import net.minecraft.util.ARGB
//?}
import kotlin.math.min

/**
 * Vanilla-styled button with a centered mod icon. The icon is a per-frame lambda so stateful buttons (play / pause)
 * can swap it live.
 */
class IconButton(
    private val icon: () -> Identifier,
    private val sprites: WidgetSprites = DEFAULT_SPRITES,
    private val margin: Int = 2,
    private val onPress: () -> Unit,
) : UiWidget(emptyText()) {

    constructor(icon: String, onPress: () -> Unit) :
            this(icon = { modIcon(icon) }, onPress = onPress)

    override fun handlesWholeWidgetCursor(): Boolean = false

    // NeoForge deprecates the 2-arg onClick and reroutes mouseClicked to a Neo-only 3-arg overload that
    // Fabric lacks, so the legacy (1.21.1) branch overrides mouseClicked itself — the one click hook
    // that fires on both platforms.
    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        onPress()
        playDownSound(Minecraft.getInstance().soundManager)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        onPress()
        playDownSound(Minecraft.getInstance().soundManager)
        return true
    }*/

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        //? if >=26.4 {
        val sprite = sprites.get(active, isHighlighted)
        //?} else
        /*val sprite = sprites.get(active, isHoveredOrFocused)*/
        //? if >=1.21.11 {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, ARGB.white(alpha))
        //?} else
        /*g.blitSprite(sprite, x, y, width, height)*/

        val iconSide = min(width - 2 * margin, height - 2 * margin)
        val dx = x + width / 2 - iconSide / 2
        val dy = y + height / 2 - iconSide / 2
        //? if >=1.21.11 {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, icon(), dx, dy, iconSide, iconSide, ARGB.white(alpha))
        //?} else
        /*g.blitSprite(icon(), dx, dy, iconSide, iconSide)*/
        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }

    companion object {
        val DEFAULT_SPRITES = WidgetSprites(
            vanillaIdentifier("widget/button"),
            vanillaIdentifier("widget/button_disabled"),
            vanillaIdentifier("widget/button_highlighted"),
        )

        /** Red variant used for destructive actions (delete, report). */
        val RED_SPRITES = WidgetSprites(
            identifier(DreamDisplaysInit.MOD_ID, "widgets/red_button"),
            identifier(DreamDisplaysInit.MOD_ID, "widgets/red_button_disabled"),
            identifier(DreamDisplaysInit.MOD_ID, "widgets/red_button_highlighted"),
        )

        /** Resolves a mod-namespaced icon sprite by [name]. */
        fun modIcon(name: String): Identifier = identifier(DreamDisplaysInit.MOD_ID, name)
    }
}
