package com.dreamdisplays.platform.client.render.screen.visibility

import com.dreamdisplays.platform.client.compat.render.view.forEachVisibleSection
import com.dreamdisplays.platform.client.displays.DisplayScreen
import com.dreamdisplays.platform.client.render.backend.SodiumCompat
import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.core.SectionPos
import net.minecraft.world.phys.Vec3
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/**
 * Hides displays whose terrain sections the renderer culled.
 *
 * A hidden display is neither drawn nor uploaded.
 */
internal object OcclusionTest : VisibilityTest {
    private val sections = LongOpenHashSet()
    private var sectionsState = SECTIONS_UNREAD
    private var camX = 0
    private var camY = 0
    private var camZ = 0
    private var reach = 0

    private const val PAD = 1
    private const val EDGE_MARGIN = 2
    private const val SECTIONS_UNREAD = 0
    private const val SECTIONS_READ = 1
    private const val SECTIONS_UNKNOWN = 2

    override fun begin(camera: Camera, cameraPos: Vec3) {
        sectionsState = SECTIONS_UNREAD
        camX = floor(cameraPos.x).toInt() shr 4
        camY = floor(cameraPos.y).toInt() shr 4
        camZ = floor(cameraPos.z).toInt() shr 4
        reach = Minecraft.getInstance().options.effectiveRenderDistance - EDGE_MARGIN
    }

    override fun isVisible(screen: DisplayScreen, sphere: DoubleArray, transformed: Boolean): Boolean {
        if (transformed || screen.virtual) return true
        val level = Minecraft.getInstance().level ?: return true
        val box = screen.box
        val x0 = box.minX - PAD
        val y0 = box.minY - PAD
        val z0 = box.minZ - PAD
        val x1 = box.maxX + PAD
        val y1 = box.maxY + PAD
        val z1 = box.maxZ + PAD
        if (level.isOutsideBuildHeight(y0) || level.isOutsideBuildHeight(y1)) return true

        val sx0 = x0 shr 4
        val sy0 = y0 shr 4
        val sz0 = z0 shr 4
        val sx1 = x1 shr 4
        val sy1 = y1 shr 4
        val sz1 = z1 shr 4
        if (max(abs(sx0 - camX), abs(sx1 - camX)) > reach || max(abs(sz0 - camZ), abs(sz1 - camZ)) > reach) return true
        if (camX in sx0..sx1 && camY in sy0..sy1 && camZ in sz0..sz1) return true

        SodiumCompat.isBoxVisible(
            x0.toDouble(), y0.toDouble(), z0.toDouble(), x1 + 1.0, y1 + 1.0, z1 + 1.0,
        )?.let { return it }

        if (!readSections()) return true
        for (sx in sx0..sx1) for (sy in sy0..sy1) for (sz in sz0..sz1) {
            if (sections.contains(SectionPos.asLong(sx, sy, sz))) return true
        }
        return false
    }

    private fun readSections(): Boolean {
        if (sectionsState == SECTIONS_UNREAD) {
            sections.clear()
            sectionsState = if (forEachVisibleSection { sections.add(it) }) SECTIONS_READ else SECTIONS_UNKNOWN
        }
        return sectionsState == SECTIONS_READ
    }
}
