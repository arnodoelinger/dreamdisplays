package com.dreamdisplays.platform.client.displays

import com.dreamdisplays.api.watchparty.WatchPartySession
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.watchparty.WatchPartyTarget
import com.dreamdisplays.platform.client.Initializer
import java.util.UUID

/** Lets the core watch-party commands act on a [DisplayScreen]. */
internal class ScreenWatchPartyTarget(private val screen: DisplayScreen) : WatchPartyTarget {
    override val displayId: UUID get() = screen.uuid
    override val watchParty: WatchPartySession? get() = screen.watchParty
    override val canStartHere: Boolean get() = screen.canStartWatchPartyHere
    override val canCloseHere: Boolean get() = screen.canCloseWatchPartyHere

    override var localReady: Boolean
        get() = screen.localWatchPartyReady
        set(value) {
            screen.localWatchPartyReady = value
        }

    override val positionMs: Long get() = screen.currentTimeNanos / 1_000_000L

    override fun send(packet: DreamPacket) = Initializer.sendPacket(packet)
}
