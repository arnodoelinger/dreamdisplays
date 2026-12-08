package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.transform.DisplayTransformProvider
import com.dreamdisplays.api.display.transform.DisplayTransforms
import com.dreamdisplays.api.display.transform.StoredDisplay
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Holds the [DisplayTransformProvider]s of one side.
 */
class TransformHub : DisplayTransforms {
    private val providers = CopyOnWriteArrayList<DisplayTransformProvider>()
    private val reported = ConcurrentHashMap.newKeySet<DisplayTransformProvider>()

    @Volatile
    var isEmpty: Boolean = true; private set

    override fun register(provider: DisplayTransformProvider): AutoCloseable {
        providers += provider
        isEmpty = false
        return AutoCloseable {
            providers -= provider
            reported -= provider
            isEmpty = providers.isEmpty()
        }
    }

    /**
     * The transform of [display] according to the first provider that answers,
     * or `null` when none does.
     *
     * A throwing provider is skipped (and logged once).
     */
    fun transformOf(display: StoredDisplay, partialTick: Float): DisplayTransform? {
        if (isEmpty) return null
        for (provider in providers) {
            val transform = runCatching { provider.transformOf(display, partialTick) }
                .onFailure { if (reported.add(provider)) logger.warn("A display transform provider failed; skipping it.", it) }
                .getOrNull()
            if (transform != null) return transform
        }
        return null
    }

    override fun resolve(display: StoredDisplay, partialTick: Float): DisplayTransform =
        transformOf(display, partialTick) ?: DisplayTransform.IDENTITY

    private companion object {
        private val logger = LoggerFactory.getLogger(TransformHub::class.java)
    }
}
