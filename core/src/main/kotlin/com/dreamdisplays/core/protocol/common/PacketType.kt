package com.dreamdisplays.core.protocol.common

import com.dreamdisplays.core.protocol.PacketKind
import com.dreamdisplays.core.protocol.common.packets.AdminDeleteDisplay
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminSetAllPowered
import com.dreamdisplays.core.protocol.common.packets.AdminSetLoop
import com.dreamdisplays.core.protocol.common.packets.AdminSetPowered
import com.dreamdisplays.core.protocol.common.packets.ClearCache
import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.core.protocol.common.packets.DisplayDelete
import com.dreamdisplays.core.protocol.common.packets.DisplayInfo
import com.dreamdisplays.core.protocol.common.packets.DisplaySync
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.protocol.common.packets.FullscreenAck
import com.dreamdisplays.core.protocol.common.packets.FullscreenState
import com.dreamdisplays.core.protocol.common.packets.PipPin
import com.dreamdisplays.core.protocol.common.packets.PlaybackCommand
import com.dreamdisplays.core.protocol.common.packets.QueueAdd
import com.dreamdisplays.core.protocol.common.packets.RadiusPreview
import com.dreamdisplays.core.protocol.common.packets.RemotePlaybackToggle
import com.dreamdisplays.core.protocol.common.packets.ReportDisplay
import com.dreamdisplays.core.protocol.common.packets.ReportDuration
import com.dreamdisplays.core.protocol.common.packets.RequestSync
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.core.protocol.common.packets.SetDisplaysEnabled
import com.dreamdisplays.core.protocol.common.packets.SetLocked
import com.dreamdisplays.core.protocol.common.packets.SetLoop
import com.dreamdisplays.core.protocol.common.packets.SetAudioRange
import com.dreamdisplays.core.protocol.common.packets.SetMode
import com.dreamdisplays.core.protocol.common.packets.SetPowered
import com.dreamdisplays.core.protocol.common.packets.SetVideo
import com.dreamdisplays.core.protocol.common.packets.WatchPartyControl
import com.dreamdisplays.core.protocol.common.packets.WatchPartyStart
import com.dreamdisplays.core.protocol.common.packets.WatchPartyState
import com.dreamdisplays.shared.protocol.PacketDirection
import kotlinx.serialization.KSerializer
import kotlin.reflect.KClass

/**
 * Packet types.
 */
enum class PacketType(
    override val id: Int,
    override val packetClass: KClass<out DreamPacket>,
    override val direction: PacketDirection,
    override val serializer: KSerializer<out DreamPacket>,
) : PacketKind<DreamPacket, PacketDirection> {
    CLIENT_HELLO(1, ClientHello::class, PacketDirection.CLIENT_TO_SERVER, ClientHello.serializer()),
    SERVER_HELLO(2, ServerHello::class, PacketDirection.SERVER_TO_CLIENT, ServerHello.serializer()),
    DISPLAY_INFO(3, DisplayInfo::class, PacketDirection.SERVER_TO_CLIENT, DisplayInfo.serializer()),
    DISPLAY_DELETE(4, DisplayDelete::class, PacketDirection.BIDIRECTIONAL, DisplayDelete.serializer()),
    DISPLAY_SYNC(5, DisplaySync::class, PacketDirection.BIDIRECTIONAL, DisplaySync.serializer()),
    REQUEST_SYNC(6, RequestSync::class, PacketDirection.CLIENT_TO_SERVER, RequestSync.serializer()),
    SET_VIDEO(7, SetVideo::class, PacketDirection.CLIENT_TO_SERVER, SetVideo.serializer()),
    SET_LOCKED(8, SetLocked::class, PacketDirection.CLIENT_TO_SERVER, SetLocked.serializer()),
    REPORT_DISPLAY(9, ReportDisplay::class, PacketDirection.CLIENT_TO_SERVER, ReportDisplay.serializer()),
    SET_DISPLAYS_ENABLED(10, SetDisplaysEnabled::class, PacketDirection.BIDIRECTIONAL, SetDisplaysEnabled.serializer()),
    CLEAR_CACHE(11, ClearCache::class, PacketDirection.SERVER_TO_CLIENT, ClearCache.serializer()),
    PLAYBACK_COMMAND(12, PlaybackCommand::class, PacketDirection.CLIENT_TO_SERVER, PlaybackCommand.serializer()),
    SET_MODE(13, SetMode::class, PacketDirection.CLIENT_TO_SERVER, SetMode.serializer()),
    WATCH_PARTY_START(14, WatchPartyStart::class, PacketDirection.CLIENT_TO_SERVER, WatchPartyStart.serializer()),
    WATCH_PARTY_CONTROL(15, WatchPartyControl::class, PacketDirection.CLIENT_TO_SERVER, WatchPartyControl.serializer()),
    WATCH_PARTY_STATE(16, WatchPartyState::class, PacketDirection.SERVER_TO_CLIENT, WatchPartyState.serializer()),
    FULLSCREEN_STATE(17, FullscreenState::class, PacketDirection.SERVER_TO_CLIENT, FullscreenState.serializer()),
    FULLSCREEN_ACK(18, FullscreenAck::class, PacketDirection.CLIENT_TO_SERVER, FullscreenAck.serializer()),
    RADIUS_PREVIEW(19, RadiusPreview::class, PacketDirection.SERVER_TO_CLIENT, RadiusPreview.serializer()),
    PIP_PIN(20, PipPin::class, PacketDirection.CLIENT_TO_SERVER, PipPin.serializer()),
    REPORT_DURATION(21, ReportDuration::class, PacketDirection.CLIENT_TO_SERVER, ReportDuration.serializer()),
    REMOTE_PLAYBACK_TOGGLE(22, RemotePlaybackToggle::class, PacketDirection.SERVER_TO_CLIENT, RemotePlaybackToggle.serializer()),
    SET_LOOP(23, SetLoop::class, PacketDirection.CLIENT_TO_SERVER, SetLoop.serializer()),
    SET_AUDIO_RANGE(24, SetAudioRange::class, PacketDirection.CLIENT_TO_SERVER, SetAudioRange.serializer()),
    QUEUE_ADD(25, QueueAdd::class, PacketDirection.CLIENT_TO_SERVER, QueueAdd.serializer()),
    SET_POWERED(26, SetPowered::class, PacketDirection.CLIENT_TO_SERVER, SetPowered.serializer()),
    ADMIN_DISPLAY_LIST(27, AdminDisplayList::class, PacketDirection.SERVER_TO_CLIENT, AdminDisplayList.serializer()),
    ADMIN_SET_POWERED(28, AdminSetPowered::class, PacketDirection.CLIENT_TO_SERVER, AdminSetPowered.serializer()),
    ADMIN_SET_LOOP(29, AdminSetLoop::class, PacketDirection.CLIENT_TO_SERVER, AdminSetLoop.serializer()),
    ADMIN_DELETE_DISPLAY(30, AdminDeleteDisplay::class, PacketDirection.CLIENT_TO_SERVER, AdminDeleteDisplay.serializer()),
    ADMIN_SET_ALL_POWERED(31, AdminSetAllPowered::class, PacketDirection.CLIENT_TO_SERVER, AdminSetAllPowered.serializer()),
}
