package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayBounds
import kotlin.math.floor

/**
 * The blocks these bounds describe, for snapshots that have no exact box
 * (one block deep).
 */
fun DisplayBounds.toBox(): DisplayBox = DisplayBox(
    floor(x).toInt(), floor(y).toInt(), floor(z).toInt(),
    width.coerceAtLeast(1), height.coerceAtLeast(1), facing,
)
