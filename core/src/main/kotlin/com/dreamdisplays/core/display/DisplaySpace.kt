package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.StoredDisplay

/**
 * Stored displays plus the transforms registered for them.
 */
class DisplaySpace(private val lookup: StoredDisplayLookup?, private val transforms: TransformHub) {
    /**
     * The display with [id] as stored, or `null` when it is not known.
     */
    fun stored(id: DisplayId): StoredDisplay? = lookup?.storedDisplay(id)

    /**
     * Where [display] is at [partialTick]; [DisplayTransform.IDENTITY] when
     * no provider moves it.
     */
    fun transformOf(display: StoredDisplay, partialTick: Float = 1f): DisplayTransform =
        transforms.transformOf(display, partialTick) ?: DisplayTransform.IDENTITY

    companion object {
        val EMPTY: DisplaySpace = DisplaySpace(null, TransformHub())
    }
}
