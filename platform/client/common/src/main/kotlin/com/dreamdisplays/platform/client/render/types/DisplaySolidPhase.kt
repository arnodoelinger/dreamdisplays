package com.dreamdisplays.platform.client.render.types

import com.dreamdisplays.platform.client.compat.render.pipeline.improvedTransparencyEnabled
import java.util.Collections
import java.util.WeakHashMap

/**
 * Tracks the display render types so they can be kept out of the translucent phase
 * while `Improved Transparency` is on.
 */
object DisplaySolidPhase {
    private val displayTypes: MutableSet<Any> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    /**
     * Registers [type] as a display render type and returns it.
     */
    fun <T : Any> mark(type: T): T = type.also { displayTypes.add(it) }

    /**
     * `true` when [type] is a display render type that must be drawn in
     * the solid phase this frame.
     */
    fun drawsSolid(type: Any): Boolean = improvedTransparencyEnabled() && type in displayTypes
}
