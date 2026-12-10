package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.source.MediaSource
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.display.acceptedCustomData
import com.dreamdisplays.core.protocol.common.packets.DisplayInfo
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.storage.DisplayStorage
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.shared.storage.DisplayData
import com.dreamdisplays.util.FacingUtil
import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import org.joml.Vector3i
import org.slf4j.LoggerFactory
import java.util.UUID

/**
 * [DisplayLoader] that builds [DisplayScreen]s and caches the out-of-range
 * ones in [LiveDisplays].
 */
class DefaultDisplayLoader : AbstractDisplayLoader() {
    private val logger = LoggerFactory.getLogger(javaClass)

    override fun handleInfoPacket(packet: DisplayInfo) {
        if (!ClientState.current.displaysEnabled) return
        if (!isValidDisplaySize(packet.width, packet.height, packet.depth)) {
            logger.warn("Ignoring display ${packet.id}: invalid size ${packet.width} x ${packet.height} x ${packet.depth}.")
            return
        }

        displays.screens[packet.id]?.let {
            displays.markReconfirmed(packet.id)
            it.updateData(packet)
            displays.recordScreen(it)
            return
        }

        val facing = FacingUtil.fromPacket(packet.facing.toByte())
        val mode = if (packet.mode == PlaybackMode.LOCAL.wire && packet.isSync) {
            PlaybackMode.SYNCED
        } else {
            PlaybackMode.fromWire(packet.mode)
        }
        val renderDistance = DisplayScreen.clientRenderDistanceBlocks()

        if (!packet.forced && !packet.virtual) {
            Minecraft.getInstance().player?.let { player ->
                val dist = distanceToScreen(
                    packet.id, packet.x, packet.y, packet.z,
                    packet.width, packet.height, facing.toDisplayFacing(),
                    player.blockPosition(), packet.depth,
                )
                if (dist > renderDistance || !fitsBudget(dist, player.blockPosition())) {
                    cacheUnloadedDisplay(packet, facing, mode, currentDimensionKey())
                    return
                }
            }
        }

        DreamServices.registry.getOrNull(CoreServices.RESOLVER_REGISTRY)?.prefetch(MediaSource.from(packet.url))
        displays.unloadedScreens.remove(packet.id)

        createScreen(
            packet.id, packet.ownerId, Vector3i(packet.x, packet.y, packet.z), facing,
            packet.width, packet.height, packet.url, packet.lang,
            mode, packet.qualityCap, DisplayRotation.fromQuarterTurns(packet.rotation),
            currentDimensionKey(), packet.depth, packet.conforming,
        )
        displays.screens[packet.id]?.let {
            it.virtual = packet.virtual
            it.customData = acceptedCustomData(packet)
            it.powered = packet.powered
        }
    }

    override fun createScreen(
        uuid: UUID, ownerUuid: UUID, pos: Vector3i, facingUtil: FacingUtil,
        width: Int, height: Int, code: String, lang: String,
        mode: PlaybackMode, qualityCap: Int, rotation: DisplayRotation,
        dimensionKey: String,
        depth: Int, conforming: Boolean,
    ) {
        val displayScreen = DisplayScreen(
            pos.x(), pos.y(), pos.z(), uuid, ownerUuid, facingUtil.toDisplayFacing(),
            width, height, mode, qualityCap, rotation, dimensionKey,
            depth.coerceAtLeast(1), conforming,
        )

        displayScreen.createTexture()
        displays.registerScreen(displayScreen)
        if (code != "") displayScreen.loadVideo(code, lang)

        if (Stores.settings.getSettings(uuid, DisplayScreen.defaultVolume()).pipOpen) {
            displayScreen.activatePipMode()
        }
    }

    override fun restoreVisibleUnloadedScreens(playerPos: BlockPos) {
        val dimensionKey = currentDimensionKey()
        val renderDistance = DisplayScreen.clientRenderDistanceBlocks()
        displays.unloadedScreens.values
            .filter { sameDimension(it.dimensionKey, dimensionKey) && distanceToData(it, playerPos) <= renderDistance }
            .sortedBy { distanceToData(it, playerPos) }
            .forEach { data ->
                if (!fitsBudget(distanceToData(data, playerPos), playerPos)) return@forEach
                displays.unloadedScreens.remove(data.uuid)
                restoreScreen(data)
            }
    }

    private fun cacheUnloadedDisplay(
        packet: DisplayInfo, facing: FacingUtil, mode: PlaybackMode, dimensionKey: String,
    ) {
        val settings = Stores.settings.getSettings(packet.id, DisplayScreen.defaultVolume())
        displays.unloadedScreens[packet.id] = DisplayData(
            uuid = packet.id,
            x = packet.x, y = packet.y, z = packet.z,
            facing = facing.toDisplayFacing(),
            width = packet.width, height = packet.height,
            depth = packet.depth, conforming = packet.conforming,
            videoUrl = packet.url, lang = packet.lang,
            volume = settings.volume, quality = settings.quality, brightness = settings.brightness,
            muted = settings.muted, mode = mode, ownerUuid = packet.ownerId,
            currentTimeNanos = settings.savedTimeNanos,
            rotation = DisplayRotation.fromQuarterTurns(packet.rotation).quarterTurns,
            qualityCap = packet.qualityCap,
            dimensionKey = dimensionKey,
        )
    }

    private fun restoreScreen(data: DisplayData) {
        if (!isValidDisplaySize(data.width, data.height, data.depth)) {
            logger.warn("Skipping cached display ${data.uuid}: invalid size ${data.width} x ${data.height} x ${data.depth}.")
            DisplayStorage.removeDisplay(data.uuid)
            return
        }

        val displayScreen = DisplayScreen(
            data.x, data.y, data.z, data.uuid, data.ownerUuid, data.facing,
            data.width, data.height, data.mode ?: PlaybackMode.LOCAL,
            qualityCap = data.qualityCap, rotation = DisplayRotation.fromQuarterTurns(data.rotation),
            dimensionKey = data.dimensionKey.ifEmpty { currentDimensionKey() },
            depth = data.depth.coerceAtLeast(1), conforming = data.conforming,
        )
        displayScreen.savedTimeNanos = data.currentTimeNanos
        displayScreen.volume = data.volume
        displayScreen.quality = VideoQuality.parse(data.quality)
        displayScreen.brightness = data.brightness
        displayScreen.muted = data.muted

        displayScreen.createTexture()
        displays.screens[displayScreen.uuid] = displayScreen
        displays.recordScreen(displayScreen)

        if (data.videoUrl.isNotEmpty()) {
            displayScreen.loadVideo(data.videoUrl, data.lang)
        }
    }
}
