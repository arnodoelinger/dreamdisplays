package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayBounds
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.DisplayTransformProvider
import com.dreamdisplays.api.display.transform.DisplayTransforms
import com.dreamdisplays.api.display.transform.StoredDisplay
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.floor

/** Holds the [DisplayTransformProvider]s of one side (the client and the server each have their own). */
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

/** Finds displays as one side stores them, so their transforms can be asked for. */
fun interface StoredDisplayLookup {
    /** The display with [id] as stored, or `null` when this side does not know it. */
    fun storedDisplay(id: DisplayId): StoredDisplay?
}

/** Stored displays plus the transforms registered for them: where displays really are on one side. */
class DisplaySpace(private val lookup: StoredDisplayLookup?, val transforms: TransformHub) {
    /** The display with [id] as stored, or `null` when it is not known. */
    fun stored(id: DisplayId): StoredDisplay? = lookup?.storedDisplay(id)

    /** Where [display] is at [partialTick]; [DisplayTransform.IDENTITY] when no provider moves it. */
    fun transformOf(display: StoredDisplay, partialTick: Float = 1f): DisplayTransform =
        transforms.transformOf(display, partialTick) ?: DisplayTransform.IDENTITY

    companion object {
        val EMPTY: DisplaySpace = DisplaySpace(null, TransformHub())
    }
}

/** The blocks these bounds describe, for snapshots that have no exact box (one block deep). */
fun DisplayBounds.toBox(): DisplayBox = DisplayBox(
    floor(x).toInt(), floor(y).toInt(), floor(z).toInt(),
    width.coerceAtLeast(1), height.coerceAtLeast(1), facing,
)
