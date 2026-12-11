package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.server.utils.net.CustomMediaGate

import com.dreamdisplays.api.playback.model.AudioRange
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.api.playback.model.WatchPartyAction
import com.dreamdisplays.shared.policy.MediaUrlPolicy
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.api.ServerApiHost
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.core.server.managers.ActionThrottle
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.managers.PlayerManager
import com.dreamdisplays.platform.server.meta.Scheduler
import com.dreamdisplays.platform.server.meta.Scheduler.runAsync
import com.dreamdisplays.core.server.meta.VersionState
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.playback.FullscreenBroadcastManager
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.playback.WatchPartyManager
import com.dreamdisplays.platform.server.utils.MessageUtil
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.core.server.utils.VersionUtil
import com.dreamdisplays.platform.server.utils.WorldGuardRegions
import io.github.arnodoelinger.platformweaver.PaperOnly
import net.kyori.adventure.text.TextReplacementConfig
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.jspecify.annotations.NullMarked
import org.semver4j.Semver
import org.slf4j.LoggerFactory
import java.util.*

/**
 * Server-side actions triggered by client packets. The v2 [PaperV2Networking] dispatches here,
 * so permission checks and business logic exist exactly once.
 */
@PaperOnly
@NullMarked
object DisplayActions {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val setVideoThrottle = ActionThrottle()
    private val requestSyncThrottle = ActionThrottle()
    private val outdatedNoticeThrottle = ActionThrottle()

    private const val SET_VIDEO_COOLDOWN_MS = 250L
    private const val REQUEST_SYNC_COOLDOWN_MS = 250L

    /**
     * Handles a client-requested deletion, enforcing owner-or-permission
     * check and physical proximity.
     */
    fun delete(player: Player, displayId: UUID) {
        val displayData = DisplayManager.getDisplayData(displayId)
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)

        val isOwner = displayData.ownerId == player.uniqueId
        val canDelete = (isOwner && player.hasPermission(PaperServer.config.permissions.delete)) ||
                player.hasPermission(PaperServer.config.permissions.deleteOthers)
        if (!canDelete) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (displayData !is PaperDisplayData || !DisplayManager.isPlayerInRange(player, displayData)) {
            return ServerMessage.NO_DISPLAY.sendTo(player)
        }

        ServerApiHost.current?.askDelete(displayData, player.uniqueId)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        DisplayManager.delete(displayId)
        ServerMessage.DISPLAY_DELETED.sendTo(player)
    }

    /**
     * Applies a client-supplied URL / language to a display, broadcastin
     * and resetting the timeline.
     */
    fun setVideo(player: Player, displayId: UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!PlaybackPermissions.canSetVideo(context(displayData, player))) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        // Custom links go through the server's own policy on top of the URL-shape check: a player
        // is told why the link was refused rather than watching the display silently not change.
        CustomMediaGate.refusalKey(
            url,
            PaperServer.config.settings.customMediaPolicy,
            player.hasPermission(PaperServer.config.permissions.custom),
            player.uniqueId,
        )?.let { return MessageUtil.sendMessage(player, it) }
        // Checked before the throttle below: an attacker who is never nearby must not be able to
        // burn the per-display cooldown window against the display's real, present owner.
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (!setVideoThrottle.tryAcquire(displayId, SET_VIDEO_COOLDOWN_MS)) return

        val sanitizedLang = MediaUrlPolicy.sanitizeLang(lang)
        ServerApiHost.current?.askSetUrl(displayData, url, sanitizedLang, player.uniqueId)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        displayData.url = url
        displayData.lang = sanitizedLang

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
        TimelineManager.onVideoChanged(displayData)
        ServerApiHost.current?.urlChanged(displayData)

        // Sync Groups: echo the new video onto a linked sibling display, if any.
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData })?.let { sibling ->
            sibling.url = url
            sibling.lang = sanitizedLang
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
            DisplayManager.broadcastUpdate(sibling)
            TimelineManager.onVideoChanged(sibling)
            ServerApiHost.current?.urlChanged(sibling)
        }
    }

    /**
     * Appends a client-supplied URL / language to a display's Queue -- e.g. picking a search
     * result or pasting a link and choosing "Add to queue" over "Play now". Subject to the same
     * permission, URL policy, and proximity checks as [setVideo] (queueing is just a deferred
     * video change), plus the queue's own size cap. Mirrors onto a linked Sync Group sibling, same
     * as `/display queue add`.
     */
    fun queueAdd(player: Player, displayId: UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!PlaybackPermissions.canSetVideo(context(displayData, player))) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        CustomMediaGate.refusalKey(
            url,
            PaperServer.config.settings.customMediaPolicy,
            player.hasPermission(PaperServer.config.permissions.custom),
            player.uniqueId,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (displayData.queue.size >= PaperServer.config.settings.maxQueueSize) {
            ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)
            return
        }

        val entry = QueueEntry(url, MediaUrlPolicy.sanitizeLang(lang))
        displayData.queue.add(entry)
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        ServerMessage.SETTED_QUEUE_ADD.sendTo(player, displayData.queue.size.toString())

        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData })?.let { sibling ->
            sibling.queue.add(entry)
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
        }
    }

    /**
     * Sets who may use a display owned by [player] and rebroadcasts.
     */
    fun setAccess(player: Player, displayId: UUID, access: DisplayAccess) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canToggleLock(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.access = access

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Sets whether a display owned by [player] replays from the start instead of stopping
     * at the end, persists it, and rebroadcasts.
     */
    fun setLoop(player: Player, displayId: UUID, loop: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canToggleLoop(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.loop = loop

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        TimelineManager.onLoopChanged(displayData)
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Turns a display owned by [player] on or off, persists it, and rebroadcasts. The
     * authoritative timeline (if any) is left untouched -- only the `powered` flag changes -- so
     * clients independently stop/resume rendering without the shared clock ever being paused.
     */
    fun setPowered(player: Player, displayId: UUID, powered: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canTogglePower(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.powered = powered

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Sets the max distance in blocks a display owned by [player] can be heard at. `range` of
     * `null` resets it to "use each viewer's own default". Only ever narrows what a viewer's own
     * client already allows; never widens it.
     */
    fun setAudioRange(player: Player, displayId: UUID, range: Int?) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canChangeAudioRange(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.audioRange = AudioRange.clamp(range)

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Gathers every display currently loaded on the server into one summary list for the
     * requesting admin's `/display admin` screen. Requires [PaperServer.config.permissions.deleteOthers];
     * returns an empty list for anyone else (the packet handler never trusts the client either way).
     */
    fun adminListDisplays(player: Player): List<AdminDisplaySummary> {
        if (!isAdmin(player)) return []
        val ownerNameCache = mutableMapOf<UUID, String?>()
        val all = DisplayManager.getDisplays().filterIsInstance<PaperDisplayData>()
        if (all.size > AdminDisplayList.MAX_ROWS) {
            ServerMessage.DISPLAY_ADMIN_LIST_TRUNCATED
                .sendTo(player, AdminDisplayList.MAX_ROWS.toString(), all.size.toString())
        }
        return all
            .sortedWith(
                compareBy(
                    { it.pos1.world?.name ?: "" },
                    { it.pos1.blockX },
                    { it.pos1.blockY },
                    { it.pos1.blockZ },
                    // UUID is Comparable, so compare it directly -- toString() here allocated a
                    // 36-char string per comparison, which on a large server is tens of thousands
                    // of throwaway strings every time the screen opens or refreshes.
                    { it.id },
                )
            )
            .take(AdminDisplayList.MAX_ROWS)
            .map { d ->
                AdminDisplaySummary(
                    id = d.id,
                    ownerId = d.ownerId,
                    ownerName = ownerNameCache.getOrPut(d.ownerId) { Bukkit.getOfflinePlayer(d.ownerId).name } ?: "",
                    world = d.pos1.world?.name ?: "",
                    x = d.pos1.blockX, y = d.pos1.blockY, z = d.pos1.blockZ,
                    url = d.url,
                    powered = d.powered,
                    loop = d.loop,
                    locked = d.isLocked,
                    linked = d.linkedTo != null,
                    modeLabel = d.mode.name,
                )
            }
    }

    /**
     * Sends [player]'s `/display admin` screen the current server-wide display listing.
     */
    fun sendAdminList(player: Player) {
        PacketUtil.sendAdminDisplayList(player, adminListDisplays(player))
    }

    /**
     * Admin action: forces a specific display's `powered` state, bypassing the usual physical
     * proximity check -- the Admin screen manages displays server-wide, not just nearby ones.
     * Re-checks [isAdmin] itself regardless of how the packet reached here.
     */
    fun adminSetPowered(player: Player, displayId: UUID, powered: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return

        displayData.powered = powered
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Admin action: forces a specific display's `loop` state, bypassing the usual physical
     * proximity check.
     */
    fun adminSetLoop(player: Player, displayId: UUID, loop: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return

        displayData.loop = loop
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        TimelineManager.onLoopChanged(displayData)
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Admin action: deletes a display outright, bypassing the usual physical proximity check.
     */
    fun adminDelete(player: Player, displayId: UUID) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return

        ServerApiHost.current?.askDelete(displayData, player.uniqueId)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }
        DisplayManager.delete(displayId)
    }

    /**
     * Admin bulk action: the Admin screen's "Enable all" / "Disable all" button -- forces every
     * display currently loaded on the server to [powered] in one go.
     */
    fun adminSetAllPowered(player: Player, powered: Boolean) {
        if (!isAdmin(player)) return
        val affected = DisplayManager.getDisplays()
            .filterIsInstance<PaperDisplayData>()
            .filter { it.powered != powered }
        if (affected.isEmpty()) return

        affected.forEach { it.powered = powered }

        // One async task for the whole sweep, not one per display: a per-display task opens a
        // separate transaction each and, on a server with thousands of displays, floods the
        // connection pool and burns a scheduler thread per display from one button press.
        // Sequential saves also give deterministic ordering, so a fast off-then-on toggle cannot
        // persist out of order.
        runAsync {
            val storage = PaperServer.getInstance().storage
            affected.forEach { storage.saveDisplay(it) }
        }

        affected.forEach { DisplayManager.broadcastUpdate(it) }
    }

    /**
     * Switches a display's persistent base mode and re-anchors its clock.
     */
    fun setMode(player: Player, displayId: UUID, mode: PlaybackMode, positionMs: Long) {
        if (!PlaybackMode.isBaseMode(mode)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!PlaybackPermissions.canSetMode(context(displayData, player))) return

        // Check mode-specific permissions
        if (!canAccessMode(player, mode)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.mode = mode
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
        TimelineManager.onModeChanged(displayData, positionMs)
    }

    /**
     * Applies a playback intent (play / pause / seek / restart) to a synced display's server clock.
     */
    fun playbackCommand(player: Player, displayId: UUID, action: PlaybackAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        TimelineManager.onCommand(displayData, player.uniqueId, action, positionMs)

        // Sync Groups: echo the same intent to a linked sibling. onCommand already no-ops for a
        // sibling that isn't in SYNCED mode or that the player isn't near, which is what we want.
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData })?.let { sibling ->
            TimelineManager.onCommand(sibling, player.uniqueId, action, positionMs)
        }
    }

    /**
     * Links [displayId] and [otherId] into a Sync Group: from now on, a video change or playback
     * command (play / pause / seek / restart) applied to either echoes onto the other. Each display
     * still keeps its own independent mode and timeline otherwise -- this is not a shared timeline.
     * Requires [player] to be allowed to lock *both* displays, requires the two displays to be
     * physically adjacent (see [DisplayManager.areAdjacent]), requires neither is already linked to
     * something else, and -- unless [player] is staff -- counts against their
     * [com.dreamdisplays.core.server.config.ServerConfigModel.SettingsSection.maxLinksPerPlayer] cap.
     */
    fun link(player: Player, displayId: UUID, otherId: UUID) {
        if (displayId == otherId) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        val otherData = DisplayManager.getDisplayData(otherId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canLink(lockContext(displayData, player))) return
        if (!PlaybackPermissions.canLink(lockContext(otherData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (displayData.linkedTo != null || otherData.linkedTo != null) {
            // Say so rather than failing silently: a display left pointing at a deleted sibling
            // used to look identical to "nothing happened", with no hint that /display unlink is
            // the way out. The chat-command path has always reported this.
            ServerMessage.DISPLAY_ALREADY_LINKED.sendTo(player)
            return
        }
        if (!DisplayManager.areAdjacent(displayData, otherData)) {
            ServerMessage.DISPLAY_NOT_ADJACENT.sendTo(player)
            return
        }
        if (!isAdmin(player) &&
            DisplayManager.syncGroupCountFor(player.uniqueId) >= PaperServer.config.settings.maxLinksPerPlayer
        ) {
            ServerMessage.DISPLAY_LINK_LIMIT.sendTo(player)
            return
        }

        displayData.linkedTo = otherData.id
        otherData.linkedTo = displayData.id
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        runAsync { PaperServer.getInstance().storage.saveDisplay(otherData) }
        DisplayManager.broadcastUpdate(displayData)
        DisplayManager.broadcastUpdate(otherData)
    }

    /**
     * Unlinks [displayId] from its Sync Group sibling, if any, and clears the sibling's own
     * [com.dreamdisplays.platform.server.datatypes.display.DisplayData.linkedTo] too, since a link
     * is always mutual.
     */
    fun unlink(player: Player, displayId: UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        val siblingId = displayData.linkedTo ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canLink(lockContext(displayData, player))) return

        displayData.linkedTo = null
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)

        (DisplayManager.getDisplayData(siblingId) as? PaperDisplayData)?.let { sibling ->
            sibling.linkedTo = null
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
            DisplayManager.broadcastUpdate(sibling)
        }
    }

    /**
     * Starts a watch-party session with [player] as host.
     */
    fun watchPartyStart(player: Player, displayId: UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.watchparty)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!MediaUrlPolicy.isAllowed(url)) {
            logger.warn("Rejected unsafe watch-party URL from ${player.name}: ${url.sanitizedForLog(120)}.")
            return
        }
        CustomMediaGate.refusalKey(
            url,
            PaperServer.config.settings.customMediaPolicy,
            player.hasPermission(PaperServer.config.permissions.custom),
            player.uniqueId,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        WatchPartyManager.start(displayData, player.uniqueId, url, MediaUrlPolicy.sanitizeLang(lang))
    }

    /**
     * Routes a watch-party control (ready / host action) to
     * the session manager.
     */
    fun watchPartyControl(player: Player, displayId: UUID, action: WatchPartyAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        WatchPartyManager.control(displayData, player.uniqueId, action, positionMs)
    }

    /**
     * Replies to a client's catch-up request with the current timeline
     * and any live session.
     */
    fun requestSync(player: Player, displayId: UUID) {
        if (!requestSyncThrottle.tryAcquire(displayId to player.uniqueId, REQUEST_SYNC_COOLDOWN_MS)) return
        if (FullscreenBroadcastManager.sendCurrentTo(displayId, player.uniqueId)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.sendCurrent(displayData, player.uniqueId)
        WatchPartyManager.sendCurrent(displayData, player.uniqueId)
    }

    /**
     * Applies a client-reported media duration to the display's server
     * timeline.
     */
    fun reportDuration(player: Player, displayId: UUID, durationMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.onDurationReported(displayData, player.uniqueId, durationMs)
    }

    /**
     * Tells a v1-only client that its Dream Displays is too old for
     * this server.
     */
    fun notifyOutdatedClient(player: Player) {
        if (!outdatedNoticeThrottle.tryAcquire(player.uniqueId, 60_000L)) return
        logger.info("${player.name} joined with an outdated Dream Displays (protocol v1); asked to update.")
        ServerMessage.OUTDATED_CLIENT.sendTo(player)
    }

    /**
     * Records the player's reported mod version and runs the mod / plugin
     * update checks.
     */
    fun recordVersionAndCheckUpdates(player: Player, versionString: String) {
        logger.info("${player.name} joined with Dream Displays ${versionString.sanitizedForLog()}.")
        val version = VersionUtil.parseOrNull(versionString)
        PlayerManager.setVersion(player, version)

        if (version != null) checkModUpdate(player, version)
        if (PaperServer.config.settings.updatesEnabled &&
            player.hasPermission(PaperServer.config.permissions.updates)
        ) {
            checkPluginUpdate(player)
        }
    }

    /**
     * Streams every display in [player]'s world to them in small
     * staggered batches.
     */
    fun sendAllDisplays(player: Player) {
        val displays = DisplayManager.getDisplays()
            .filterIsInstance<PaperDisplayData>()
            .filter { DisplayManager.isPlayerInRange(player, it) }
        if (displays.isEmpty()) return

        val batchSize = 5
        displays.chunked(batchSize).forEachIndexed { index, batch ->
            val delayTicks = (index * 2).toLong()
            if (delayTicks == 0L) {
                sendDisplayBatch(player, batch)
            } else {
                Scheduler.runPlayerLater(player, delayTicks) {
                    if (player.isOnline) sendDisplayBatch(player, batch)
                }
            }
        }
    }

    private fun context(display: PaperDisplayData, player: Player) =
        PlaybackContexts.of(display, player.uniqueId, isAdmin(player)) {
            WorldGuardRegions.isRegionMember(player, display.pos1)
        }

    private fun lockContext(display: PaperDisplayData, player: Player) = context(display, player)

    private fun isAdmin(player: Player) = player.hasPermission(PaperServer.config.permissions.deleteOthers)

    private fun canAccessMode(player: Player, mode: PlaybackMode): Boolean {
        val permission = when (mode) {
            PlaybackMode.LOCAL -> PaperServer.config.permissions.local
            PlaybackMode.SYNCED -> PaperServer.config.permissions.synced
            PlaybackMode.BROADCAST -> PaperServer.config.permissions.broadcast
            else -> return true
        }
        return player.hasPermission(permission)
    }

    private fun String.sanitizedForLog(maxLength: Int = 200): String = take(maxLength).filter { !it.isISOControl() }

    private fun sendDisplayBatch(player: Player, displays: List<PaperDisplayData>) {
        displays.forEach { display ->
            PacketUtil.sendDisplayInfo(
                [player],
                display.id,
                display.ownerId,
                display.box.min,
                display.width,
                display.height,
                display.url,
                display.lang,
                display.facing,
                display.isSync,
                display.isLocked,
                display.access,
                display.loop,
                display.audioRange ?: -1,
                display.mode,
                display.qualityCap,
                display.rotation,
                inRegion = WorldGuardRegions.isProtectedTerritory(display.pos1),
                isRegionMember = { WorldGuardRegions.isRegionMember(it, display.pos1) },
                depth = display.depth, conforming = display.conforming,
                customData = display.customData.toMap(),
                powered = display.powered,
            )
        }
    }

    private fun checkModUpdate(player: Player, userVersion: Semver) {
        val latestVersion = VersionState.modLatestVersion ?: return

        if (userVersion < latestVersion && !PlayerManager.hasBeenNotifiedAboutModUpdate(player)) {
            sendModUpdateMessage(player, latestVersion)
            PlayerManager.setModUpdateNotified(player, true)
        }
    }

    private fun checkPluginUpdate(player: Player) {
        val latestPluginVersion = VersionState.pluginLatestVersion ?: return

        if (PlayerManager.hasBeenNotifiedAboutPluginUpdate(player)) return

        @Suppress("DEPRECATION")
        val currentVersionString = PaperServer.getInstance().description.version
        if (currentVersionString.contains("-SNAPSHOT", ignoreCase = true) ||
            currentVersionString.contains("-DEV", ignoreCase = true)
        ) {
            return
        }

        val currentVersion = Semver.coerce(currentVersionString) ?: return
        val latestVersion = Semver.coerce(latestPluginVersion) ?: return

        if (currentVersion < latestVersion) {
            sendPluginUpdateMessage(player, latestPluginVersion)
            PlayerManager.setPluginUpdateNotified(player, true)
        }
    }

    private fun sendModUpdateMessage(player: Player, version: Semver) {
        val message = when (val rawMessage = PaperServer.config.getMessageForPlayer(player, "newVersion")) {
            is String -> String.format(rawMessage, version.toString())
            else -> {
                val component = MessageUtil.deserializeJsonComponent(rawMessage)

                component.replaceText(
                    TextReplacementConfig.builder()
                        .matchLiteral("%s")
                        .replacement(version.toString())
                        .build()
                )
            }
        }
        MessageUtil.sendColoredMessage(player, message)
    }

    private fun sendPluginUpdateMessage(player: Player, version: String) {
        val template = PaperServer.config.getMessageForPlayer(player, "newPluginVersion") as? String ?: return
        val message = String.format(template, version)
        MessageUtil.sendColoredMessage(player, message)
    }
}
