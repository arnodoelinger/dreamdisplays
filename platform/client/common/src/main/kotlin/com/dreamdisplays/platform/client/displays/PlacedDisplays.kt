@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.displays

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourcePlane
import com.dreamdisplays.core.display.TransformHub
import com.dreamdisplays.shared.storage.DisplayData
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import kotlin.math.abs

/**
 * Everything the client does differently for a display that an addon has carried away
 * from its stored blocks.
 */
internal object PlacedDisplays {
    val hub: TransformHub = TransformHub()

    /**
     * A plane and listener in the display's stored space, where its blocks are,
     * for tracing sound through them.
     */
    class LocalProbe(val plane: SourcePlane, val listener: ListenerPose)

    /** A moved display hit by [pick], [distance] blocks along the ray. */
    class Pick(val screen: DisplayScreen, val distance: Double)

    /** Game-tick fraction for interpolating moving displays. */
    fun partialTick(): Float {
        val mc = Minecraft.getInstance()
        //? if >=1.21.11 {
        return mc.deltaTracker.getGameTimeDeltaPartialTick(false)
        //?} else
        /*
        //? if >=1.21.1 {
        return mc.timer.getGameTimeDeltaPartialTick(false)
        //?}
        //? if <1.21.1 {
        return mc.frameTime
        //?}
        */
    }

    /** Where [stored] is at [partialTick], or `null` when it sits at its stored blocks. */
    fun transformOf(stored: StoredDisplay, partialTick: Float = 1f): DisplayTransform? =
        if (hub.isEmpty) null else hub.transformOf(stored, partialTick)

    /**
     * Where [screen] is at [partialTick], or `null` when it sits at its stored blocks;
     * virtual displays never move.
     */
    fun screenTransform(screen: DisplayScreen, partialTick: Float = 1f): DisplayTransform? =
        if (hub.isEmpty || screen.virtual) null else hub.transformOf(screen.stored, partialTick)

    /**
     * Distance from the player block [pos] to [stored]: in whole blocks when unmoved,
     * from the block center when moved.
     */
    fun distance(stored: StoredDisplay, pos: BlockPos): Double {
        val transform = transformOf(stored) ?: return stored.box.distanceTo(pos.x, pos.y, pos.z)
        return stored.box.distanceTo(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, transform)
    }

    /** Writes the world-space bounding sphere of [screen] into [out]. */
    fun boundingSphere(screen: DisplayScreen, out: DoubleArray) {
        val transform = screenTransform(screen, partialTick())
        if (transform == null) screen.box.boundingSphere(out) else screen.box.boundingSphere(out, transform)
    }

    /** The sound source in world space for [screen] moved by [transform]. */
    fun sourcePlane(screen: DisplayScreen, transform: DisplayTransform): SourcePlane {
        val box = screen.box
        val pose = box.pose(transform)
        return SourcePlane(
            pose.centerX, pose.centerY, pose.centerZ, pose.normalX, pose.normalY, pose.normalZ,
            pose.uAxisX, pose.uAxisY, pose.uAxisZ, pose.vAxisX, pose.vAxisY, pose.vAxisZ,
            box.width * abs(widthScale(box.facing, transform)), box.height * abs(heightScale(box.facing, transform)),
        )
    }

    /**
     * The acoustic probe inputs in stored space for a moved [screen],
     * or `null` when it is not moved.
     */
    fun localProbe(screen: DisplayScreen, listener: ListenerPose): LocalProbe? {
        val transform = screenTransform(screen, partialTick()) ?: return null
        val box = screen.box
        val local = box.pose()
        val ear = transform.toLocal(listener.x, listener.y, listener.z)
        val forward = transform.inverseRotate(listener.forwardX, listener.forwardY, listener.forwardZ)
        val up = transform.inverseRotate(listener.upX, listener.upY, listener.upZ)
        return LocalProbe(
            SourcePlane(
                local.centerX, local.centerY, local.centerZ, local.normalX, local.normalY, local.normalZ,
                local.uAxisX, local.uAxisY, local.uAxisZ, local.vAxisX, local.vAxisY, local.vAxisZ,
                box.width.toDouble(), box.height.toDouble(),
            ),
            ListenerPose(ear.x, ear.y, ear.z, forward.x, forward.y, forward.z, up.x, up.y, up.z),
        )
    }

    /**
     * The nearest moved display whose front face the ray from the eye along
     * the unit [look][lookX] direction meets within [reach] blocks, or `null`.
     *
     * Unmoved displays are picked through their blocks instead.
     */
    fun pick(
        eyeX: Double, eyeY: Double, eyeZ: Double, lookX: Double, lookY: Double, lookZ: Double, reach: Double,
    ): Pick? {
        if (hub.isEmpty) return null
        var best: DisplayScreen? = null
        var bestDistance = reach
        for (screen in DisplayRegistry.getScreens()) {
            if (screen.isDormant) continue
            val transform = screenTransform(screen) ?: continue
            val distance = screen.box.raycast(eyeX, eyeY, eyeZ, lookX, lookY, lookZ, transform)
            if (distance in 0.0..bestDistance) {
                best = screen
                bestDistance = distance
            }
        }
        return best?.let { Pick(it, bestDistance) }
    }

    private fun widthScale(facing: DisplayFacing, transform: DisplayTransform): Double = when (facing) {
        DisplayFacing.EAST, DisplayFacing.WEST -> transform.scaleZ
        else -> transform.scaleX
    }

    private fun heightScale(facing: DisplayFacing, transform: DisplayTransform): Double = when (facing) {
        DisplayFacing.UP, DisplayFacing.DOWN -> transform.scaleZ
        else -> transform.scaleY
    }
}

/**
 * This cached display as stored, for transform providers and
 * distance checks before it is loaded.
 */
internal fun DisplayData.toStoredDisplay(): StoredDisplay = StoredDisplay(
    DisplayId(uuid),
    dimensionKey,
    DisplayBox(x, y, z, width.coerceAtLeast(1), height.coerceAtLeast(1), facing, depth.coerceAtLeast(1)),
)
