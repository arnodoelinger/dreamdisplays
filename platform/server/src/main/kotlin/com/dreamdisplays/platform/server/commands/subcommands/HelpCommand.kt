package com.dreamdisplays.platform.server.commands.subcommands

//? if <1.19 {
import com.dreamdisplays.platform.server.utils.sendSystemMessage
//?}
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.server.ModLoaderOnly
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.utils.MessageUtil
import com.mojang.brigadier.context.CommandContext
import io.github.arnodoelinger.platformweaver.PaperOnly
import net.minecraft.commands.CommandSourceStack
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/**
 * Prints the help message listing every `/display` subcommand.
 *
 * Used for providing a quick reference to players for the available
 * commands and their usage.
 */
@PaperOnly
class HelpCommand : SubCommand {
    override val name = "help"
    override val permission = PaperServer.config.permissions.help
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return

        MessageUtil.sendColoredMessage(
            sender,
            $$"&7D |&f $${PaperServer.config.getMessageForPlayer(player, "displayHelpHeader")}"
        )

        fun line(key: String) {
            MessageUtil.sendColoredMessage(
                sender, $$"&f $${PaperServer.config.getMessageForPlayer(player, key)}"
            )
        }

        line("displayHelpCreate")
        line("displayHelpVideo")
        line("displayHelpName")
        line("displayHelpInfo")
        line("displayHelpDelete")
        line("displayHelpList")
        line("displayHelpFullscreen")
        line("displayHelpSchedule")
        line("displayHelpLoop")
        line("displayHelpPower")
        line("displayHelpAudioRange")
        line("displayHelpLink")
        line("displayHelpUnlink")
        line("displayHelpQueue")
        line("displayHelpStats")
        line("displayHelpReload")
        line("displayHelpAdmin")
        line("displayHelpOn")
        line("displayHelpOff")
        line("displayHelpHelp")
    }
}

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display help` command.
 */
@ModLoaderOnly
object VanillaHelpCommand {
    /**
     * Prints the help message listing every `/display` subcommand.
     */
    fun execute(ctx: CommandContext<CommandSourceStack>) {
        val player = ctx.source.entity as? ServerPlayer
        val config = VanillaServerState.config

        /**
         * Prints the localized message for [key] to the player, or to
         * the command source if not a player.
         */
        fun line(key: String) {
            val msg = config.getMessageForPlayer(player, key)
            MessageUtil.sendColoredMessage(player ?: return, msg)
        }

        val header = config.getMessageForPlayer(player, "displayHelpHeader")
        MessageUtil.sendColoredMessage(player ?: run {
            ctx.source.sendSystemMessage(literalText("D | Help"))
            return
        }, header)

        line("displayHelpCreate")
        line("displayHelpVideo")
        line("displayHelpName")
        line("displayHelpInfo")
        line("displayHelpDelete")
        line("displayHelpList")
        line("displayHelpFullscreen")
        line("displayHelpSchedule")
        line("displayHelpLoop")
        line("displayHelpPower")
        line("displayHelpAudioRange")
        line("displayHelpLink")
        line("displayHelpUnlink")
        line("displayHelpQueue")
        line("displayHelpStats")
        line("displayHelpReload")
        line("displayHelpAdmin")
        line("displayHelpOn")
        line("displayHelpOff")
        line("displayHelpHelp")
    }
}
