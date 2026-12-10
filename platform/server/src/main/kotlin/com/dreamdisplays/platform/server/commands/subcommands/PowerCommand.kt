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
 * Handles the `/display power` command. Turns the display the player is looking at (or a remote
 * id) on or off -- the same setting the menu's Powered switch controls, just reachable without
 * opening the menu.
 */
@PaperOnly
class PowerCommand : SubCommand {
    override val name = "power"
    override val permission = PaperServer.config.permissions.lock
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return
        val token = args.getOrNull(0) ?: "this"

        val data = resolvePaperDisplayTarget(sender, player, token) as? PaperDisplayData ?: return

        val requested = args.getOrNull(1)
        if (requested == null) {
            ServerMessage.CURRENT_POWERED.sendTo(player, onOffLabel(data.powered))
            return
        }

        val powered = parseOnOff(requested)
        if (powered == null) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return
        }

        val isAdmin = player.hasPermission(PaperServer.config.permissions.deleteOthers)
        if (!PlaybackPermissions.canTogglePower(PlaybackContexts.of(data, player.uniqueId, isAdmin))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }

        data.powered = powered
        runAsync { PaperServer.getInstance().storage.saveDisplay(data) }
        DisplayManager.broadcastUpdate(data)
        ServerMessage.SETTED_POWERED.sendTo(player)
    }
}

/**
 * `true` for "on"/"true"/"yes", `false` for "off"/"false"/"no", `null` for anything else.
 */
private fun parseOnOff(raw: String): Boolean? = when (raw.lowercase()) {
    "on", "true", "yes" -> true
    "off", "false", "no" -> false
    else -> null
}

private fun onOffLabel(value: Boolean): String = if (value) "On" else "Off"

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display power` command.
 */
@ModLoaderOnly
object VanillaPowerCommand {
    /**
     * Reads or sets the targeted display's powered setting, after validating owner/admin permission.
     */
    fun execute(ctx: CommandContext<CommandSourceStack>, token: String, requested: String?): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }

        val data = resolveVanillaDisplayTarget(player, token) as? VanillaDisplayData ?: return 0

        if (requested == null) {
            ServerMessage.CURRENT_POWERED.sendTo(player, onOffLabel(data.powered))
            return 1
        }

        val powered = parseOnOff(requested)
        if (powered == null) {
            ServerMessage.DISPLAY_WRONG_COMMAND.sendTo(player)
            return 0
        }

        if (!PlaybackPermissions.canTogglePower(PlaybackContexts.of(data, player.uuid, VanillaDisplayActions.isAdmin(player)))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return 0
        }

        data.powered = powered
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(data) }
        val receivers = DisplayManager.getReceivers(data, ctx.source.server)
        VanillaPacketUtil.sendDisplayInfo(receivers, data)
        ServerMessage.SETTED_POWERED.sendTo(player)
        return 1
    }
}
