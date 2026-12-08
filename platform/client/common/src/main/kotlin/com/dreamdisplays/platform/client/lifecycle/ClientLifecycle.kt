package com.dreamdisplays.platform.client.lifecycle

import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The client's phase machine.
 */
object ClientLifecycle {
    private val logger = LoggerFactory.getLogger("DreamDisplays/Lifecycle")

    private val systems = CopyOnWriteArrayList<ClientSystem>()
    private val listeners = CopyOnWriteArrayList<ClientListener>()
    private val observers = CopyOnWriteArrayList<PhaseObserver>()
    private val started = ArrayList<ClientSystem>()
    private val tickFailures = HashMap<ClientListener, Int>()

    private const val TICK_FAILURES_LOGGED = 3

    @Volatile
    var phase: ClientPhase = ClientPhase.CREATED; private set

    /**
     * Adds a built-in [system]; only before [start].
     */
    fun install(system: ClientSystem) {
        check(phase == ClientPhase.CREATED) { "Cannot install $system in phase $phase." }
        systems += system
    }

    /**
     * Adds an outside [listener], told after every system; may join at any phase.
     */
    fun register(listener: ClientListener) {
        listeners += listener
    }

    /**
     * Removes a listener added by [register].
     */
    fun unregister(listener: ClientListener) {
        listeners -= listener
    }

    /**
     * Adds an [observer] of phase changes.
     */
    fun observe(observer: PhaseObserver) {
        observers += observer
    }

    /**
     * Starts every system in stage order. A failing system aborts startup: the ones
     * already started are stopped and the error is rethrown.
     */
    @Synchronized
    fun start() {
        if (!moveTo(ClientPhase.STARTING)) return
        for (system in ordered()) {
            try {
                system.onStart()
                started += system
            } catch (e: Throwable) {
                logger.error("{} failed to start; stopping the client.", system, e)
                stop()
                throw e
            }
        }
        listeners.forEach { deliver(it, "start") { onStart() } }
        moveTo(ClientPhase.RUNNING)
    }

    /**
     * The player joined the server [serverId].
     */
    @Synchronized
    fun joinWorld(serverId: String) {
        if (!moveTo(ClientPhase.IN_WORLD)) return
        forward().forEach { deliver(it, "world join") { onWorldJoin(serverId) } }
    }

    /**
     * The player left the server, or a connection attempt ended; hops to the
     * main thread when called from another.
     */
    fun leaveWorld() {
        val mc = Minecraft.getInstance()
        if (!mc.isSameThread) {
            mc.execute(::leaveWorld)
            return
        }
        synchronized(this) {
            if (!phase.isLive) return
            if (phase == ClientPhase.IN_WORLD) moveTo(ClientPhase.RUNNING)
            backward().forEach { deliver(it, "world leave") { onWorldLeave() } }
        }
    }

    /**
     * One client tick; ignored outside the live phases.
     */
    fun tick(minecraft: Minecraft) {
        if (!phase.isLive) return
        for (listener in forward()) {
            try {
                listener.onTick(minecraft)
            } catch (e: Throwable) {
                val failures = tickFailures.merge(listener, 1, Int::plus)!!
                if (failures <= TICK_FAILURES_LOGGED) logger.error("{} failed to tick.", listener, e)
            }
        }
    }

    /**
     * Stops every started system in reverse stage order; safe to call more
     * than once.
     */
    @Synchronized
    fun stop() {
        if (phase == ClientPhase.STOPPING || phase == ClientPhase.STOPPED) return
        if (!moveTo(ClientPhase.STOPPING)) return
        backward().forEach { deliver(it, "stop") { onStop() } }
        started.clear()
        moveTo(ClientPhase.STOPPED)
    }

    private fun moveTo(target: ClientPhase): Boolean {
        val from = phase
        if (target !in from.next) {
            logger.warn("Ignored lifecycle move {} -> {}.", from, target)
            return false
        }
        phase = target
        observers.forEach { observer ->
            runCatching { observer.onPhaseChanged(from, target) }
                .onFailure { logger.error("Phase observer failed on {} -> {}.", from, target, it) }
        }
        return true
    }

    private fun ordered(): List<ClientSystem> = systems.sortedBy { it.stage }

    private fun forward(): List<ClientListener> = started + listeners

    private fun backward(): List<ClientListener> = listeners.asReversed() + started.asReversed()

    private inline fun deliver(listener: ClientListener, event: String, block: ClientListener.() -> Unit) {
        try {
            listener.block()
        } catch (e: Throwable) {
            logger.error("{} failed on {}.", listener, event, e)
        }
    }
}
