package com.dreamdisplays.platform.server.commands.subcommands

import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.server.ModLoaderOnly
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.meta.Scheduler.runAsync
import com.dreamdisplays.core.server.meta.ServerCoroutines
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions
import com.dreamdisplays.platform.server.utils.net.VanillaPacketUtil
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.mojang.brigadier.context.CommandContext
import io.github.arnodoelinger.platformweaver.PaperOnly
import kotlinx.coroutines.launch
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.level.ServerPlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/**
 * Handles the `/display link <target> <other>` command. Links the display the player is looking
 * at (or a remote id) with a second, physically adjacent display into a Sync Group -- same
 * mechanism [com.dreamdisplays.platform.server.utils.net.DisplayActions.link] uses, just reachable
 * without standing at either display, which chat commands have always allowed.
 */
@PaperOnly
class LinkCommand : SubCommand {
    override val name = "link"
    override val permission = PaperServer.config.permissions.lock
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return
        val token = args.getOrNull(0) ?: "this"
        val otherToken = args.getOrNull(1)
        if (otherToken == null) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return
        }

        val data = resolvePaperDisplayTarget(sender, player, token) as? PaperDisplayData ?: return
        val other = resolvePaperDisplayTarget(sender, player, otherToken) as? PaperDisplayData ?: return
        if (data.id == other.id) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return
        }

        val isAdmin = player.hasPermission(PaperServer.config.permissions.deleteOthers)
        val canLink = PlaybackPermissions.canLink(PlaybackContexts.of(data, player.uniqueId, isAdmin)) &&
            PlaybackPermissions.canLink(PlaybackContexts.of(other, player.uniqueId, isAdmin))
        if (!canLink) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        if (data.linkedTo != null || other.linkedTo != null) {
            ServerMessage.DISPLAY_ALREADY_LINKED.sendTo(player)
            return
        }
        if (!DisplayManager.areAdjacent(data, other)) {
            ServerMessage.DISPLAY_NOT_ADJACENT.sendTo(player)
            return
        }
        if (!isAdmin && linkCountFor(player.uniqueId) >= PaperServer.config.settings.maxLinksPerPlayer) {
            ServerMessage.DISPLAY_LINK_LIMIT.sendTo(player)
            return
        }

        data.linkedTo = other.id
        other.linkedTo = data.id
        runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
        runAsync { PaperServer.getInstance().storage.saveDisplay(other) }
        DisplayManager.broadcastUpdate(data)
        DisplayManager.broadcastUpdate(other)
        ServerMessage.SETTED_LINK.sendTo(player)
    }

    private fun linkCountFor(ownerId: java.util.UUID): Int =
        DisplayManager.getDisplays().filterIsInstance<PaperDisplayData>()
            .count { it.ownerId == ownerId && it.linkedTo != null }
}

/**
 * Handles the `/display unlink <target>` command.
 */
@PaperOnly
class UnlinkCommand : SubCommand {
    override val name = "unlink"
    override val permission = PaperServer.config.permissions.lock
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return
        val token = args.getOrNull(0) ?: "this"
        val data = resolvePaperDisplayTarget(sender, player, token) as? PaperDisplayData ?: return

        val siblingId = data.linkedTo
        if (siblingId == null) {
            ServerMessage.DISPLAY_NOT_LINKED.sendTo(player)
            return
        }

        val isAdmin = player.hasPermission(PaperServer.config.permissions.deleteOthers)
        if (!PlaybackPermissions.canLink(PlaybackContexts.of(data, player.uniqueId, isAdmin))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        data.linkedTo = null
        runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
        DisplayManager.broadcastUpdate(data)

        (DisplayManager.getDisplayData(siblingId) as? PaperDisplayData)?.let { sibling ->
            sibling.linkedTo = null
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
            DisplayManager.broadcastUpdate(sibling)
        }
        ServerMessage.SETTED_UNLINK.sendTo(player)
    }
}

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display link` and `/display unlink` commands.
 */
@ModLoaderOnly
object VanillaLinkCommand {
    fun executeLink(ctx: CommandContext<CommandSourceStack>, token: String, otherToken: String): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }

        val data = resolveVanillaDisplayTarget(player, token) as? VanillaDisplayData ?: return 0
        val other = resolveVanillaDisplayTarget(player, otherToken) as? VanillaDisplayData ?: return 0
        if (data.id == other.id) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return 0
        }

        val isAdmin = VanillaDisplayActions.isAdmin(player)
        val canLink = PlaybackPermissions.canLink(PlaybackContexts.of(data, player.uuid, isAdmin)) &&
            PlaybackPermissions.canLink(PlaybackContexts.of(other, player.uuid, isAdmin))
        if (!canLink) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return 0
        }

        if (data.linkedTo != null || other.linkedTo != null) {
            ServerMessage.DISPLAY_ALREADY_LINKED.sendTo(player)
            return 0
        }
        if (!DisplayManager.areAdjacent(data, other)) {
            ServerMessage.DISPLAY_NOT_ADJACENT.sendTo(player)
            return 0
        }
        if (!isAdmin && linkCountFor(player.uuid) >= VanillaServerState.config.settings.maxLinksPerPlayer) {
            ServerMessage.DISPLAY_LINK_LIMIT.sendTo(player)
            return 0
        }

        data.linkedTo = other.id
        other.linkedTo = data.id
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(other) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(data, ctx.source.server), data)
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(other, ctx.source.server), other)
        ServerMessage.SETTED_LINK.sendTo(player)
        return 1
    }

    fun executeUnlink(ctx: CommandContext<CommandSourceStack>, token: String): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }

        val data = resolveVanillaDisplayTarget(player, token) as? VanillaDisplayData ?: return 0
        val siblingId = data.linkedTo
        if (siblingId == null) {
            ServerMessage.DISPLAY_NOT_LINKED.sendTo(player)
            return 0
        }

        if (!PlaybackPermissions.canLink(PlaybackContexts.of(data, player.uuid, VanillaDisplayActions.isAdmin(player)))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return 0
        }

        data.linkedTo = null
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(data, ctx.source.server), data)

        (DisplayManager.getDisplayData(siblingId) as? VanillaDisplayData)?.let { sibling ->
            sibling.linkedTo = null
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, ctx.source.server), sibling)
        }
        ServerMessage.SETTED_UNLINK.sendTo(player)
        return 1
    }

    private fun linkCountFor(ownerId: java.util.UUID): Int =
        DisplayManager.getDisplays().filterIsInstance<VanillaDisplayData>()
            .count { it.ownerId == ownerId && it.linkedTo != null }
}
