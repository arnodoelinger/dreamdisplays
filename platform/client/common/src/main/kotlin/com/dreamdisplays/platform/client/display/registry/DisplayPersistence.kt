package com.dreamdisplays.platform.client.display.registry

import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage

/**
 * Restores a server's saved displays on join and saves them on leave
 * and shutdown.
 */
object DisplayPersistence : ClientSystem("display-persistence", Stage.DISPLAYS) {
    override fun onWorldJoin(serverId: String) {
        LiveDisplays.current.loadScreensForServer(serverId)
    }

    override fun onWorldLeave() = saveAndUnload(UnloadReason.DISCONNECT)

    override fun onStop() = saveAndUnload(UnloadReason.SHUTDOWN)

    private fun saveAndUnload(reason: UnloadReason) {
        val displays = LiveDisplays.current
        displays.saveAllScreens()
        displays.unloadAll(reason)
    }
}
