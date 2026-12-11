package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.server.utils.net.CustomMediaGate

//? if >=1.21.11 {
import net.minecraft.server.players.NameAndId
//?}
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
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.api.ServerApiHost
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.core.server.managers.ActionThrottle
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.managers.PlayerManager
import com.dreamdisplays.core.server.meta.ServerCoroutines
import com.dreamdisplays.core.server.meta.VersionState
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.playback.FullscreenBroadcastManager
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.playback.WatchPartyManager
import com.dreamdisplays.platform.server.utils.MessageUtil
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.platform.server.utils.VanillaPermissions
import com.dreamdisplays.core.server.utils.VersionUtil
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions.context
import kotlinx.coroutines.launch
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import org.semver4j.Semver
import org.slf4j.LoggerFactory

/**
 * Vanilla Minecraft API packet actions, shared between the receivers registered by
 * [VanillaServerPacketHandler] and the protocol-v2 dispatch in [V2Fabric] / [V2NeoForge]. All
 * business logic is shared by `Fabric` and `NeoForge`.
 */
object VanillaDisplayActions {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val setVideoThrottle = ActionThrottle()
    private val requestSyncThrottle = ActionThrottle()
    private val outdatedNoticeThrottle = ActionThrottle()

    private const val SET_VIDEO_COOLDOWN_MS = 250L
    private const val REQUEST_SYNC_COOLDOWN_MS = 250L

    /**
     * Tells a v1-only client that its Dream Displays is too old for this server.
     */
    fun notifyOutdatedClient(player: ServerPlayer) {
        if (!outdatedNoticeThrottle.tryAcquire(player.uuid, 60_000L)) return
        logger.info("${player.name.string} joined with an outdated Dream Displays (protocol v1); asked to update.")
        ServerMessage.OUTDATED_CLIENT.sendTo(player)
    }

    /**
     * Records the player's reported mod version and runs the mod / plugin update checks.
     */
    fun recordVersionAndCheckUpdates(player: ServerPlayer, version: String) {
        val parsedVersion = VersionUtil.parseOrNull(version)
        PlayerManager.setVersion(player.uuid, parsedVersion)

        val config = VanillaServerState.config
        val modLatest = VersionState.modLatestVersion
        if (modLatest != null && parsedVersion != null && parsedVersion < modLatest &&
            !PlayerManager.hasBeenNotifiedAboutModUpdate(player.uuid)
        ) {
            val msg = config.getMessageForPlayer(player, "newVersion")
            MessageUtil.sendColoredMessage(player, MessageUtil.formatMessage(msg, modLatest.toString()))
            PlayerManager.setModUpdateNotified(player.uuid, true)
        }

        if (config.settings.updatesEnabled &&
            VanillaPermissions.has(player, config.permissions.updates, VanillaPermissions.Fallback.OP) &&
            !PlayerManager.hasBeenNotifiedAboutPluginUpdate(player.uuid)
        ) {
            val latestPlugin = VersionState.pluginLatestVersion
            val currentVersion = VanillaServerState.serverVersion
            if (latestPlugin != null && currentVersion != null &&
                !currentVersion.contains("-SNAPSHOT", ignoreCase = true)
            ) {
                val current = Semver.coerce(currentVersion)
                val latest = Semver.coerce(latestPlugin)
                if (current != null && latest != null && current < latest) {
                    val msg = config.getMessageForPlayer(player, "newPluginVersion") as? String
                    if (msg != null) {
                        MessageUtil.sendColoredMessage(player, String.format(msg, latestPlugin))
                        PlayerManager.setPluginUpdateNotified(player.uuid, true)
                    }
                }
            }
        }
    }

    /**
     * Streams every display in [player]'s world to them in small staggered batches.
     */
    fun sendAllDisplays(player: ServerPlayer, server: MinecraftServer) {
        val displays = DisplayManager.getDisplays()
            .filterIsInstance<VanillaDisplayData>()
            .filter { DisplayManager.isPlayerInRange(player, it) }

        val batchSize = 5
        displays.chunked(batchSize).forEachIndexed { index, batch ->
            if (index == 0) {
                batch.forEach { VanillaPacketUtil.sendDisplayInfo([player], it) }
            } else {
                val delayTicks = (index * 2).toLong()
                VanillaServerScheduler.runLater(server, delayTicks) {
                    if (server.playerList.players.contains(player)) {
                        batch.forEach { VanillaPacketUtil.sendDisplayInfo([player], it) }
                    }
                }
            }
        }
    }

    /**
     * Handles a client-requested deletion, enforcing owner-or-permission check and physical proximity.
     */
    fun delete(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)

        val perms = VanillaServerState.config.permissions
        val canDelete = if (displayData.ownerId == player.uuid) {
            VanillaPermissions.has(player, perms.delete, VanillaPermissions.Fallback.EVERYONE)
        } else {
            VanillaPermissions.has(player, perms.deleteOthers, VanillaPermissions.Fallback.OP)
        }
        if (!canDelete) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) {
            return ServerMessage.NO_DISPLAY.sendTo(player)
        }

        ServerApiHost.current?.askDelete(displayData, player.uuid)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        DisplayManager.delete(displayData)
        ServerMessage.DISPLAY_DELETED.sendTo(player)
    }

    /**
     * Applies a client-supplied URL / language to a display, broadcasting and resetting the timeline.
     */
    fun setVideo(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!PlaybackPermissions.canSetVideo(context(displayData, player))) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        CustomMediaGate.refusalKey(
            url,
            VanillaServerState.config.settings.customMediaPolicy,
            VanillaPermissions.has(
                player,
                VanillaServerState.config.permissions.custom,
                VanillaPermissions.Fallback.EVERYONE,
            ),
            player.uuid,
        )?.let { return MessageUtil.sendMessage(player, it) }
        // Checked before the throttle below: an attacker who is never nearby must not be able to
        // burn the per-display cooldown window against the display's real, present owner.
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (!setVideoThrottle.tryAcquire(displayId, SET_VIDEO_COOLDOWN_MS)) return

        val sanitizedLang = MediaUrlPolicy.sanitizeLang(lang)
        ServerApiHost.current?.askSetUrl(displayData, url, sanitizedLang, player.uuid)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        displayData.url = url
        displayData.lang = sanitizedLang
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
        TimelineManager.onVideoChanged(displayData)
        ServerApiHost.current?.urlChanged(displayData)

        // Sync Groups: echo the new video onto a linked sibling display, if any.
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData })?.let { sibling ->
            sibling.url = url
            sibling.lang = sanitizedLang
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, server), sibling)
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
    fun queueAdd(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!PlaybackPermissions.canSetVideo(context(displayData, player))) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        CustomMediaGate.refusalKey(
            url,
            VanillaServerState.config.settings.customMediaPolicy,
            VanillaPermissions.has(
                player,
                VanillaServerState.config.permissions.custom,
                VanillaPermissions.Fallback.EVERYONE,
            ),
            player.uuid,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (displayData.queue.size >= VanillaServerState.config.settings.maxQueueSize) {
            ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)
            return
        }

        val entry = QueueEntry(url, MediaUrlPolicy.sanitizeLang(lang))
        displayData.queue.add(entry)
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        ServerMessage.SETTED_QUEUE_ADD.sendTo(player, displayData.queue.size.toString())

        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData })?.let { sibling ->
            sibling.queue.add(entry)
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
        }
    }

    /**
     * Sets who may use a display owned by [player] and rebroadcasts.
     */
    fun setAccess(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, access: DisplayAccess) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canToggleLock(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.access = access
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
    }

    /**
     * Sets whether a display owned by [player] replays from the start instead of stopping
     * at the end, persists it, and rebroadcasts.
     */
    fun setLoop(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, loop: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canToggleLoop(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.loop = loop
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        TimelineManager.onLoopChanged(displayData)
        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
    }

    /**
     * Turns a display owned by [player] on or off, persists it, and rebroadcasts. The
     * authoritative timeline (if any) is left untouched -- only the `powered` flag changes -- so
     * clients independently stop/resume rendering without the shared clock ever being paused.
     */
    fun setPowered(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, powered: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canTogglePower(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.powered = powered
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
    }

    /**
     * Sets the max distance in blocks a display owned by [player] can be heard at. `range` of
     * `null` resets it to "use each viewer's own default". Only ever narrows what a viewer's own
     * client already allows; never widens it.
     */
    fun setAudioRange(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, range: Int?) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canChangeAudioRange(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.audioRange = AudioRange.clamp(range)
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
    }

    /**
     * Gathers every display currently loaded on the server into one summary list for the
     * requesting admin's `/display admin` screen. Requires [VanillaServerState.config]'s
     * `delete_others` node; returns an empty list for anyone else (the packet handler never trusts
     * the client either way). Owner names are resolved from currently-online players only, same as
     * [VanillaListCommand].
     */
    fun adminListDisplays(player: ServerPlayer): List<AdminDisplaySummary> {
        if (!isAdmin(player)) return []
        val server = player.server
        val ownerNameCache = mutableMapOf<java.util.UUID, String?>()
        val all = DisplayManager.getDisplays().filterIsInstance<VanillaDisplayData>()
        if (all.size > AdminDisplayList.MAX_ROWS) {
            ServerMessage.DISPLAY_ADMIN_LIST_TRUNCATED
                .sendTo(player, AdminDisplayList.MAX_ROWS.toString(), all.size.toString())
        }
        return all
            .sortedWith(
                compareBy(
                    { it.worldKey },
                    { it.minX },
                    { it.minY },
                    { it.minZ },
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
                    ownerName = ownerNameCache.getOrPut(d.ownerId) {
                        server.playerList.players.find { it.uuid == d.ownerId }?.name?.string
                    } ?: "",
                    world = d.worldKey.substringAfterLast(':'),
                    x = d.minX, y = d.minY, z = d.minZ,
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
    fun sendAdminList(player: ServerPlayer) {
        VanillaPacketUtil.sendAdminDisplayList(player, adminListDisplays(player))
    }

    /**
     * Admin action: forces a specific display's `powered` state, bypassing the usual physical
     * proximity check -- the Admin screen manages displays server-wide, not just nearby ones.
     * Re-checks [isAdmin] itself regardless of how the packet reached here.
     */
    fun adminSetPowered(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, powered: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return

        displayData.powered = powered
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
    }

    /**
     * Admin action: forces a specific display's `loop` state, bypassing the usual physical
     * proximity check.
     */
    fun adminSetLoop(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, loop: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return

        displayData.loop = loop
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        TimelineManager.onLoopChanged(displayData)
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
    }

    /**
     * Admin action: deletes a display outright, bypassing the usual physical proximity check.
     */
    fun adminDelete(player: ServerPlayer, displayId: java.util.UUID) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return

        ServerApiHost.current?.askDelete(displayData, player.uuid)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }
        DisplayManager.delete(displayData)
    }

    /**
     * Admin bulk action: the Admin screen's "Enable all" / "Disable all" button -- forces every
     * display currently loaded on the server to [powered] in one go.
     */
    fun adminSetAllPowered(player: ServerPlayer, server: MinecraftServer, powered: Boolean) {
        if (!isAdmin(player)) return
        val affected = DisplayManager.getDisplays()
            .filterIsInstance<VanillaDisplayData>()
            .filter { it.powered != powered }
        if (affected.isEmpty()) return

        affected.forEach { it.powered = powered }

        // One coroutine for the whole sweep, not one per display: a per-display launch opens a
        // separate transaction each and, on a server with thousands of displays, floods the
        // connection pool and contends on the write lock from one button press. Sequential saves
        // on a single IO thread also give deterministic ordering, so a fast off-then-on toggle
        // cannot persist out of order.
        ServerCoroutines.io.launch {
            val storage = VanillaServerState.storage ?: return@launch
            affected.forEach { storage.saveDisplay(it) }
        }

        affected.forEach { displayData ->
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        }
    }

    /**
     * Switches a display's persistent base mode (`LOCAL` / `SYNCED` / `BROADCAST`) and re-anchors its clock.
     */
    fun setMode(
        player: ServerPlayer,
        server: MinecraftServer,
        displayId: java.util.UUID,
        mode: PlaybackMode,
        positionMs: Long
    ) {
        if (!PlaybackMode.isBaseMode(mode)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!PlaybackPermissions.canSetMode(context(displayData, player))) return

        if (!canAccessMode(player, mode)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.mode = mode
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        TimelineManager.onModeChanged(displayData, positionMs)
    }

    /**
     * Applies a playback intent (play / pause / seek / restart) to a `SYNCED` display's server clock.
     */
    fun playbackCommand(player: ServerPlayer, displayId: java.util.UUID, action: PlaybackAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        TimelineManager.onCommand(displayData, player.uuid, action, positionMs)

        // Sync Groups: echo the same intent to a linked sibling. onCommand already no-ops for a
        // sibling that isn't in SYNCED mode or that the player isn't near, which is what we want.
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData })?.let { sibling ->
            TimelineManager.onCommand(sibling, player.uuid, action, positionMs)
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
    fun link(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, otherId: java.util.UUID) {
        if (displayId == otherId) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        val otherData = DisplayManager.getDisplayData(otherId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canLink(lockContext(displayData, player)) ||
            !PlaybackPermissions.canLink(lockContext(otherData, player))
        ) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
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
            DisplayManager.syncGroupCountFor(player.uuid) >= VanillaServerState.config.settings.maxLinksPerPlayer
        ) {
            ServerMessage.DISPLAY_LINK_LIMIT.sendTo(player)
            return
        }

        displayData.linkedTo = otherData.id
        otherData.linkedTo = displayData.id
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(otherData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(otherData, server), otherData)
    }

    /**
     * Unlinks [displayId] from its Sync Group sibling, if any, and clears the sibling's own
     * [com.dreamdisplays.platform.server.datatypes.display.DisplayData.linkedTo] too, since a link
     * is always mutual.
     */
    fun unlink(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        val siblingId = displayData.linkedTo ?: return
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canLink(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        displayData.linkedTo = null
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)

        (DisplayManager.getDisplayData(siblingId) as? VanillaDisplayData)?.let { sibling ->
            sibling.linkedTo = null
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, server), sibling)
        }
    }

    /**
     * Starts a watch-party session with [player] as host.
     */
    fun watchPartyStart(player: ServerPlayer, displayId: java.util.UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        val perms = VanillaServerState.config.permissions
        if (!VanillaPermissions.has(player, perms.watchparty, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!MediaUrlPolicy.isAllowed(url)) return
        CustomMediaGate.refusalKey(
            url,
            VanillaServerState.config.settings.customMediaPolicy,
            VanillaPermissions.has(
                player,
                VanillaServerState.config.permissions.custom,
                VanillaPermissions.Fallback.EVERYONE,
            ),
            player.uuid,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        WatchPartyManager.start(displayData, player.uuid, url, MediaUrlPolicy.sanitizeLang(lang))
    }

    /**
     * Routes a watch-party control (ready / host action) to the session manager.
     */
    fun watchPartyControl(player: ServerPlayer, displayId: java.util.UUID, action: WatchPartyAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        WatchPartyManager.control(displayData, player.uuid, action, positionMs)
    }

    /**
     * Replies to a client's catch-up request with the current timeline and any live session.
     */
    fun requestSync(player: ServerPlayer, displayId: java.util.UUID) {
        if (!requestSyncThrottle.tryAcquire(displayId to player.uuid, REQUEST_SYNC_COOLDOWN_MS)) return
        if (FullscreenBroadcastManager.sendCurrentTo(displayId, player.uuid)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.sendCurrent(displayData, player.uuid)
        WatchPartyManager.sendCurrent(displayData, player.uuid)
    }

    /**
     * Applies a client-reported media duration to the display's server timeline (SYNCED/BROADCAST only).
     */
    fun reportDuration(player: ServerPlayer, displayId: java.util.UUID, durationMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.onDurationReported(displayData, player.uuid, durationMs)
    }

    private fun context(display: VanillaDisplayData, player: ServerPlayer) =
        PlaybackContexts.of(display, player.uuid, isAdmin(player))

    private fun lockContext(display: VanillaDisplayData, player: ServerPlayer) = context(display, player)

    private fun canAccessMode(player: ServerPlayer, mode: PlaybackMode): Boolean {
        val perms = VanillaServerState.config.permissions
        val node = when (mode) {
            PlaybackMode.LOCAL -> perms.local
            PlaybackMode.SYNCED -> perms.synced
            PlaybackMode.BROADCAST -> perms.broadcast
            else -> return true
        }
        return VanillaPermissions.has(player, node, VanillaPermissions.Fallback.EVERYONE)
    }

    /**
     * True if [player] counts as a display admin (the `delete` node, or op level 2 without `LuckPerms`).
     */
    fun isAdmin(player: ServerPlayer): Boolean =
        VanillaPermissions.has(player, VanillaServerState.config.permissions.deleteOthers, VanillaPermissions.Fallback.OP)

    /**
     * True if [player] holds the premium node (op level 2 without LuckPerms, matching legacy behavior).
     */
    fun isPremium(player: ServerPlayer): Boolean =
        VanillaPermissions.has(player, VanillaServerState.config.permissions.premium, VanillaPermissions.Fallback.OP)

    /**
     * [ServerHello.maxDisplays] for [player]: `-1` (unlimited) when they hold `create_bypass` or no cap is configured.
     */
    fun maxDisplaysFor(player: ServerPlayer): Int {
        val cap = VanillaServerState.config.settings.maxDisplaysPerPlayer
        val hasBypass = VanillaPermissions.has(
            player, VanillaServerState.config.permissions.createBypass, VanillaPermissions.Fallback.OP,
        )
        return if (hasBypass || cap <= 0) -1 else cap
    }

    /**
     * Checks if [player] has operator level 2 permissions, the no-LuckPerms fallback for privileged actions.
     */
    fun isOpLevel2(player: ServerPlayer): Boolean {
        val server =
            //? if >=1.21.11 {
            player.level().server
        //?} else
        /*
        //? if >=1.20 {
        player.serverLevel().server
        //?}
        //? if <1.20 {
        player.getLevel().server
        //?}
        */
        return server.playerList.isOp(
            //? if >=1.21.11 {
            NameAndId(player.gameProfile)
            //?} else
            /*player.gameProfile*/
        )
    }
}
