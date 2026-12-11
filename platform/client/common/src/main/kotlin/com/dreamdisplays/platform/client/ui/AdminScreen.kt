package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.core.protocol.common.packets.AdminDeleteDisplay
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.core.protocol.common.packets.AdminSetAllPowered
import com.dreamdisplays.core.protocol.common.packets.AdminSetLoop
import com.dreamdisplays.core.protocol.common.packets.AdminSetPowered
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.kit.UiScreenBase
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.kit.drawOutline
import com.dreamdisplays.platform.client.ui.kit.drawPanel
import com.dreamdisplays.platform.client.ui.widgets.IconButton
import com.dreamdisplays.platform.client.ui.widgets.ToggleSwitch
//? if <1.21.11 {
import com.dreamdisplays.platform.client.ui.enableScissorPoseAware
//?}
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import kotlin.math.max

/**
 * The server-wide Admin screen, opened by `/display admin` (operators only -- gated server-side on
 * [com.dreamdisplays.core.server.config.ServerConfigModel.PermissionsSection.deleteOthers]): a
 * scrollable list of every display currently loaded on the server, with a per-row Powered / Loop
 * toggle and Delete button, plus a bulk "Enable all" / "Disable all" action. Unlike the per-display
 * menu, every row-level action here bypasses the usual physical-proximity check server-side -- this
 * screen manages the whole server, not just nearby displays.
 *
 * The whole screen is simply rebuilt (via [handle]) every time a fresh [AdminDisplayList] arrives --
 * on open, and again after every action the admin takes -- rather than patching individual widgets
 * in place: simpler, and the list is small enough that losing the scroll position across a refresh
 * is a non-issue.
 */
class AdminScreen private constructor(
    private val displays: List<AdminDisplaySummary>,
) : UiScreenBase(ClientMessage.UI_ADMIN_TITLE.component()) {

    private class Row(
        val summary: AdminDisplaySummary,
        val powered: ToggleSwitch,
        val loop: ToggleSwitch,
        val delete: IconButton,
    ) {
        /**
         * The row's one-line label, built once. [summary] is an immutable snapshot and the whole
         * screen is rebuilt whenever a fresh listing arrives, so this can never go stale.
         */
        val text: String = buildString {
            append(summary.ownerName.ifBlank { "?" })
            append("  •  ")
            append(summary.world)
            append(" (").append(summary.x).append(", ").append(summary.y).append(", ")
            append(summary.z).append(")  •  ")
            append(summary.modeLabel)
            if (summary.linked) append(" (linked)")
            append("  •  ")
            append(summary.url.ifBlank { "-" })
        }

        private var trimmedWidth: Int = -1
        private var trimmedText: String = ""

        /**
         * [text] trimmed to [maxW] pixels, memoized on the width it was computed for.
         *
         * [UiText.trim] walks the label a code point at a time and re-measures the whole prefix at
         * each step, so its cost grows with the square of the label length -- and these are among
         * the longest labels in the UI (owner, world, coordinates, mode and URL). Recomputing that
         * for every visible row on every frame, when neither the text nor the width has changed,
         * was pure waste; it now only runs when the row is first drawn or the panel is resized.
         */
        fun trimmed(font: Font, maxW: Int): String {
            if (trimmedWidth != maxW) {
                trimmedText = UiText.trim(font, text, maxW)
                trimmedWidth = maxW
            }
            return trimmedText
        }
    }

    private val rows: List<Row> = displays.map { d ->
        Row(
            summary = d,
            powered = addUi(ToggleSwitch(
                value = { d.powered },
                onToggle = { send(AdminSetPowered(d.id, it)) },
            )),
            loop = addUi(ToggleSwitch(
                value = { d.loop },
                onToggle = { send(AdminSetLoop(d.id, it)) },
            )),
            delete = addUi(IconButton(
                icon = { IconButton.modIcon("delete") },
                sprites = IconButton.RED_SPRITES,
            ) { send(AdminDeleteDisplay(d.id)) }),
        )
    }

    private val enableAllButton = addUi(
        TextButton(ClientMessage.UI_ADMIN_ENABLE_ALL) { send(AdminSetAllPowered(true)) }
    )
    private val disableAllButton = addUi(
        TextButton(ClientMessage.UI_ADMIN_DISABLE_ALL) { send(AdminSetAllPowered(false)) }
    )

    private var scrollOffset: Int = 0
    private var viewportTop: Int = 0
    private var viewportBottom: Int = 0

    override fun minContentSize(): Pair<Int, Int> = MIN_CONTENT_W to MIN_CONTENT_H

    override fun drawScreen(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        drawScreenBackground(g)
        val f = Minecraft.getInstance().font

        val panel = UiRect(
            UiTheme.SCREEN_PADDING, UiTheme.SCREEN_PADDING,
            width - UiTheme.SCREEN_PADDING * 2, height - UiTheme.SCREEN_PADDING * 2,
        )
        g.drawPanel(f, panel, ClientMessage.UI_ADMIN_TITLE.component().string)

        val innerX = panel.x + UiTheme.PANEL_PADDING_X
        val innerW = panel.w - UiTheme.PANEL_PADDING_X * 2
        val headerY = panel.y + UiTheme.PANEL_PADDING_Y + f.lineHeight + 6
        placeHeaderButtons(f, innerX, innerW, headerY)

        viewportTop = headerY + UiTheme.CONTROL_BUTTON + 8
        viewportBottom = panel.bottom - UiTheme.PANEL_PADDING_Y

        if (rows.isEmpty()) {
            g.drawText(f, ClientMessage.UI_ADMIN_EMPTY.component().string, innerX, viewportTop, UiTheme.TEXT_SECONDARY, false)
            drawChildren(g, mouseX, mouseY, partialTick)
            return
        }

        val viewportH = viewportBottom - viewportTop
        val contentH = rows.size * (UiTheme.ROW_H + UiTheme.ROW_GAP) - UiTheme.ROW_GAP
        val maxOff = max(0, contentH - viewportH)
        scrollOffset = scrollOffset.coerceIn(0, maxOff)

        //? if >=1.21.11 {
        g.enableScissor(innerX, viewportTop, innerX + innerW, viewportBottom)
        //?} else
        /*g.enableScissorPoseAware(innerX, viewportTop, innerX + innerW, viewportBottom)*/
        var rowY = viewportTop - scrollOffset
        for (row in rows) {
            val visible = rowY + UiTheme.ROW_H >= viewportTop && rowY <= viewportBottom
            row.powered.shown = visible
            row.loop.shown = visible
            row.delete.shown = visible
            if (visible) drawRow(g, f, row, innerX, rowY, innerW)
            rowY += UiTheme.ROW_H + UiTheme.ROW_GAP
        }
        g.disableScissor()

        if (maxOff > 0) drawScrollbar(g, innerX + innerW - 2, viewportTop, viewportBottom, maxOff)

        drawChildren(g, mouseX, mouseY, partialTick)
    }

    private fun placeHeaderButtons(f: Font, innerX: Int, innerW: Int, y: Int) {
        val btnH = UiTheme.CONTROL_BUTTON
        var x = innerX + innerW
        val disableW = disableAllButton.labelWidth(f)
        x -= disableW
        disableAllButton.place(UiRect(x, y, disableW, btnH))
        x -= 6
        val enableW = enableAllButton.labelWidth(f)
        x -= enableW
        enableAllButton.place(UiRect(x, y, enableW, btnH))
    }

    private fun drawRow(g: GuiGraphicsCompat, f: Font, row: Row, x: Int, y: Int, w: Int) {
        g.fill(x, y, x + w, y + UiTheme.ROW_H, UiTheme.ROW_BG)

        val controlsW = UiTheme.CONTROL_BUTTON * 3 + 8
        val textW = (w - controlsW - 8).coerceAtLeast(20)
        val trimmed = row.trimmed(f, textW)
        g.drawText(f, trimmed, x + 6, y + UiTheme.ROW_H / 2 - f.lineHeight / 2, UiTheme.TEXT_PRIMARY, false)

        var rightEdge = x + w
        row.delete.place(UiRect(rightEdge - UiTheme.CONTROL_BUTTON, y, UiTheme.CONTROL_BUTTON, UiTheme.ROW_H))
        rightEdge -= UiTheme.CONTROL_BUTTON + 4
        row.loop.place(UiRect(rightEdge - UiTheme.CONTROL_BUTTON, y, UiTheme.CONTROL_BUTTON, UiTheme.ROW_H))
        rightEdge -= UiTheme.CONTROL_BUTTON + 4
        row.powered.place(UiRect(rightEdge - UiTheme.CONTROL_BUTTON, y, UiTheme.CONTROL_BUTTON, UiTheme.ROW_H))
    }

    private fun drawScrollbar(g: GuiGraphicsCompat, barX: Int, top: Int, bottom: Int, maxOff: Int) {
        val viewportH = bottom - top
        g.fill(barX, top, barX + 2, bottom, UiTheme.SCROLLBAR_TRACK)
        val content = maxOff + viewportH
        val barH = max(20, (viewportH.toFloat() / content * viewportH).toInt())
        val barY = top + (scrollOffset.toFloat() / maxOff * (viewportH - barH)).toInt()
        g.fill(barX, barY, barX + 2, barY + barH, UiTheme.SCROLLBAR_THUMB)
    }

    override fun onMouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (mouseY < viewportTop || mouseY > viewportBottom) return false
        scrollOffset -= (scrollY * (UiTheme.ROW_H + UiTheme.ROW_GAP)).toInt()
        return true
    }

    private fun send(packet: DreamPacket) {
        DreamDisplaysInit.sendPacket(packet)
    }

    /**
     * A small text-labeled button -- unlike [IconButton], which always draws a centered icon, this
     * is for the "Enable all" / "Disable all" bulk actions, which read better as words than as an
     * icon. Follows the exact same version-gated click pattern as [IconButton] / [ToggleSwitch].
     */
    private class TextButton(
        private val labelKey: ClientMessage,
        private val onPress: () -> Unit,
    ) : UiWidget(emptyText()) {
        fun labelWidth(f: Font): Int = f.width(labelKey.component()) + 16

        override fun handlesWholeWidgetCursor(): Boolean = false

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
            val f = Minecraft.getInstance().font
            val bg = if (isHovered) UiTheme.CARD_BG_HOVER else UiTheme.CARD_BG
            g.fill(x, y, x + width, y + height, bg)
            g.drawOutline(UiRect(x, y, width, height), UiTheme.PANEL_BORDER)
            val label = labelKey.component().string
            g.drawText(f, label, x + (width - f.width(label)) / 2, y + (height - f.lineHeight) / 2, UiTheme.TEXT_PRIMARY, false)
            //? if >=1.21.11 {
            if (isHovered) g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
            //?}
        }
    }

    companion object {
        private const val MIN_CONTENT_W = 420
        private const val MIN_CONTENT_H = 260

        /**
         * Opens or refreshes the Admin screen with [packet]'s listing -- always rebuilds the whole
         * screen from scratch rather than patching it in place (see the class doc).
         */
        fun handle(packet: AdminDisplayList) {
            Screens.setScreen(Minecraft.getInstance(), AdminScreen(packet.displays))
        }
    }
}
