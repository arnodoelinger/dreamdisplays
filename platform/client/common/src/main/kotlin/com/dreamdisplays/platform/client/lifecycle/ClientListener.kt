package com.dreamdisplays.platform.client.lifecycle

import net.minecraft.client.Minecraft

/**
 * Receives client lifecycle events; every callback is optional.
 */
interface ClientListener {
    /**
     * Once, while the client starts; a throw aborts startup.
     */
    fun onStart() {}

    /**
     * After joining a server identified by [serverId].
     */
    fun onWorldJoin(serverId: String) {}

    /**
     * After leaving a server.
     *
     * Main thread.
     */
    fun onWorldLeave() {}

    /**
     * Every client tick at the end of the frame, in menus and in-world.
     */
    fun onTick(minecraft: Minecraft) {}

    /**
     * Once, while the client shuts down.
     */
    fun onStop() {}
}
