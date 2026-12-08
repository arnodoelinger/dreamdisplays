package com.dreamdisplays.core.protocol.proxy

import com.dreamdisplays.core.protocol.PacketKind
import com.dreamdisplays.core.protocol.proxy.packets.ApplyFullscreen
import com.dreamdisplays.core.protocol.proxy.packets.ApplyNetworkWatchParty
import com.dreamdisplays.core.protocol.proxy.packets.BackendDisplayIndex
import com.dreamdisplays.core.protocol.proxy.packets.BackendHello
import com.dreamdisplays.core.protocol.proxy.packets.ClockProbe
import com.dreamdisplays.core.protocol.proxy.packets.ClockReply
import com.dreamdisplays.core.protocol.proxy.packets.CloseNetworkWatchParty
import com.dreamdisplays.core.protocol.proxy.packets.DisplayTokenResolved
import com.dreamdisplays.core.protocol.proxy.packets.JoinNetworkWatchParty
import com.dreamdisplays.core.protocol.proxy.packets.ListNetworkSessions
import com.dreamdisplays.core.protocol.proxy.packets.NetworkFullscreenAck
import com.dreamdisplays.core.protocol.proxy.packets.NetworkSessionList
import com.dreamdisplays.core.protocol.proxy.packets.NetworkWatchPartyState
import com.dreamdisplays.core.protocol.proxy.packets.PlayerFullscreenMinimized
import com.dreamdisplays.core.protocol.proxy.packets.PlayerLeftNetwork
import com.dreamdisplays.core.protocol.proxy.packets.PlayerReady
import com.dreamdisplays.core.protocol.proxy.packets.PlayerTransferring
import com.dreamdisplays.core.protocol.proxy.packets.ProxyPacket
import com.dreamdisplays.core.protocol.proxy.packets.ProxyWelcome
import com.dreamdisplays.core.protocol.proxy.packets.ReplayForPlayer
import com.dreamdisplays.core.protocol.proxy.packets.ResolveDisplayToken
import com.dreamdisplays.core.protocol.proxy.packets.StartNetworkFullscreen
import com.dreamdisplays.core.protocol.proxy.packets.StartNetworkWatchParty
import com.dreamdisplays.core.protocol.proxy.packets.StopNetworkFullscreen
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 * Append-only `dreamdisplays:proxy` packet type IDs: the ids are the wire format.
 */
enum class ProxyPacketType(
    override val id: Int,
    override val packetClass: KClass<out ProxyPacket>,
    override val direction: ProxyPacketDirection,
    override val serializer: KSerializer<out ProxyPacket>,
) : PacketKind<ProxyPacket, ProxyPacketDirection> {
    BACKEND_HELLO(1, BackendHello::class, ProxyPacketDirection.BACKEND_TO_PROXY, BackendHello.serializer()),
    PROXY_WELCOME(2, ProxyWelcome::class, ProxyPacketDirection.PROXY_TO_BACKEND, ProxyWelcome.serializer()),
    CLOCK_PROBE(3, ClockProbe::class, ProxyPacketDirection.BACKEND_TO_PROXY, ClockProbe.serializer()),
    CLOCK_REPLY(4, ClockReply::class, ProxyPacketDirection.PROXY_TO_BACKEND, ClockReply.serializer()),
    START_NETWORK_FULLSCREEN(5, StartNetworkFullscreen::class, ProxyPacketDirection.BACKEND_TO_PROXY, StartNetworkFullscreen.serializer()),
    APPLY_FULLSCREEN(6, ApplyFullscreen::class, ProxyPacketDirection.PROXY_TO_BACKEND, ApplyFullscreen.serializer()),
    STOP_NETWORK_FULLSCREEN(7, StopNetworkFullscreen::class, ProxyPacketDirection.BIDIRECTIONAL, StopNetworkFullscreen.serializer()),
    NETWORK_FULLSCREEN_ACK(8, NetworkFullscreenAck::class, ProxyPacketDirection.BACKEND_TO_PROXY, NetworkFullscreenAck.serializer()),
    LIST_NETWORK_SESSIONS(9, ListNetworkSessions::class, ProxyPacketDirection.BACKEND_TO_PROXY, ListNetworkSessions.serializer()),
    NETWORK_SESSION_LIST(10, NetworkSessionList::class, ProxyPacketDirection.PROXY_TO_BACKEND, NetworkSessionList.serializer()),
    PLAYER_READY(11, PlayerReady::class, ProxyPacketDirection.BACKEND_TO_PROXY, PlayerReady.serializer()),
    REPLAY_FOR_PLAYER(12, ReplayForPlayer::class, ProxyPacketDirection.PROXY_TO_BACKEND, ReplayForPlayer.serializer()),
    PLAYER_TRANSFERRING(13, PlayerTransferring::class, ProxyPacketDirection.PROXY_TO_BACKEND, PlayerTransferring.serializer()),
    PLAYER_LEFT_NETWORK(14, PlayerLeftNetwork::class, ProxyPacketDirection.PROXY_TO_BACKEND, PlayerLeftNetwork.serializer()),
    START_NETWORK_WATCH_PARTY(15, StartNetworkWatchParty::class, ProxyPacketDirection.BACKEND_TO_PROXY, StartNetworkWatchParty.serializer()),
    APPLY_NETWORK_WATCH_PARTY(16, ApplyNetworkWatchParty::class, ProxyPacketDirection.PROXY_TO_BACKEND, ApplyNetworkWatchParty.serializer()),
    JOIN_NETWORK_WATCH_PARTY(17, JoinNetworkWatchParty::class, ProxyPacketDirection.PROXY_TO_BACKEND, JoinNetworkWatchParty.serializer()),
    NETWORK_WATCH_PARTY_STATE(18, NetworkWatchPartyState::class, ProxyPacketDirection.BIDIRECTIONAL, NetworkWatchPartyState.serializer()),
    CLOSE_NETWORK_WATCH_PARTY(19, CloseNetworkWatchParty::class, ProxyPacketDirection.BIDIRECTIONAL, CloseNetworkWatchParty.serializer()),
    RESOLVE_DISPLAY_TOKEN(20, ResolveDisplayToken::class, ProxyPacketDirection.BIDIRECTIONAL, ResolveDisplayToken.serializer()),
    DISPLAY_TOKEN_RESOLVED(21, DisplayTokenResolved::class, ProxyPacketDirection.BIDIRECTIONAL, DisplayTokenResolved.serializer()),
    PLAYER_FULLSCREEN_MINIMIZED(22, PlayerFullscreenMinimized::class, ProxyPacketDirection.BACKEND_TO_PROXY, PlayerFullscreenMinimized.serializer()),
    BACKEND_DISPLAY_INDEX(23, BackendDisplayIndex::class, ProxyPacketDirection.BACKEND_TO_PROXY, BackendDisplayIndex.serializer()),
}
