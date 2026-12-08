package com.dreamdisplays.core.addon

import com.dreamdisplays.api.addon.AddonContext
import com.dreamdisplays.api.addon.AddonSide

/**
 * The [AddonContext] of one enabled addon.
 */
internal class AddonScope(override val id: String, override val side: AddonSide) : AddonContext, AutoCloseable {
    private val owned = ArrayDeque<AutoCloseable>()

    @Synchronized
    override fun <T : AutoCloseable> own(resource: T): T = resource.also { owned.addLast(it) }

    override fun close() {
        val toClose = synchronized(this) { owned.toList().asReversed().also { owned.clear() } }
        toClose.forEach { runCatching { it.close() } }
    }
}
