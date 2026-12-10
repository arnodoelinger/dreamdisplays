package com.dreamdisplays.platform.server.commands.subcommands

import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.server.ModLoaderOnly
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.meta.Scheduler.runAsync
import com.dreamdisplays.core.server.meta.ServerCoroutines
import com.dreamdisplays.core.server.utils.net.CustomMediaGate
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.utils.MessageUtil
import com.dreamdisplays.platform.server.utils.VanillaPermissions
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.shared.policy.MediaUrlPolicy
import com.mojang.brigadier.context.CommandContext
import io.github.arnodoelinger.platformweaver.PaperOnly
import kotlinx.coroutines.launch
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.level.ServerPlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/**
 * Handles the `/display queue <add|remove|clear|skip|list>` commands -- a display's Queue of
 * videos to play after the one currently showing. Uses the same permission as directly setting
 * the video ([PlaybackPermissions.canSetVideo]): queueing is just a deferred video change.
 *
 * A Sync Group's two displays are meant to feel like one display, so `add`/`remove`/`clear`
 * mirror onto a linked sibling too -- otherwise a linked pair's queues would silently drift apart,
 * and the next auto-advance ([TimelineManager.skipQueue]) would play something different on each
 * side. `skip`/`list` don't need mirroring here: [TimelineManager.skipQueue] already keeps both
 * queues and both displayed videos in lockstep, and `list` only ever reads the one it was asked
 * about.
 */
@PaperOnly
class QueueCommand : SubCommand {
    override val name = "queue"
    override val permission = PaperServer.config.permissions.video
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return
        val token = args.getOrNull(0) ?: "this"
        val data = resolvePaperDisplayTarget(sender, player, token) as? PaperDisplayData ?: return

        val isAdmin = player.hasPermission(PaperServer.config.permissions.deleteOthers)
        if (!PlaybackPermissions.canSetVideo(PlaybackContexts.of(data, player.uniqueId, isAdmin))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        when (args.getOrNull(1)?.lowercase()) {
            "add" -> {
                val url = args.getOrNull(2)
                if (url == null) {
                    ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
                    return
                }
                if (!MediaUrlPolicy.isAllowed(url)) {
                    ServerMessage.INVALID_URL.sendTo(player)
                    return
                }
                CustomMediaGate.refusalKey(
                    url,
                    PaperServer.config.settings.customMediaPolicy,
                    player.hasPermission(PaperServer.config.permissions.custom),
                    player.uniqueId,
                )?.let { return MessageUtil.sendMessage(player, it) }
                if (data.queue.size >= PaperServer.config.settings.maxQueueSize) {
                    ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)
                    return
                }

                val entry = QueueEntry(url, MediaUrlPolicy.sanitizeLang(args.getOrNull(3) ?: ""))
                data.queue.add(entry)
                runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
                mirrorToSibling(data) { it.queue.add(entry) }
                ServerMessage.SETTED_QUEUE_ADD.sendTo(player, data.queue.size.toString())
            }

            "remove" -> {
                val index = args.getOrNull(2)?.toIntOrNull()
                if (index == null || index < 1 || index > data.queue.size) {
                    ServerMessage.DISPLAY_QUEUE_INDEX.sendTo(player)
                    return
                }
                data.queue.removeAt(index - 1)
                runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
                mirrorToSibling(data) { if (index - 1 < it.queue.size) it.queue.removeAt(index - 1) }
                ServerMessage.SETTED_QUEUE_REMOVE.sendTo(player)
            }

            "clear" -> {
                data.queue.clear()
                runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
                mirrorToSibling(data) { it.queue.clear() }
                ServerMessage.SETTED_QUEUE_CLEAR.sendTo(player)
            }

            "skip" -> {
                if (!TimelineManager.skipQueue(data)) {
                    ServerMessage.DISPLAY_QUEUE_EMPTY.sendTo(player)
                    return
                }
                ServerMessage.SETTED_QUEUE_SKIP.sendTo(player)
            }

            "list" -> {
                if (data.queue.isEmpty()) {
                    ServerMessage.DISPLAY_QUEUE_EMPTY.sendTo(player)
                    return
                }
                ServerMessage.DISPLAY_QUEUE_HEADER.sendTo(player)
                data.queue.forEachIndexed { i, entry -> ServerMessage.DISPLAY_QUEUE_ENTRY.sendTo(player, (i + 1).toString(), entry.url) }
            }

            else -> ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
        }
    }

    /**
     * Applies [mutate] to [data]'s Sync Group sibling too, if it has one, and persists it. No-op
     * for an unlinked display.
     */
    private fun mirrorToSibling(data: PaperDisplayData, mutate: (PaperDisplayData) -> Unit) {
        val sibling = data.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData } ?: return
        mutate(sibling)
        runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
    }
}

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display queue` commands.
 */
@ModLoaderOnly
object VanillaQueueCommand {
    fun execute(ctx: CommandContext<CommandSourceStack>, token: String, action: String, url: String?, lang: String?) {
        val player = ctx.source.entity as? ServerPlayer ?: run {
            ctx.source.sendFailure(literalText("Players only."))
            return
        }

        val data = resolveVanillaDisplayTarget(player, token) as? VanillaDisplayData ?: return

        if (!PlaybackPermissions.canSetVideo(PlaybackContexts.of(data, player.uuid, VanillaDisplayActions.isAdmin(player)))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        when (action) {
            "add" -> {
                if (url == null) {
                    ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
                    return
                }
                if (!MediaUrlPolicy.isAllowed(url)) {
                    ServerMessage.INVALID_URL.sendTo(player)
                    return
                }
                CustomMediaGate.refusalKey(
                    url,
                    VanillaServerState.config.settings.customMediaPolicy,
                    VanillaPermissions.has(player, VanillaServerState.config.permissions.custom, VanillaPermissions.Fallback.EVERYONE),
                    player.uuid,
                )?.let { return MessageUtil.sendMessage(player, it) }
                if (data.queue.size >= VanillaServerState.config.settings.maxQueueSize) {
                    ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)
                    return
                }

                val entry = QueueEntry(url, MediaUrlPolicy.sanitizeLang(lang ?: ""))
                data.queue.add(entry)
                ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
                mirrorToSibling(data) { it.queue.add(entry) }
                ServerMessage.SETTED_QUEUE_ADD.sendTo(player, data.queue.size.toString())
            }

            "remove" -> {
                val index = url?.toIntOrNull()
                if (index == null || index < 1 || index > data.queue.size) {
                    ServerMessage.DISPLAY_QUEUE_INDEX.sendTo(player)
                    return
                }
                data.queue.removeAt(index - 1)
                ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
                mirrorToSibling(data) { if (index - 1 < it.queue.size) it.queue.removeAt(index - 1) }
                ServerMessage.SETTED_QUEUE_REMOVE.sendTo(player)
            }

            "clear" -> {
                data.queue.clear()
                ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
                mirrorToSibling(data) { it.queue.clear() }
                ServerMessage.SETTED_QUEUE_CLEAR.sendTo(player)
            }

            "skip" -> {
                if (!TimelineManager.skipQueue(data)) {
                    ServerMessage.DISPLAY_QUEUE_EMPTY.sendTo(player)
                    return
                }
                ServerMessage.SETTED_QUEUE_SKIP.sendTo(player)
            }

            "list" -> {
                if (data.queue.isEmpty()) {
                    ServerMessage.DISPLAY_QUEUE_EMPTY.sendTo(player)
                    return
                }
                ServerMessage.DISPLAY_QUEUE_HEADER.sendTo(player)
                data.queue.forEachIndexed { i, entry -> ServerMessage.DISPLAY_QUEUE_ENTRY.sendTo(player, (i + 1).toString(), entry.url) }
            }
        }
    }

    /**
     * Applies [mutate] to [data]'s Sync Group sibling too, if it has one, and persists it. No-op
     * for an unlinked display.
     */
    private fun mirrorToSibling(data: VanillaDisplayData, mutate: (VanillaDisplayData) -> Unit) {
        val sibling = data.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData } ?: return
        mutate(sibling)
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
    }
}
