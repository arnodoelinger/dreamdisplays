@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.common.packets

import com.dreamdisplays.core.protocol.common.UuidSerializer
import com.dreamdisplays.core.protocol.common.ZERO_UUID
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import java.util.*

/**
 * One row of the server-wide Admin screen (`/display admin`): a snapshot of a single display,
 * already formatted server-side (owner name resolved, world name resolved) so the client never
 * needs its own copy of that lookup logic.
 */
@Serializable
data class AdminDisplaySummary(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val ownerId: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(3) val ownerName: String = "",
    @ProtoNumber(4) val world: String = "",
    @ProtoNumber(5) val x: Int = 0,
    @ProtoNumber(6) val y: Int = 0,
    @ProtoNumber(7) val z: Int = 0,
    @ProtoNumber(8) val url: String = "",
    @ProtoNumber(9) val powered: Boolean = true,
    @ProtoNumber(10) val loop: Boolean = false,
    @ProtoNumber(11) val locked: Boolean = true,
    // Whether this display is paired with another in a Sync Group (DisplayData.linkedTo != null) --
    // distinct from [modeLabel] already saying "SYNCED" for PlaybackMode.SYNCED, which is a
    // different concept (nearby-player playback sync, not a linked pair).
    @ProtoNumber(12) val linked: Boolean = false,
    @ProtoNumber(13) val modeLabel: String = "",
)

/**
 * Server reply to `/display admin`: every display currently loaded on the server, for the
 * requesting operator's Admin screen.
 */
@Serializable
data class AdminDisplayList(
    @ProtoNumber(1) val displays: List<AdminDisplaySummary> = [],
) : DreamPacket {
    companion object {
        /**
         * Most rows one [AdminDisplayList] may carry.
         *
         * Each summary runs a couple of hundred bytes once its two UUIDs and URL are counted, and
         * the whole listing travels as a single custom payload -- so an uncapped list on a server
         * with thousands of displays would build a payload near (or past) the packet-size ceiling
         * and drop the very admin who opened the screen. The cap keeps the screen usable on any
         * server size; the server tells the admin when it has truncated.
         */
        const val MAX_ROWS: Int = 500
    }
}

/**
 * Admin action: forces a specific display's `powered` state, bypassing the usual
 * physical-proximity check (the Admin screen manages displays server-wide, not just nearby ones).
 * The server re-checks the sender's admin permission regardless of how the packet was reached.
 */
@Serializable
data class AdminSetPowered(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val powered: Boolean = true,
) : DreamPacket

/**
 * Admin action: forces a specific display's `loop` state, bypassing the usual
 * physical-proximity check.
 */
@Serializable
data class AdminSetLoop(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val loop: Boolean = true,
) : DreamPacket

/**
 * Admin action: deletes a display outright, bypassing the usual physical-proximity check.
 */
@Serializable
data class AdminDeleteDisplay(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Admin bulk action: the Admin screen's "Enable all" / "Disable all" button -- forces every
 * display currently loaded on the server to the given `powered` state in one go.
 */
@Serializable
data class AdminSetAllPowered(
    @ProtoNumber(1) val powered: Boolean = true,
) : DreamPacket
