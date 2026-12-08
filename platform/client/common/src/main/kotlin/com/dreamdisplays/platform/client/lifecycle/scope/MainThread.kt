package com.dreamdisplays.platform.client.lifecycle.scope

import kotlinx.coroutines.CoroutineDispatcher
import net.minecraft.client.Minecraft
import kotlin.coroutines.CoroutineContext

/**
 * Runs coroutines on the client thread; already there, it runs them in place.
 */
object MainThread : CoroutineDispatcher() {
    override fun toString(): String = "MainThread"

    override fun isDispatchNeeded(context: CoroutineContext): Boolean = !Minecraft.getInstance().isSameThread

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        Minecraft.getInstance().execute(block)
    }
}
