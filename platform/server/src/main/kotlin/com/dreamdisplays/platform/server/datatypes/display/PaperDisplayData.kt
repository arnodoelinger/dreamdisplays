package com.dreamdisplays.platform.server.datatypes.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.platform.server.utils.RegionUtil
import io.github.arnodoelinger.platformweaver.PaperOnly
import org.bukkit.Location
import org.bukkit.block.BlockFace
import org.bukkit.util.BoundingBox
import org.jspecify.annotations.NullMarked
import java.util.*

/**
 * Data class representing a display in the Minecraft world.
 */
@PaperOnly
@NullMarked
class PaperDisplayData(
    override val id: UUID,
    override val ownerId: UUID,

    pos1: Location,
    pos2: Location,
    width: Int,
    height: Int,
    facing: BlockFace = BlockFace.NORTH,

    override val rotation: DisplayRotation = DisplayRotation.NONE,

    virtual: Boolean = false,

    override val conforming: Boolean = false,
) : BaseDisplayData(virtual) {
    var pos1: Location = pos1; private set
    var pos2: Location = pos2; private set

    override var width: Int = width; private set
    override var height: Int = height; private set

    private var region = RegionUtil.calculateRegion(pos1, pos2)

    var facing: BlockFace = facing; private set
    var box: BoundingBox = boxOf(region); private set

    override val depth: Int
        get() = when (facing) {
            BlockFace.NORTH, BlockFace.SOUTH -> (box.maxZ - box.minZ).toInt()
            BlockFace.EAST, BlockFace.WEST -> (box.maxX - box.minX).toInt()
            else -> (box.maxY - box.minY).toInt()
        }.coerceAtLeast(1)

    override var stored: StoredDisplay = storedOf(); private set

    override val displayBox: DisplayBox get() = stored.box

    /**
     * Moves and resizes the display to the area between [pos1] and [pos2] facing [facing].
     */
    fun relocate(pos1: Location, pos2: Location, facing: BlockFace, width: Int, height: Int) {
        this.pos1 = pos1
        this.pos2 = pos2
        this.facing = facing
        this.width = width
        this.height = height
        region = RegionUtil.calculateRegion(pos1, pos2)
        box = boxOf(region)
        stored = storedOf()
    }

    private fun storedOf() = StoredDisplay(
        DisplayId(id), pos1.world?.name.orEmpty(),
        DisplayBox.between(
            region.minX, region.minY, region.minZ, region.maxX, region.maxY, region.maxZ,
            runCatching { DisplayFacing.valueOf(facing.name) }.getOrDefault(DisplayFacing.NORTH),
        ),
    )

    private companion object {
        fun boxOf(region: RegionUtil.RegionData) = BoundingBox(
            region.minX.toDouble(), region.minY.toDouble(), region.minZ.toDouble(),
            (region.maxX + 1).toDouble(), (region.maxY + 1).toDouble(), (region.maxZ + 1).toDouble(),
        )
    }
}
