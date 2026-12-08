package com.dreamdisplays.platform.server.datatypes.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.platform.server.utils.RegionUtil
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.AABB
import java.util.*

/**
 * Vanilla implementation of [DisplayData], shared by `Fabric` and `NeoForge`.
 */
class VanillaDisplayData(
    override val id: UUID,
    override val ownerId: UUID,

    worldKey: String,
    pos1: BlockPos,
    pos2: BlockPos,
    width: Int,
    height: Int,
    facing: Direction,

    override val rotation: DisplayRotation = DisplayRotation.NONE,

    virtual: Boolean = false,

    override val conforming: Boolean = false,
) : BaseDisplayData(virtual) {
    var worldKey: String = worldKey; private set
    var pos1: BlockPos = pos1; private set
    var pos2: BlockPos = pos2; private set

    override var width: Int = width; private set
    override var height: Int = height; private set

    var facing: Direction = facing; private set

    private var region = RegionUtil.calculateRegion(pos1, pos2)

    var minX = region.minX; private set
    var minY = region.minY; private set
    var minZ = region.minZ; private set
    var maxX = region.maxX; private set
    var maxY = region.maxY; private set
    var maxZ = region.maxZ; private set

    override val depth: Int
        get() = when (facing) {
            Direction.NORTH, Direction.SOUTH -> maxZ - minZ + 1
            Direction.EAST, Direction.WEST -> maxX - minX + 1
            else -> maxY - minY + 1
        }.coerceAtLeast(1)

    var box: AABB = boxOf(); private set

    override var stored: StoredDisplay = storedOf(); private set
    override val displayBox: DisplayBox get() = stored.box

    /**
     * Moves and resizes the display to the area between [pos1] and [pos2] in [worldKey] facing [facing].
     */
    fun relocate(worldKey: String, pos1: BlockPos, pos2: BlockPos, facing: Direction, width: Int, height: Int) {
        this.worldKey = worldKey
        this.pos1 = pos1
        this.pos2 = pos2
        this.facing = facing
        this.width = width
        this.height = height
        region = RegionUtil.calculateRegion(pos1, pos2)
        minX = region.minX
        minY = region.minY
        minZ = region.minZ
        maxX = region.maxX
        maxY = region.maxY
        maxZ = region.maxZ
        box = boxOf()
        stored = storedOf()
    }

    private fun storedOf() = StoredDisplay(
        DisplayId(id), worldKey,
        DisplayBox.between(minX, minY, minZ, maxX, maxY, maxZ, DisplayFacing.valueOf(facing.name)),
    )

    private fun boxOf() = AABB(
        minX.toDouble(), minY.toDouble(), minZ.toDouble(),
        (maxX + 1).toDouble(), (maxY + 1).toDouble(), (maxZ + 1).toDouble(),
    )
}
