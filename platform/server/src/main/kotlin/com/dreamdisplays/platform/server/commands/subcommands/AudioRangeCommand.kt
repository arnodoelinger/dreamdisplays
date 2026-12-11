package com.dreamdisplays.platform.server.commands.subcommands

import com.dreamdisplays.api.playback.model.AudioRange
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
 * Handles the `/display audiorange` command. Sets the max distance in blocks the display the
 * player is looking at (or a remote id) can be heard at -- the same setting the menu's Audio
 * range slider controls, just reachable without opening the menu. `auto` (or `reset`/`default`)
 * clears it back to "use each viewer's own default".
 */
@PaperOnly
class AudioRangeCommand : SubCommand {
    override val name = "audiorange"
    override val permission = PaperServer.config.permissions.lock
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return
        val token = args.getOrNull(0) ?: "this"

        val data = resolvePaperDisplayTarget(sender, player, token) as? PaperDisplayData ?: return

        val requested = args.getOrNull(1)
        if (requested == null) {
            ServerMessage.CURRENT_AUDIO_RANGE.sendTo(player, audioRangeLabel(data.audioRange))
            return
        }

        val parsed = parseAudioRange(requested)
        if (parsed == INVALID) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return
        }

        val isAdmin = player.hasPermission(PaperServer.config.permissions.deleteOthers)
        if (!PlaybackPermissions.canChangeAudioRange(PlaybackContexts.of(data, player.uniqueId, isAdmin))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        data.audioRange = parsed
        runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
        DisplayManager.broadcastUpdate(data)
        ServerMessage.SETTED_AUDIO_RANGE.sendTo(player)
    }
}

/** Sentinel distinguishing "couldn't parse" from a valid `null` (auto/reset) result. */
private val INVALID: Int? = -1

/**
 * `null` for "auto"/"reset"/"default", a positive block count for a number, or [INVALID] for
 * anything else (including zero or negative numbers).
 */
private fun parseAudioRange(raw: String): Int? = when (raw.lowercase()) {
    "auto", "reset", "default" -> null
    else -> raw.toIntOrNull()?.takeIf { AudioRange.isValid(it) } ?: INVALID
}

private fun audioRangeLabel(blocks: Int?): String = blocks?.toString() ?: "Auto"

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display audiorange` command.
 */
@ModLoaderOnly
object VanillaAudioRangeCommand {
    /**
     * Reads or sets the targeted display's audio range, after validating owner/admin permission.
     */
    fun execute(ctx: CommandContext<CommandSourceStack>, token: String, requested: String?): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }

        val data = resolveVanillaDisplayTarget(player, token) as? VanillaDisplayData ?: return 0

        if (requested == null) {
            ServerMessage.CURRENT_AUDIO_RANGE.sendTo(player, audioRangeLabel(data.audioRange))
            return 1
        }

        val parsed = parseAudioRange(requested)
        if (parsed == INVALID) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return 0
        }

        if (!PlaybackPermissions.canChangeAudioRange(
                PlaybackContexts.of(data, player.uuid, VanillaDisplayActions.isAdmin(player))
            )
        ) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return 0
        }

        data.audioRange = parsed
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
        val receivers = DisplayManager.getReceivers(data, ctx.source.server)
        VanillaPacketUtil.sendDisplayInfo(receivers, data)
        ServerMessage.SETTED_AUDIO_RANGE.sendTo(player)
        return 1
    }
}
