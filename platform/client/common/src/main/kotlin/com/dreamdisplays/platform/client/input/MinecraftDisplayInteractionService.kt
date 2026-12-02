package com.dreamdisplays.platform.client.input

import com.dreamdisplays.core.input.DisplayInteractionService
import com.dreamdisplays.core.input.DisplayInteraction
import com.dreamdisplays.core.input.RaycastResult

import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.platform.client.displays.DisplayRegistry
import com.dreamdisplays.platform.client.displays.PlacedDisplays
import com.dreamdisplays.platform.client.utils.RayCastingUtil
import net.minecraft.client.Minecraft
import net.minecraft.core.Direction
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import java.util.concurrent.CopyOnWriteArrayList

/** Minecraft-backed display interaction service via ray-casting from the player's eye. */
object MinecraftDisplayInteractionService : DisplayInteractionService {
    private val listeners = CopyOnWriteArrayList<(DisplayInteraction) -> Unit>()

    private const val MAX_REACH: Double = 64.0
    private const val SAME_FACE_SLACK: Double = 0.1

    override fun raycast(): RaycastResult {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return RaycastResult.Miss
        val eye = player.getEyePosition(1.0f)
        val hit = RayCastingUtil.rCBlock(MAX_REACH)
        val screen = hit?.let { block ->
            DisplayRegistry.getScreens().firstOrNull {
                it.isInScreen(block.blockPos) && block.direction == it.facing.toDirection()
            }
        }
        if (hit != null && screen != null) {
            val loc = hit.location
            return RaycastResult.Hit(
                displayId = DisplayId(screen.uuid),
                hitX = loc.x,
                hitY = loc.y,
                hitZ = loc.z,
                distanceSq = eye.distanceToSqr(loc),
            )
        }
        val look = player.getViewVector(1.0f)
        return pickMoved(eye, look, hit) ?: RaycastResult.Miss
    }

    private fun pickMoved(eye: Vec3, look: Vec3, hit: BlockHitResult?): RaycastResult.Hit? {
        val blocked = hit?.let { eye.distanceTo(it.location) } ?: MAX_REACH
        if (blocked > MAX_REACH + 1) return null
        val picked = PlacedDisplays.pick(eye.x, eye.y, eye.z, look.x, look.y, look.z, blocked + SAME_FACE_SLACK)
            ?: return null
        val distance = picked.distance
        return RaycastResult.Hit(
            displayId = DisplayId(picked.screen.uuid),
            hitX = eye.x + look.x * distance,
            hitY = eye.y + look.y * distance,
            hitZ = eye.z + look.z * distance,
            distanceSq = distance * distance,
        )
    }

    override fun getCurrentTarget(): RaycastResult.Hit? = raycast() as? RaycastResult.Hit

    private fun DisplayFacing.toDirection(): Direction = when (this) {
        DisplayFacing.NORTH -> Direction.NORTH
        DisplayFacing.EAST -> Direction.EAST
        DisplayFacing.SOUTH -> Direction.SOUTH
        DisplayFacing.WEST -> Direction.WEST
        DisplayFacing.UP -> Direction.UP
        DisplayFacing.DOWN -> Direction.DOWN
    }

    override fun on(listener: (DisplayInteraction) -> Unit): AutoCloseable {
        listeners += listener
        return AutoCloseable { listeners -= listener }
    }

    override fun emit(interaction: DisplayInteraction) {
        listeners.forEach { it(interaction) }
    }
}
