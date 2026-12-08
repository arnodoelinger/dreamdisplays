package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.platform.client.compat.minecraft.world.LevelCompat
import com.dreamdisplays.platform.client.display.placement.MovedDisplays
import com.dreamdisplays.platform.client.display.placement.toStoredDisplay
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.shared.storage.DisplayData
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import java.util.UUID

/**
 * [DisplayLoader] rules: size limits, distances, dimensions and the
 * playing-displays budget.
 */
abstract class AbstractDisplayLoader : DisplayLoader {
    protected val displays: LiveDisplays get() = LiveDisplays.current

    // A playing display keeps its place against one a few blocks nearer, so two at about the
    // same distance do not keep swapping. Popped-out and virtual displays are not counted.
    override fun overBudget(playerPos: BlockPos): Set<DisplayScreen> {
        val max = ClientState.current.config.maxActiveDisplays
        if (max <= 0) return emptySet()
        val counted = displays.getScreens().filter { !it.displayMode.isPoppedOut && !it.virtual }
        if (counted.size <= max) return emptySet()
        return counted
            .sortedBy { it.getDistanceToScreen(playerPos) + if (it.isDormant) BUDGET_HYSTERESIS_BLOCKS else 0 }
            .drop(max)
            .toSet()
    }

    override fun currentDimensionKey(): String =
        Minecraft.getInstance().level?.let(LevelCompat::dimensionId) ?: ""

    /**
     * `true` when a display [distance] blocks away still fits the
     * playing-displays budget.
     */
    protected fun fitsBudget(distance: Double, playerPos: BlockPos): Boolean {
        val max = ClientState.current.config.maxActiveDisplays
        if (max <= 0) return true
        val playing = displays.getScreens()
            .filter { !it.displayMode.isPoppedOut && !it.virtual && !it.isDormant }
            .map { it.getDistanceToScreen(playerPos) }
        return playing.size < max || distance + BUDGET_HYSTERESIS_BLOCKS < playing.max()
    }

    /**
     * `true` when a display cached in [cached] belongs to [current];
     * untagged caches match any.
     */
    protected fun sameDimension(cached: String, current: String): Boolean =
        cached.isEmpty() || cached == current

    /**
     * `true` when every side is within the supported block range.
     */
    protected fun isValidDisplaySize(width: Int, height: Int, depth: Int = 1): Boolean =
        width in 1..MAX_DISPLAY_BLOCKS && height in 1..MAX_DISPLAY_BLOCKS && depth in 1..MAX_DISPLAY_BLOCKS

    /**
     * Distance from [playerPos] to a cached display.
     */
    protected fun distanceToData(data: DisplayData, playerPos: BlockPos): Double =
        MovedDisplays.distance(data.toStoredDisplay(), playerPos)

    /**
     * Distance from [playerPos] to a display described by its announced box.
     */
    protected fun distanceToScreen(
        id: UUID, x: Int, y: Int, z: Int, width: Int, height: Int, facing: DisplayFacing, playerPos: BlockPos,
        depth: Int = 1,
    ): Double {
        val box = DisplayBox(x, y, z, width.coerceAtLeast(1), height.coerceAtLeast(1), facing, depth.coerceAtLeast(1))
        return MovedDisplays.distance(StoredDisplay(DisplayId(id), currentDimensionKey(), box), playerPos)
    }

    protected companion object {
        const val MAX_DISPLAY_BLOCKS = 256
        const val BUDGET_HYSTERESIS_BLOCKS = 4
    }
}
