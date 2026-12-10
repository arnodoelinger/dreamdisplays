package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.server.utils.net.V2PlayerTracker
import com.dreamdisplays.core.server.utils.net.PacketFailureLog
import com.dreamdisplays.shared.capability.ServerFeature
import com.dreamdisplays.shared.playback.FullscreenAckAction
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.WatchPartyAction
import com.dreamdisplays.shared.protocol.PacketDirection
import com.dreamdisplays.core.protocol.common.PacketRegistry
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.network.protocol.V2Payload
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.managers.PlayerManager
import com.dreamdisplays.platform.server.playback.FullscreenBroadcastManager
import com.dreamdisplays.platform.server.playback.PipPinManager
import com.dreamdisplays.platform.server.proxy.VanillaProxyBridge
import com.dreamdisplays.platform.server.utils.RegionUtil
import io.github.arnodoelinger.platformweaver.NeoForgeOnly
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.registration.PayloadRegistrar
import org.slf4j.LoggerFactory

/**
 * Protocol-v2 networking for the `NeoForge` flavor.
 */
@NeoForgeOnly
object NeoForgeV2Networking {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Encodes [packet] once and sends it to every player in [players].
     */
    fun send(players: List<ServerPlayer>, packet: DreamPacket) {
        if (players.isEmpty()) return
        val bytes = runCatching { PacketRegistry.encode(packet) }
            .onFailure { logger.warn("Failed to encode v2 packet", it) }
            .getOrNull() ?: return
        players.forEach { player ->
            runCatching { PacketDistributor.sendToPlayer(player, V2Payload(bytes)) }
        }
    }

    /**
     * Registers the single v2 envelope receiver against [registrar]. Must be called exactly once total for the whole
     * mod.
     */
    fun registerReceivers(registrar: PayloadRegistrar) {
        //? if >=1.21.11 {
        registrar.playBidirectional(
            V2Payload.TYPE, V2Payload.CODEC,
            { payload, context ->
                runCatching {
                    val player = context.player() as ServerPlayer
                    dispatch(
                        player,
                        RegionUtil.playerServer(player),
                        PacketRegistry.decode(payload.bytes, PacketDirection.CLIENT_TO_SERVER) ?: return@runCatching,
                    )
                }.onFailure { e ->
                    val sender = context.player()
                    PacketFailureLog.report(sender.uuid, sender.name.string, e)
                }
            },
            clientHandler { payload, _ -> DreamDisplaysInit.onV2Packet(payload.bytes) },
        )
        //?} else
        /*registrar.playBidirectional(V2Payload.TYPE, V2Payload.CODEC) { payload, context ->
            if (context.flow() == net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
                runCatching {
                    val player = context.player() as ServerPlayer
                    dispatch(
                        player,
                        RegionUtil.playerServer(player),
                        PacketRegistry.decode(payload.bytes, PacketDirection.CLIENT_TO_SERVER) ?: return@runCatching,
                    )
                }.onFailure { e ->
                    val sender = context.player()
                    PacketFailureLog.report(sender.uuid, sender.name.string, e)
                }
            } else if (isClientDist) {
                DreamDisplaysInit.onV2Packet(payload.bytes)
            }
        }*/
    }

    private fun dispatch(player: ServerPlayer, server: MinecraftServer, packet: DreamPacket) {
        when (packet) {
            is ClientHello -> handleHello(player, server, packet)
            is RequestSync -> VanillaDisplayActions.requestSync(player, packet.id)
            is ReportDuration -> VanillaDisplayActions.reportDuration(player, packet.id, packet.durationMs)
            is DisplayDelete -> VanillaDisplayActions.delete(player, server, packet.id)
            is ReportDisplay -> DisplayManager.report(packet.id, player, server)
            is SetVideo -> VanillaDisplayActions.setVideo(player, server, packet.id, packet.url, packet.lang)
            is SetLocked -> VanillaDisplayActions.setAccess(player, server, packet.id, packet.accessLevel())
            is SetLoop -> VanillaDisplayActions.setLoop(player, server, packet.id, packet.loop)
            is SetPowered -> VanillaDisplayActions.setPowered(player, server, packet.id, packet.powered)
            is SetAudioRange -> VanillaDisplayActions.setAudioRange(player, server, packet.id, packet.range.takeIf { it > 0 })
            is QueueAdd -> VanillaDisplayActions.queueAdd(player, server, packet.id, packet.url, packet.lang)
            is SetMode -> VanillaDisplayActions.setMode(
                player,
                server,
                packet.id,
                PlaybackMode.fromWire(packet.mode),
                packet.positionMs
            )

            is PlaybackCommand -> PlaybackAction.fromWire(packet.action)?.let {
                VanillaDisplayActions.playbackCommand(player, packet.id, it, packet.positionMs)
            }

            is WatchPartyStart -> VanillaDisplayActions.watchPartyStart(player, packet.id, packet.url, packet.lang)
            is WatchPartyControl -> WatchPartyAction.fromWire(packet.action)?.let {
                VanillaDisplayActions.watchPartyControl(player, packet.id, it, packet.positionMs)
            }

            is SetDisplaysEnabled -> PlayerManager.setDisplaysEnabled(player.uuid, packet.enabled)
            is FullscreenAck -> FullscreenBroadcastManager.handleAck(
                packet.sessionId, player.uuid, FullscreenAckAction.fromWire(packet.action),
            )

            is PipPin -> if (packet.pinned) {
                PipPinManager.pin(player.uuid, packet.id)
            } else {
                PipPinManager.unpin(player.uuid, packet.id)
            }

            is AdminSetPowered -> {
                VanillaDisplayActions.adminSetPowered(player, server, packet.id, packet.powered)
                VanillaDisplayActions.sendAdminList(player)
            }

            is AdminSetLoop -> {
                VanillaDisplayActions.adminSetLoop(player, server, packet.id, packet.loop)
                VanillaDisplayActions.sendAdminList(player)
            }

            is AdminDeleteDisplay -> {
                VanillaDisplayActions.adminDelete(player, packet.id)
                VanillaDisplayActions.sendAdminList(player)
            }

            is AdminSetAllPowered -> {
                VanillaDisplayActions.adminSetAllPowered(player, server, packet.powered)
                VanillaDisplayActions.sendAdminList(player)
            }

            else -> logger.debug("Ignoring non-serverbound v2 packet {}.", packet::class.simpleName)
        }
    }

    private fun handleHello(player: ServerPlayer, server: MinecraftServer, hello: ClientHello) {
        if (V2PlayerTracker.isV2(player.uuid)) return
        V2PlayerTracker.markV2(player.uuid, hello)
        send(
            [player],
            ServerHello(
                isPremium = VanillaDisplayActions.isPremium(player),
                isAdmin = VanillaDisplayActions.isAdmin(player),
                isReportingEnabled = VanillaServerState.config.settings.webhookUrl.isNotEmpty(),
                allowedFeatures = ServerFeature.playbackFeatureWires,
                defaultVolume = VanillaServerState.config.settings.defaultVolume,
                maxDisplays = VanillaDisplayActions.maxDisplaysFor(player),
            ),
        )
        VanillaDisplayActions.recordVersionAndCheckUpdates(player, hello.modVersion)
        VanillaDisplayActions.sendAllDisplays(player, server)
        FullscreenBroadcastManager.onPlayerJoin(player.uuid)
        PipPinManager.onPlayerJoin(player.uuid)
        VanillaProxyBridge.onPlayerReady(player, server)
    }
}
