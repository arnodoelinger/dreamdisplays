package com.dreamdisplays.core.addon

import com.dreamdisplays.api.addon.Addon
import com.dreamdisplays.api.addon.AddonLifecycle
import com.dreamdisplays.api.addon.AddonSide
import org.slf4j.LoggerFactory

/**
 * Hosts the addons of one [side]: enables them in dependency order and keeps
 * one failing addon from taking others down.
 */
class AddonManager(
    private val side: AddonSide,
    private val binders: List<AddonBinder>,
) {
    private val logger = LoggerFactory.getLogger(AddonManager::class.java)
    private val addons = LinkedHashMap<String, Entry>()
    private val enabledOrder = ArrayList<Entry>()
    private var running = false

    val enabledIds: Set<String>
        @Synchronized get() = addons.values.filter { it.isEnabled }.map { it.id }.toSet()

    /**
     * Registers [addon].
     */
    @Synchronized
    fun register(addon: Any) {
        val meta = addon.javaClass.getAnnotation(Addon::class.java)
            ?: throw IllegalArgumentException("${addon.javaClass.name} must be annotated with @Addon to be registered.")
        require(meta.id.isNotBlank()) { "Addon ID must not be blank (${addon.javaClass.name})." }
        require(meta.id !in addons) { "Addon \"${meta.id}\" is already registered." }
        require(meta.id !in meta.dependsOn) { "Addon \"${meta.id}\" cannot depend on itself." }
        addons[meta.id] = Entry(meta.id, meta.side, meta.dependsOn.toList(), addon)
        if (running) enableReady()
    }

    /**
     * Starts the host.
     */
    @Synchronized
    fun start() {
        if (running) return
        running = true
        enableReady()
        reportBlocked()
    }

    /**
     * Stops the host.
     */
    @Synchronized
    fun stop() {
        if (!running) return
        running = false
        enabledOrder.toList().asReversed().forEach(::disable)
        addons.values.forEach { if (it.state == EntryState.Failed) it.state = EntryState.Disabled }
    }

    private sealed interface EntryState {
        data object Disabled : EntryState

        class Enabled(val scope: AddonScope) : EntryState

        data object Failed : EntryState
    }

    private class Entry(val id: String, val side: AddonSide, val dependsOn: List<String>, val addon: Any) {
        var state: EntryState = EntryState.Disabled
    }

    private val Entry.isEnabled: Boolean get() = state is EntryState.Enabled

    private val Entry.runsHere: Boolean
        get() = side == AddonSide.BOTH || this.side == this@AddonManager.side

    private fun Entry.isReady(): Boolean =
        runsHere && state == EntryState.Disabled && dependsOn.all { addons[it]?.isEnabled == true }

    private fun Entry.blockers(): List<String> =
        dependsOn.filter { addons[it]?.isEnabled != true }

    private fun dependentsOf(entry: Entry): List<Entry> =
        addons.values.filter { entry.id in it.dependsOn && it.isEnabled }

    private fun enableReady() {
        while (true) {
            val next = addons.values.firstOrNull { it.isReady() } ?: return
            enable(next)
        }
    }

    private fun reportBlocked() {
        for (entry in addons.values) when {
            !entry.runsHere ->
                logger.debug("Addon \"{}\" runs on {} only; skipped on {}.", entry.id, entry.side, side)
            entry.state == EntryState.Disabled ->
                logger.warn("Addon \"{}\" was not enabled: it needs {} to be enabled first.", entry.id, entry.blockers())
        }
    }

    private fun enable(entry: Entry) {
        val scope = open(entry)
        runCatching { start(entry, scope) }
            .onSuccess { logger.info("Addon \"{}\" enabled.", entry.id) }
            .onFailure { fail(entry, it) }
    }

    private fun open(entry: Entry): AddonScope {
        val scope = AddonScope(entry.id, side)
        entry.state = EntryState.Enabled(scope)
        enabledOrder += entry
        return scope
    }

    private fun start(entry: Entry, scope: AddonScope) {
        (entry.addon as? AddonLifecycle)?.onEnable(scope)
        binders.forEach { it.bind(entry.addon, scope) }
    }

    private fun fail(entry: Entry, t: Throwable) {
        logger.error("Addon \"{}\" failed to enable and was disabled.", entry.id, t)
        disable(entry)
        entry.state = EntryState.Failed
    }

    private fun disable(entry: Entry) {
        val enabled = entry.state as? EntryState.Enabled ?: return
        dependentsOf(entry).forEach { dependent ->
            logger.warn("Addon \"{}\" was disabled because \"{}\" was.", dependent.id, entry.id)
            disable(dependent)
        }
        entry.state = EntryState.Disabled
        enabledOrder -= entry
        runCatching { (entry.addon as? AddonLifecycle)?.onDisable() }
            .onFailure { logger.error("Addon \"{}\" failed in onDisable.", entry.id, it) }
        enabled.scope.close()
    }
}
