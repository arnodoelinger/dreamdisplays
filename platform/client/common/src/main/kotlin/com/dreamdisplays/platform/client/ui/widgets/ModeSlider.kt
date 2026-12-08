package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
//? if <1.20.2 {
import com.dreamdisplays.platform.client.ui.blitSprite
//?}
import com.dreamdisplays.platform.client.compat.minecraft.resource.vanillaIdentifier
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.widgets.ModeSlider.Companion.PENDING_TIMEOUT_NANOS
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
//?}
//? if >=1.19.4 {
import net.minecraft.client.InputType
//?}
import net.minecraft.client.Minecraft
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

/**
 * Discrete-mode selector styled like the existing sliders, generic over any small fixed [modes] list (playback mode,
 * quality, etc).
 */
class ModeSlider<T : Any>(
    private val modes: List<T>,
    initial: T,
    private val current: () -> T,
    private val enabledFor: (T) -> Boolean,
    private val label: (T) -> Component,
    private val onApply: (T) -> Unit,
) : UiWidget(emptyText()) {

    var mode: T = initial
        private set

    private var sliderFocused: Boolean = false
    private var pendingMode: T? = null
    private var pendingUntilNanos: Long = 0L

    override fun handlesWholeWidgetCursor(): Boolean = false

    /**
     * Re-syncs [mode] with [current], honoring a still-pending [onApply] (e.g. one still awaiting a
     * server echo) until it either lands or [PENDING_TIMEOUT_NANOS] elapses.
     */
    fun syncToCurrent() {
        val actual = current()
        val pending = pendingMode
        when {
            pending == null -> mode = actual
            actual == pending -> {
                pendingMode = null
                mode = actual
            }

            System.nanoTime() < pendingUntilNanos -> mode = pending
            else -> {
                pendingMode = null
                mode = actual
            }
        }
    }

    private fun trackSprite(): Identifier =
        if (isFocused && !sliderFocused) TRACK_HIGHLIGHTED else TRACK

    private fun handleSprite(): Identifier =
        if (!isHovered && !sliderFocused) HANDLE else HANDLE_HIGHLIGHTED

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        //? if >=1.21.11 {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, trackSprite(), x, y, width, height)
        //?} else
        /*g.blitSprite(trackSprite(), x, y, width, height)*/
        val idx = modes.indexOf(mode).coerceAtLeast(0)
        val handleX = x + ((width - 8) * idx / (modes.size - 1).toDouble()).toInt()
        //? if >=1.21.11 {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, handleSprite(), handleX, y, 8, height)
        //?} else
        /*g.blitSprite(handleSprite(), handleX, y, 8, height)*/
        val color = if (active) 0xFFFFFF else 0xA0A0A0
        drawScrollingLabel(g, label(mode).copy().withStyle { it.withColor(color) }, 2)
        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }

    private fun trySelect(mouseX: Double) {
        if (pendingMode != null) return
        val next = modeFromMouse(mouseX)
        if (next == mode || !enabledFor(next)) return
        mode = next
        if (next != current()) {
            pendingMode = next
            pendingUntilNanos = System.nanoTime() + PENDING_TIMEOUT_NANOS
            onApply(next)
        }
        playDownSound(Minecraft.getInstance().soundManager)
    }

    // NeoForge deprecates the 2-arg onClick and reroutes mouseClicked to a Neo-only 3-arg overload
    // that Fabric lacks, so the legacy (1.21.1) branch overrides mouseClicked itself so the mode
    // cycle fires on both platforms.
    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        trySelect(event.x())
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        trySelect(mouseX)
        return true
    }*/

    //? if >=1.21.11 {
    override fun onDrag(event: MouseButtonEvent, dragX: Double, dragY: Double) {
        trySelect(event.x())
    }
    //?} else
    /*override fun onDrag(mouseX: Double, mouseY: Double, dragX: Double, dragY: Double) {
        trySelect(mouseX)
    }*/

    override fun setFocused(focused: Boolean) {
        super.setFocused(focused)
        if (!focused) {
            sliderFocused = false
        } else {
            //? if >=1.19.4 {
            val t = Minecraft.getInstance().lastInputType
            if (t == InputType.MOUSE || t == InputType.KEYBOARD_TAB) sliderFocused = true
            //?} else
            /*sliderFocused = true*/
        }
    }

    private fun modeFromMouse(mouseX: Double): T {
        val fraction = (mouseX - x) / (width - 8).toDouble()
        val idx = Math.round(fraction * (modes.size - 1)).toInt().coerceIn(0, modes.size - 1)
        return modes[idx]
    }

    companion object {
        private val TRACK = vanillaIdentifier("widget/slider")
        private val TRACK_HIGHLIGHTED = vanillaIdentifier("widget/slider_highlighted")
        private val HANDLE = vanillaIdentifier("widget/slider_handle")
        private val HANDLE_HIGHLIGHTED = vanillaIdentifier("widget/slider_handle_highlighted")
        private const val PENDING_TIMEOUT_NANOS = 2_000_000_000L
    }
}
