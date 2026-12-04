package com.dreamdisplays.platform.client.feature.pip

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.overlay.Overlay
import com.dreamdisplays.core.overlay.OverlayEvent
import com.dreamdisplays.core.overlay.OverlayRenderContext
import com.dreamdisplays.core.overlay.PipAnchor
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.MinecraftOverlayRenderContext
import com.dreamdisplays.platform.client.ui.PipOverlay
import net.minecraft.client.Minecraft

/**
 * [PipOverlays] list with anchor allocation, rendering and topmost-first
 * event dispatch.
 */
abstract class AbstractPipOverlays : PipOverlays {
    protected val overlays = mutableListOf<PipOverlay>()

    override val isEmpty: Boolean get() = overlays.isEmpty()

    override fun add(overlay: PipOverlay): Boolean {
        val open = overlays.filter { !it.closing }
        if (open.size >= PipAnchor.entries.size) return false
        val taken = open.map { it.anchor }.toSet()
        if (overlay.anchor in taken) {
            overlay.anchor = PipAnchor.entries.firstOrNull { it !in taken } ?: return false
        }
        overlays.add(overlay)
        return true
    }

    override fun remove(ds: DisplayScreen) {
        overlays.filter { it.displayScreen === ds }.forEach { it.startClose() }
    }

    override fun canUseAnchor(overlay: PipOverlay, anchor: PipAnchor): Boolean =
        overlays.none { it !== overlay && it.anchor == anchor && !it.isDragging }

    override fun renderAll(mc: Minecraft, graphics: GuiGraphicsCompat, mouseX: Int, mouseY: Int, leftPressed: Boolean, partialTick: Float) {
        val iter = overlays.iterator()
        while (iter.hasNext()) {
            val overlay = iter.next()
            overlay.uploadFrame()
            if (!overlay.render(mc, graphics, mouseX, mouseY, leftPressed, partialTick)) iter.remove()
        }
    }

    override fun renderAll(context: OverlayRenderContext) {
        val ctx = context as? MinecraftOverlayRenderContext ?: return
        renderAll(ctx.mc, ctx.graphics, ctx.mouseX, ctx.mouseY, ctx.leftPressed, ctx.partialTick)
    }

    override fun clear() {
        val mc = Minecraft.getInstance()
        overlays.forEach { it.cleanup(mc) }
        overlays.clear()
    }

    override fun closePip(displayId: DisplayId) {
        overlays.filter { it.displayId == displayId }.forEach { it.startClose() }
    }

    override fun closeAll() {
        overlays.forEach { it.startClose() }
    }

    override fun getOverlay(displayId: DisplayId): Overlay? = overlays.firstOrNull { it.displayId == displayId }

    override fun listOverlays(): List<Overlay> = overlays.toList()

    override fun dispatchEvent(event: OverlayEvent, atX: Float, atY: Float): Boolean {
        for (i in overlays.indices.reversed()) {
            val overlay = overlays[i]
            if (overlay.bounds.contains(atX, atY) && overlay.onEvent(event)) return true
        }
        return false
    }
}
