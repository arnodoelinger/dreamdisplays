package com.dreamdisplays.core.watchparty

import com.dreamdisplays.api.playback.model.WatchPartyAction
import com.dreamdisplays.core.protocol.common.packets.WatchPartyControl
import com.dreamdisplays.core.protocol.common.packets.WatchPartyStart

/**
 * Emits the local player's watch party intents.
 *
 * Outbound only: the server echoes back the authoritative state.
 */
class WatchPartyCommands(private val target: WatchPartyTarget) {
    /**
     * Starts a watch party with [url]; the local player becomes host.
     */
    fun start(url: String, lang: String) {
        if (!target.canStartHere) return
        if (url.isNotEmpty()) target.send(WatchPartyStart(target.displayId, url, lang))
    }

    /**
     * Marks the local player ready or not ready in the active watch party.
     */
    fun setReady(ready: Boolean) {
        if (target.watchParty == null) return
        target.localReady = ready
        send(if (ready) WatchPartyAction.READY else WatchPartyAction.UNREADY)
    }

    /**
     * Host action: starts the countdown.
     */
    fun begin() = hostAction(WatchPartyAction.BEGIN)

    /**
     * Host action: ends the party, freezing on the final frame.
     */
    fun end() = hostAction(WatchPartyAction.END)

    /**
     * Host action: restarts an ended party from preparation.
     */
    fun restart() = hostAction(WatchPartyAction.RESTART)

    /**
     * Closes the party, handing the display back to its base mode.
     */
    fun close() {
        if (!target.canCloseHere) return
        send(WatchPartyAction.CLOSE)
    }

    private fun hostAction(action: WatchPartyAction) {
        if (target.watchParty?.isHost != true) return
        send(action)
    }

    private fun send(action: WatchPartyAction) {
        target.send(WatchPartyControl(target.displayId, action.wire, target.positionMs))
    }
}
