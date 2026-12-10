package com.dreamdisplays.platform.server.commands.subcommands

import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.server.ModLoaderOnly
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.utils.net.DisplayActions
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions
import com.dreamdisplays.platform.server.utils.sendTo
import com.mojang.brigadier.context.CommandContext
import io.github.arnodoelinger.platformweaver.PaperOnly
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.level.ServerPlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/**
 * Handles the `/display admin` command: sends the requesting operator the full server-wide
 * display listing and opens their Admin screen. Gated to
 * [com.dreamdisplays.core.server.config.ServerConfigModel.PermissionsSection.deleteOthers] -- the
 * same "staff" node that already gates every other cross-player moderation action (delete
 * others' displays, bypass the lock, etc.) -- rather than a new permission node of its own.
 */
@PaperOnly
class AdminCommand : SubCommand {
    override val name = "admin"
    override val permission = PaperServer.config.permissions.deleteOthers
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = sender as? Player ?: return
        val displays = DisplayActions.adminListDisplays(player)
        if (displays.isEmpty()) {
            ServerMessage.NO_DISPLAYS_FOUND.sendTo(player)
            return
        }
        DisplayActions.sendAdminList(player)
    }
}

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display admin` command.
 */
@ModLoaderOnly
object VanillaAdminCommand {
    /**
     * Sends the requesting operator the full server-wide display listing and opens their Admin screen.
     */
    fun execute(ctx: CommandContext<CommandSourceStack>): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }

        val displays = VanillaDisplayActions.adminListDisplays(player)
        if (displays.isEmpty()) {
            ServerMessage.NO_DISPLAYS_FOUND.sendTo(player)
            return 1
        }
        VanillaDisplayActions.sendAdminList(player)
        return 1
    }
}
