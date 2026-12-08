package com.dreamdisplays.core.server.proxy

import com.dreamdisplays.core.protocol.proxy.packets.NetworkSessionInfo
import java.util.concurrent.atomic.AtomicReference

/**
 * Backend-side view of the proxy network, filled in by ProxyBridge when a
 * [com.dreamdisplays.core.protocol.proxy.packets.ProxyWelcome] / `NetworkSessionList` arrives. Platform-neutral.
 */
object ProxyNetwork {
    private val ownName = AtomicReference<String?>(null)
    private val names = AtomicReference<Set<String>>(emptySet())
    private val lastSessions = AtomicReference<List<NetworkSessionInfo>>([])

    /**
     * Every backend name currently known to the proxy, refreshed on each `ProxyWelcome`.
     */
    fun serverNames(): Set<String> = names.get()

    /**
     * Called by ProxyBridge on receiving a `ProxyWelcome`.
     */
    fun update(yourServerName: String, allServerNames: List<String>) {
        ownName.set(yourServerName)
        names.set(allServerNames.toSet())
    }

    /**
     * Called by ProxyBridge on receiving a `NetworkSessionList`.
     */
    fun updateSessions(sessions: List<NetworkSessionInfo>) {
        lastSessions.set(sessions)
    }

    /**
     * The most recently received network fullscreen roster (may be stale by up to one request round trip).
     */
    fun networkSessions(): List<NetworkSessionInfo> = lastSessions.get()

    /**
     * Whether this backend has ever heard back from a proxy.
     */
    fun isConnected(): Boolean = ownName.get() != null
}
