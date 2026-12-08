package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.protocol.common.packets.DisplayInfo
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.util.FacingUtil
import net.minecraft.core.BlockPos
import org.joml.Vector3i
import java.util.UUID

/**
 * Turns server announcements and player movement into loaded, cached or
 * budget-limited displays.
 */
interface DisplayLoader {
    /**
     * Creates or updates a display from a server [packet], within
     * render distance and size limits.
     */
    fun handleInfoPacket(packet: DisplayInfo)

    /**
     * Builds, registers and starts a new [DisplayScreen].
     */
    fun createScreen(
        uuid: UUID, ownerUuid: UUID, pos: Vector3i, facingUtil: FacingUtil,
        width: Int, height: Int, code: String, lang: String,
        mode: PlaybackMode, qualityCap: Int, rotation: DisplayRotation = DisplayRotation.NONE,
        dimensionKey: String = currentDimensionKey(),
        depth: Int = 1, conforming: Boolean = false,
    )

    /**
     * Loads the cached displays that came into range of [playerPos].
     */
    fun restoreVisibleUnloadedScreens(playerPos: BlockPos)

    /**
     * The displays past the "max playing displays" setting: all but
     * the nearest to [playerPos].
     */
    fun overBudget(playerPos: BlockPos): Set<DisplayScreen>

    /**
     * The current level's dimension id, or an empty string outside a level.
     */
    fun currentDimensionKey(): String

    companion object {
        val current: DisplayLoader get() = DreamServices.registry.get(ServiceKeys.DISPLAY_LOADER)
    }
}
