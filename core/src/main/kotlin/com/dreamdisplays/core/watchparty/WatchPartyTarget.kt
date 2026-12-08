package com.dreamdisplays.core.watchparty

import com.dreamdisplays.api.watchparty.WatchPartySession
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import java.util.UUID

/**
 * The display a watch party command acts on.
 */
interface WatchPartyTarget {
    val displayId: UUID
    val watchParty: WatchPartySession?
    val canStartHere: Boolean
    val canCloseHere: Boolean
    var localReady: Boolean
    val positionMs: Long

    fun send(packet: DreamPacket)
}
