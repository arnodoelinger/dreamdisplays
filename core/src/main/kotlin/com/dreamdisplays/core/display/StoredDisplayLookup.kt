package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.StoredDisplay

/**
 * Finds displays as one side stores them, so their transforms can be asked for.
 */
fun interface StoredDisplayLookup {
    /**
     * The display with [id] as stored.
     */
    fun storedDisplay(id: DisplayId): StoredDisplay?
}
