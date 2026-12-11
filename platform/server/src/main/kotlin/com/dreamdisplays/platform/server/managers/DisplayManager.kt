package com.dreamdisplays.platform.server.managers

import com.dreamdisplays.core.server.managers.ReportThrottle
import com.dreamdisplays.core.server.managers.DisplayProximityIndex
import com.dreamdisplays.core.server.managers.ActionThrottle

import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.platform.server.PaperServer.Companion.config
import com.dreamdisplays.platform.server.PaperServer.Companion.getInstance
import com.dreamdisplays.platform.server.PaperSurfaces
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.VanillaSurfaces
import com.dreamdisplays.platform.server.api.ServerApiHost
import com.dreamdisplays.platform.server.baseMaterial
import com.dreamdisplays.platform.server.baseMaterialId
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.platform.server.datatypes.selection.PaperSelectionData
import com.dreamdisplays.platform.server.datatypes.selection.VanillaSelectionData
import com.dreamdisplays.platform.server.meta.Scheduler
import com.dreamdisplays.platform.server.meta.Scheduler.runAsync
import com.dreamdisplays.platform.server.meta.Scheduler.runSync
import com.dreamdisplays.core.server.meta.ServerCoroutines
import com.dreamdisplays.platform.server.playback.FullscreenBroadcastManager
import com.dreamdisplays.platform.server.playback.PipPinManager
import com.dreamdisplays.platform.server.playback.ScheduledPlaybackManager
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.playback.WatchPartyManager
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.platform.server.utils.PlatformUtil
import com.dreamdisplays.platform.server.utils.RegionUtil
import com.dreamdisplays.platform.server.utils.WorldGuardRegions
import com.dreamdisplays.platform.server.utils.ReporterUtil
import com.dreamdisplays.platform.server.utils.net.PacketUtil
import com.dreamdisplays.platform.server.utils.net.PaperV2Networking
import com.dreamdisplays.core.server.utils.net.V2PlayerTracker
import com.dreamdisplays.platform.server.utils.net.VanillaPacketUtil
import io.github.arnodoelinger.platformweaver.PaperOnly
import kotlinx.coroutines.launch
import net.minecraft.core.BlockPos
//? if >=1.19.3 {
import net.minecraft.core.registries.BuiltInRegistries
//?} else
/*import net.minecraft.core.Registry as BuiltInRegistries*/
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import org.bukkit.Bukkit
import org.bukkit.Bukkit.getOfflinePlayer
import org.bukkit.Location
import org.bukkit.entity.Player
import org.bukkit.util.BoundingBox
import org.jspecify.annotations.NullMarked
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Consumer

/**
 * Manages all displays on the server. Handles registration, deletion, overlap detection,
 * receiver lookup, and report rate-limiting.
 */
@NullMarked
object DisplayManager {
    private val displays: MutableMap<UUID, DisplayData> = ConcurrentHashMap()
    private val reportThrottle = ReportThrottle()
    private val reportPlayerThrottle = ActionThrottle()
    private val proximityIndex = DisplayProximityIndex()

    private const val REPORT_PLAYER_COOLDOWN_MS = 10_000L

    /**
     * @return the display registered under [id], or `null` if none exists.
     */
    @JvmStatic
    fun getDisplayData(id: UUID?): DisplayData? = displays[id]

    /**
     * @return a snapshot list of all currently registered displays.
     */
    fun getDisplays(): List<DisplayData> = displays.values.toList()

    /**
     * @return how many distinct Sync Groups [ownerId] currently participates in.
     *
     * Counts *pairs*, not linked displays. Linking sets `linkedTo` on both ends, so counting
     * endpoints would charge an owner twice for a group they own outright -- making a configured
     * allowance of 2 yield a single group. Pairing each link with its sibling under a canonical
     * (ordered) key collapses the two ends of one group into a single entry, while a group shared
     * with another owner still counts once for each of them.
     */
    fun syncGroupCountFor(ownerId: UUID): Int =
        getDisplays()
            .asSequence()
            .filter { it.ownerId == ownerId }
            .mapNotNull { display ->
                display.linkedTo?.let { siblingId ->
                    if (display.id < siblingId) display.id to siblingId else siblingId to display.id
                }
            }
            .distinct()
            .count()

    /**
     * @return a number of displays currently owned by [ownerId], across every
     * registered display.
     */
    fun countOwnedBy(ownerId: UUID): Int = displays.values.count { it.ownerId == ownerId }

    /**
     * Resolves [idOrPrefix] against every registered display: an exact ID
     * match first, then an exact case-insensitive name match.
     */
    fun resolveByIdOrPrefix(idOrPrefix: String): DisplayData? {
        runCatching { UUID.fromString(idOrPrefix) }.getOrNull()?.let { exact ->
            getDisplayData(exact)?.let { return it }
        }
        displays.values.firstOrNull { it.name.equals(idOrPrefix, ignoreCase = true) }?.let { return it }
        if (idOrPrefix.length < 4) return null
        val matches = displays.values.filter { it.id.toString().startsWith(idOrPrefix, ignoreCase = true) }
        return matches.singleOrNull()
    }

    /**
     * `true` when another display (not [excludeId]) already carries [name],
     * case-insensitively.
     */
    fun isNameTaken(name: String, excludeId: UUID): Boolean =
        displays.values.any { it.id != excludeId && it.name.equals(name, ignoreCase = true) }

    /**
     * Bulk-registers displays loaded from storage without sending any updates.
     */
    fun register(list: List<DisplayData>) {
        list.forEach { displays[it.id] = it }
    }

    /**
     * Removes the display referenced by [id], if it exists.
     */
    @PaperOnly
    @JvmStatic
    fun delete(id: UUID) {
        val data = displays[id] as? PaperDisplayData ?: return
        delete(data)
    }

    /**
     * @return the first display whose bounding box contains [location], or `null`.
     */
    @PaperOnly
    fun isContains(location: Location): PaperDisplayData? {
        return displays.values.filterIsInstance<PaperDisplayData>().firstOrNull { d ->
            d.pos1.world == location.world && d.box.contains(location.toVector())
        }
    }

    /**
     * @return `true` if the selection [data] intersects any existing display.
     */
    @PaperOnly
    fun isOverlaps(data: PaperSelectionData): Boolean {
        val pos1 = data.pos1 ?: return false
        val pos2 = data.pos2 ?: return false
        val selWorld = pos1.world
        val region = RegionUtil.calculateRegion(pos1, pos2)
        val box = BoundingBox(
            region.minX.toDouble(), region.minY.toDouble(), region.minZ.toDouble(),
            (region.maxX + 1).toDouble(), (region.maxY + 1).toDouble(), (region.maxZ + 1).toDouble(),
        )
        return displays.values.filterIsInstance<PaperDisplayData>().any { d ->
            d.pos1.world == selWorld && box.overlaps(d.box)
        }
    }

    /**
     * `true` when [a] and [b] are in the same world and sit immediately next
     * to each other (see [DisplayBox.isAdjacentTo]). This is what Sync
     * Groups require of a link.
     */
    @PaperOnly
    fun areAdjacent(a: PaperDisplayData, b: PaperDisplayData): Boolean =
        a.pos1.world == b.pos1.world && a.displayBox.isAdjacentTo(b.displayBox)

    /**
     * Registers a new display, persists it, and broadcasts an update to
     * nearby players.
     */
    @PaperOnly
    fun register(data: PaperDisplayData) {
        displays[data.id] = data
        runAsync { getInstance().storage.saveDisplay(data) }
        broadcastUpdate(data)
        ServerApiHost.current?.created(data)
    }

    /**
     * @return the players currently in range of [display] in its world.
     */
    @PaperOnly
    fun getReceivers(display: PaperDisplayData): List<Player> =
        display.pos1.world?.players?.filter { it.isInRange(display) } ?: []

    /**
     * `true` if [player] is currently within render range of [display].
     */
    @PaperOnly
    fun isPlayerInRange(player: Player, display: PaperDisplayData): Boolean = player.isInRange(display)

    /**
     * Removes [playerId] from the cached `Folia` proximity index.
     */
    @PaperOnly
    fun forgetNearbyPlayer(playerId: UUID) = proximityIndex.forgetPlayer(playerId)

    /**
     * Cached nearby player ids for `Folia` global coordinators that
     * cannot read entity locations directly.
     */
    @PaperOnly
    fun getTrackedNearbyPlayerIds(display: PaperDisplayData): List<UUID> =
        proximityIndex.trackedNearbyPlayerIds(display.id)

    /**
     * Sends a `DisplayInfo` packet describing [display] to the given [players].
     */
    @PaperOnly
    fun sendUpdate(display: PaperDisplayData, players: List<Player>, forced: Boolean = false) {
        PacketUtil.sendDisplayInfo(
            players,
            display.id, display.ownerId, display.box.min, display.width, display.height,
            display.url, display.lang, display.facing, display.isSync, display.isLocked,
            display.access, display.loop, display.audioRange ?: -1, display.mode, display.qualityCap, display.rotation,
            virtual = display.virtual, forced = forced,
            scheduledStartEpochMillis = display.scheduledStart?.toEpochMilliseconds() ?: 0,
            scheduledAction = display.scheduledAction?.wire ?: -1,
            inRegion = WorldGuardRegions.isProtectedTerritory(display.pos1),
            isRegionMember = { WorldGuardRegions.isRegionMember(it, display.pos1) },
            depth = display.depth, conforming = display.conforming,
            customData = display.customData.toMap(),
            powered = display.powered,
        )
    }

    /**
     * Forgets what the proximity index knew about [display]:
     * it is somewhere else now.
     */
    @PaperOnly
    fun onMoved(display: PaperDisplayData) {
        proximityIndex.forgetDisplay(display.id)
    }

    /**
     * Broadcasts [display]'s current info through the appropriate
     * `Paper` / `Folia` player scheduler path.
     */
    @PaperOnly
    fun broadcastUpdate(display: PaperDisplayData) {
        if (PlatformUtil.isFolia) {
            Scheduler.forEachTrackedPlayer { player ->
                if (player.isInRange(display)) sendUpdate(display, [player])
            }
        } else {
            sendUpdate(display, getReceivers(display))
        }
    }

    /**
     * Broadcasts a display delete packet through the appropriate
     * `Paper` / `Folia` player scheduler path.
     */
    @PaperOnly
    fun broadcastDelete(display: PaperDisplayData) {
        if (PlatformUtil.isFolia) {
            Scheduler.forEachTrackedPlayer { player ->
                if (player.isInRange(display)) PacketUtil.sendDelete([player], display.id)
            }
        } else {
            PacketUtil.sendDelete(getReceivers(display), display.id)
        }
    }

    /**
     * Refreshes all displays visible to every tracked player through
     * each player's entity scheduler.
     */
    @PaperOnly
    fun updateAllDisplaysForTrackedPlayers() {
        Scheduler.forEachTrackedPlayer { player ->
            val visible = displays.values.filterIsInstance<PaperDisplayData>()
                .filter { player.isInRange(it) }
            proximityIndex.update(player.uniqueId, visible.mapTo(mutableSetOf()) { it.id })
            visible.forEach { display -> sendUpdate(display, [player]) }
        }
    }

    /**
     * Sends a v2 packet to tracked nearby v2 players, evaluating
     * each location on that player's entity thread.
     */
    @PaperOnly
    fun sendV2ToTrackedNearbyPlayers(display: PaperDisplayData, packet: DreamPacket) {
        Scheduler.forEachTrackedPlayer { player ->
            if (V2PlayerTracker.isV2(player.uniqueId) && player.isInRange(display)) {
                PaperV2Networking.send([player], packet)
            }
        }
    }

    /**
     * Sends a refresh packet for every display to in-range players in
     * their respective worlds.
     */
    @PaperOnly
    fun updateAllDisplays() {
        val papers = displays.values.filterIsInstance<PaperDisplayData>()
        val playersByWorld = papers.mapNotNull { it.pos1.world }.distinct()
            .associateWith { it.players.toMutableList() }

        papers.forEach { display ->
            val world = display.pos1.world ?: return@forEach
            val worldPlayers = playersByWorld[world] ?: mutableListOf()
            val receivers = worldPlayers.filter { it.location.isInRange(display) }
            sendUpdate(display, receivers)
        }
    }

    /**
     * Removes [displayData] from storage and the registry and notifies
     * nearby clients.
     */
    @PaperOnly
    fun delete(displayData: PaperDisplayData) {
        displayData.linkedTo?.let { siblingId ->
            (displays[siblingId] as? PaperDisplayData)?.let { sibling ->
                sibling.linkedTo = null
                runAsync { getInstance().storage.saveDisplay(sibling) }
                broadcastUpdate(sibling)
            }
        }
        runAsync { getInstance().storage.deleteDisplay(displayData) }
        broadcastDelete(displayData)
        TimelineManager.remove(displayData.id)
        WatchPartyManager.remove(displayData.id)
        FullscreenBroadcastManager.onDisplayRemoved(displayData.id)
        PipPinManager.onDisplayRemoved(displayData.id)
        displays.remove(displayData.id)
        proximityIndex.forgetDisplay(displayData.id)
        ServerApiHost.current?.removed(displayData)
    }

    /**
     * Posts a report about display [id] to the configured webhook,
     * respecting per-display cooldown and informing [player] about
     * the outcome.
     */
    @PaperOnly
    @JvmStatic
    fun report(id: UUID, player: Player) {
        val displayData = displays[id] as? PaperDisplayData ?: return
        if (!isPlayerInRange(player, displayData)) return

        if (reportThrottle.isThrottled(id, player.uniqueId, config.settings.reportCooldown) ||
            !reportPlayerThrottle.tryAcquire(player.uniqueId, REPORT_PLAYER_COOLDOWN_MS)
        ) {
            ServerMessage.REPORT_TOO_QUICKLY.sendTo(player)
            return
        }

        runAsync {
            if (config.settings.webhookUrl.isEmpty()) return@runAsync

            runCatching {
                ReporterUtil.sendReport(
                    displayData.pos1, displayData.url, displayData.id, player,
                    config.settings.webhookUrl, getOfflinePlayer(displayData.ownerId).name,
                )
            }.onSuccess {
                runSync { ServerMessage.REPORT_SENT.sendTo(player) }
            }.onFailure { e ->
                getInstance().logger.warning("Exception while sending report: ${e.message}")
                runSync { ServerMessage.REPORT_FAILED.sendTo(player) }
            }
        }
    }

    /**
     * Invokes [saveDisplay] for every currently registered display
     * (used by storage flush).
     */
    @PaperOnly
    fun save(saveDisplay: Consumer<PaperDisplayData>) {
        displays.values.filterIsInstance<PaperDisplayData>().forEach(saveDisplay)
    }

    /**
     * Scans every display's bounding box for the configured base material;
     * displays with none are removed from disk and registry.
     */
    @PaperOnly
    fun validateDisplaysAndCleanup(): List<UUID> {
        val surface = PaperSurfaces.of(config.settings.baseMaterial)
        val invalidDisplays = mutableListOf<PaperDisplayData>()

        displays.values.filterIsInstance<PaperDisplayData>().forEach { display ->
            // An unloaded world (e.g., a Multiverse world that loads later) is not an invalid display:
            // skip it this pass instead of wiping it from the database.
            val world = display.pos1.world
            if (world == null) {
                getInstance().logger.warning("Skipping validation for display ${display.id}: world is not loaded.")
                return@forEach
            }

            var hasBaseMaterial = false
            val minX = display.box.minX.toInt()
            val minY = display.box.minY.toInt()
            val minZ = display.box.minZ.toInt()
            val maxX = display.box.maxX.toInt()
            val maxY = display.box.maxY.toInt()
            val maxZ = display.box.maxZ.toInt()

            outerLoop@ for (x in minX until maxX) {
                for (y in minY until maxY) {
                    for (z in minZ until maxZ) {
                        val type = world.getBlockAt(x, y, z).type
                        if (!type.isAir && surface.accepts(type.name)) {
                            hasBaseMaterial = true
                            break@outerLoop
                        }
                    }
                }
            }
            if (!hasBaseMaterial && ServerApiHost.current?.askCleanup(display) == null) invalidDisplays.add(display)
        }

        val removed = removeDisplays(
            invalidDisplays,
            unlinkSibling = { sibling ->
                (sibling as? PaperDisplayData)?.let {
                    runAsync { getInstance().storage.saveDisplay(it) }
                    broadcastUpdate(it)
                }
            },
        ) { display ->
            runAsync { getInstance().storage.deleteDisplay(display as PaperDisplayData) }
        }
        if (removed.isNotEmpty()) {
            PacketUtil.sendClearCache(Bukkit.getOnlinePlayers().toList(), removed)
        }
        return removed
    }

    /**
     * @return the first display whose bounding box contains [blockPos]
     * in [worldKey].
     */
    fun isContains(worldKey: String, blockPos: BlockPos): VanillaDisplayData? {
        return displays.values.filterIsInstance<VanillaDisplayData>().firstOrNull { d ->
            d.worldKey == worldKey &&
                    d.box.contains(blockPos.x + 0.5, blockPos.y + 0.5, blockPos.z + 0.5)
        }
    }

    /**
     * @return `true` if the selection [sel] intersects any existing display.
     */
    fun isOverlaps(sel: VanillaSelectionData): Boolean {
        val selBox = sel.selectionBox() ?: return false
        val wk = sel.worldKey ?: return false
        return displays.values.filterIsInstance<VanillaDisplayData>().any { d ->
            d.worldKey == wk && d.box.intersects(selBox)
        }
    }

    /**
     * `true` when [a] and [b] are in the same dimension and sit immediately
     * next to each other (see [DisplayBox.isAdjacentTo]). This is what Sync
     * Groups require of a link.
     */
    fun areAdjacent(a: VanillaDisplayData, b: VanillaDisplayData): Boolean =
        a.worldKey == b.worldKey && a.displayBox.isAdjacentTo(b.displayBox)

    /**
     * Registers a new display. Caller is responsible for broadcasting.
     */
    fun register(data: VanillaDisplayData) {
        displays[data.id] = data
        ServerApiHost.current?.created(data)
    }

    /**
     * @return the players currently in range of [display] in its world.
     */
    fun getReceivers(display: VanillaDisplayData, server: MinecraftServer): List<ServerPlayer> {
        return server.playerList.players.filter { p ->
            RegionUtil.getPlayerLevelKey(p) == display.worldKey &&
                    p.blockPosition().isInRange(display)
        }
    }

    /**
     * `true`` if [player] is currently within render range of [display].
     */
    fun isPlayerInRange(player: ServerPlayer, display: VanillaDisplayData): Boolean =
        RegionUtil.getPlayerLevelKey(player) == display.worldKey && player.blockPosition().isInRange(display)

    private fun BlockPos.isInRange(display: VanillaDisplayData): Boolean {
        val maxRender =
            (VanillaServerState.server?.playerList?.let { minOf(it.viewDistance, it.simulationDistance) } ?: 10) * 16.0
        ServerApiHost.current?.transformOf(display.stored)?.let { transform ->
            return display.displayBox.distanceTo(x + 0.5, y + 0.5, z + 0.5, transform) <= maxRender
        }
        return isInRangeImpl(
            x, y, z,
            display.minX, display.minY, display.minZ,
            display.maxX, display.maxY, display.maxZ,
            maxRender,
        )
    }

    /**
     * Sends a `DisplayInfo` packet describing [display] to the given [players].
     */
    fun sendUpdate(display: VanillaDisplayData, players: List<ServerPlayer>) {
        VanillaPacketUtil.sendDisplayInfo(players, display)
    }

    /**
     * Sends a refresh packet for every display to in-range players.
     */
    fun updateAllDisplays(server: MinecraftServer) {
        displays.values.filterIsInstance<VanillaDisplayData>().forEach { display ->
            val receivers = getReceivers(display, server)
            if (receivers.isNotEmpty()) sendUpdate(display, receivers)
        }
    }

    /**
     * Removes [data] from storage and the registry.
     *
     * The JDBC delete runs off-thread on [ServerCoroutines.io].
     */
    fun delete(data: VanillaDisplayData) {
        data.linkedTo?.let { siblingId ->
            (displays[siblingId] as? VanillaDisplayData)?.let { sibling ->
                sibling.linkedTo = null
                ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
                VanillaServerState.server?.let { server ->
                    VanillaPacketUtil.sendDisplayInfo(getReceivers(sibling, server), sibling)
                }
            }
        }
        val receivers = VanillaServerState.server?.let { getReceivers(data, it) }.orEmpty()
        displays.remove(data.id)
        TimelineManager.remove(data.id)
        WatchPartyManager.remove(data.id)
        FullscreenBroadcastManager.onDisplayRemoved(data.id)
        PipPinManager.onDisplayRemoved(data.id)
        ServerCoroutines.io.launch { VanillaServerState.storage?.deleteDisplay(data) }
        if (receivers.isNotEmpty()) VanillaPacketUtil.sendDelete(receivers, data.id)
        ServerApiHost.current?.removed(data)
    }

    /**
     * Posts a report about display [id] to the configured webhook, respecting
     * per-display cooldown and informing [player] about the outcome.
     */
    fun report(id: UUID, player: ServerPlayer, server: MinecraftServer) {
        val displayData = displays[id] as? VanillaDisplayData ?: return
        if (!isPlayerInRange(player, displayData)) return
        val cfg = VanillaServerState.config
        if (reportThrottle.isThrottled(id, player.uuid, cfg.settings.reportCooldown) ||
            !reportPlayerThrottle.tryAcquire(player.uuid, REPORT_PLAYER_COOLDOWN_MS)
        ) {
            ServerMessage.REPORT_TOO_QUICKLY.sendTo(player)
            return
        }
        if (cfg.settings.webhookUrl.isEmpty()) return

        val ownerName = server.playerList.players.find { it.uuid == displayData.ownerId }?.name?.string ?: "Unknown"
        val locationStr =
            "${displayData.worldKey} (x=${displayData.minX}, y=${displayData.minY}, z=${displayData.minZ})"

        ServerCoroutines.io.launch {
            runCatching {
                ReporterUtil.sendReport(
                    locationStr,
                    displayData.url,
                    displayData.id,
                    player.name.string,
                    ownerName,
                    cfg.settings.webhookUrl,
                )
                server.execute { ServerMessage.REPORT_SENT.sendTo(player) }
            }.onFailure {
                server.execute { ServerMessage.REPORT_FAILED.sendTo(player) }
            }
        }
    }

    /**
     * Invokes [saveDisplay] for every currently registered display
     * (used by storage flush).
     */
    fun save(saveDisplay: (VanillaDisplayData) -> Unit) {
        displays.values.filterIsInstance<VanillaDisplayData>().forEach(saveDisplay)
    }

    /**
     * Scans every display's bounding box for the configured base material;
     * displays with none are removed from disk and registry.
     */
    fun validateDisplaysAndCleanup(server: MinecraftServer): List<UUID> {
        val cfg = VanillaServerState.config
        val surface = VanillaSurfaces.of(cfg.settings.baseMaterialId)
        val invalidDisplays = mutableListOf<VanillaDisplayData>()

        displays.values.filterIsInstance<VanillaDisplayData>().forEach { display ->
            // An unloaded dimension is not an invalid display: skip it this pass instead of wiping
            // it from the database.
            val level = RegionUtil.getLevelByKey(server, display.worldKey) ?: run {
                VanillaServerState.logger.warn("Skipping validation for display ${display.id}: dimension \"${display.worldKey}\" is not loaded.")
                return@forEach
            }
            var hasBaseMaterial = false
            outerLoop@ for (x in display.minX..display.maxX) {
                for (y in display.minY..display.maxY) {
                    for (z in display.minZ..display.maxZ) {
                        val state = level.getBlockState(BlockPos(x, y, z))
                        val regName = BuiltInRegistries.BLOCK.getKey(state.block).toString()
                        if (!state.isAir && surface.accepts(regName)) {
                            hasBaseMaterial = true
                            break@outerLoop
                        }
                    }
                }
            }
            if (!hasBaseMaterial && ServerApiHost.current?.askCleanup(display) == null) invalidDisplays.add(display)
        }

        val removed = removeDisplays(
            invalidDisplays,
            unlinkSibling = { sibling ->
                (sibling as? VanillaDisplayData)?.let {
                    ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(it) }
                    VanillaPacketUtil.sendDisplayInfo(getReceivers(it, server), it)
                }
            },
        ) { display ->
            ServerCoroutines.io.launch { VanillaServerState.storage?.deleteDisplay(display as VanillaDisplayData) }
        }
        if (removed.isNotEmpty()) {
            VanillaPacketUtil.sendClearCache(server.playerList.players, removed)
        }
        return removed
    }

    private fun isInRangeImpl(
        x: Int, y: Int, z: Int,
        minX: Int, minY: Int, minZ: Int,
        maxX: Int, maxY: Int, maxZ: Int,
        maxRender: Double,
    ): Boolean {
        val dx = x - x.coerceIn(minX, maxX)
        val dy = y - y.coerceIn(minY, maxY)
        val dz = z - z.coerceIn(minZ, maxZ)
        return dx * dx + dy * dy + dz * dz <= maxRender * maxRender
    }

    /**
     * Shared tail of the bulk cleanup sweeps: drops every display in [toRemove] from the registry
     * and the various per-display managers, persists the removal via [delete], and unlinks any
     * surviving Sync Group sibling via [unlinkSibling].
     *
     * The sibling step matters because this runs on a schedule (see the `validateDisplaysAndCleanup`
     * overloads, fired shortly after every player join), not just on an explicit delete. Leaving a
     * dangling `linkedTo` behind would mark the survivor as linked forever: it could never be
     * re-linked (the link guards refuse a display that already has a sibling) and would keep
     * consuming its owner's Sync Group allowance. The single-delete overloads already handle this;
     * the bulk path has to match them.
     */
    private fun removeDisplays(
        toRemove: List<DisplayData>,
        unlinkSibling: (DisplayData) -> Unit,
        delete: (DisplayData) -> Unit,
    ): List<UUID> {
        val removingIds = toRemove.mapTo(HashSet()) { it.id }
        return toRemove.map { display ->
            // A sibling that is itself being removed needs nothing; clearing it would only queue a
            // pointless save for a row that is about to be deleted.
            display.linkedTo?.takeIf { it !in removingIds }?.let { siblingId ->
                displays[siblingId]?.let { sibling ->
                    sibling.linkedTo = null
                    unlinkSibling(sibling)
                }
            }
            displays.remove(display.id)
            proximityIndex.forgetDisplay(display.id)
            TimelineManager.remove(display.id)
            WatchPartyManager.remove(display.id)
            FullscreenBroadcastManager.onDisplayRemoved(display.id)
            PipPinManager.onDisplayRemoved(display.id)
            ScheduledPlaybackManager.onDisplayRemoved(display.id)
            delete(display)
            ServerApiHost.current?.removed(display)
            display.id
        }
    }

    @PaperOnly
    private fun Location.isInRange(display: PaperDisplayData): Boolean {
        val maxRender = (minOf(
            world?.viewDistance ?: Bukkit.getViewDistance(),
            world?.simulationDistance ?: Bukkit.getSimulationDistance(),
        ) * 16).toDouble()
        ServerApiHost.current?.transformOf(display.stored)?.let { transform ->
            return display.displayBox.distanceTo(blockX + 0.5, blockY + 0.5, blockZ + 0.5, transform) <= maxRender
        }
        return isInRangeImpl(
            blockX, blockY, blockZ,
            display.box.minX.toInt(), display.box.minY.toInt(), display.box.minZ.toInt(),
            display.box.maxX.toInt(), display.box.maxY.toInt(), display.box.maxZ.toInt(),
            maxRender,
        )
    }

    @PaperOnly
    private fun Player.isInRange(display: PaperDisplayData): Boolean {
        return display.pos1.world == world && location.isInRange(display)
    }
}
