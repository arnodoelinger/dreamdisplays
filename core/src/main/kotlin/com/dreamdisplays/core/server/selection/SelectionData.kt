package com.dreamdisplays.core.server.selection

/**
 * Shared selection data.
 */
interface SelectionData {
    var isReady: Boolean

    /**
     * Resets the selection state.
     */
    fun reset()
}

/**
 * Base selection data implementation that provides a default [isReady] state.
 */
abstract class BaseSelectionData : SelectionData {
    override var isReady: Boolean = false
}
