package com.dreamdisplays.platform.client.feature.fullscreen

import com.dreamdisplays.core.protocol.common.packets.FullscreenState
import net.minecraft.client.Minecraft
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * [FullscreenSessions] queue of states waiting for their display or for
 * the world to settle.
 */
abstract class AbstractFullscreenSessions : FullscreenSessions {
    protected val pending = ConcurrentHashMap<UUID, Pending>()

    protected class Pending(val state: FullscreenState, val queuedAtMs: Long, var deadlineMs: Long = 0L)

    override fun reset() {
        pending.clear()
    }

    /**
     * `true` once the player's chunk is loaded.
     */
    protected fun isClientReady(): Boolean = runCatching {
        val mc = Minecraft.getInstance()
        val player = mc.player ?: return@runCatching false
        val level = mc.level ?: return@runCatching false
        level.isLoaded(player.blockPosition())
    }.getOrDefault(false)
}
