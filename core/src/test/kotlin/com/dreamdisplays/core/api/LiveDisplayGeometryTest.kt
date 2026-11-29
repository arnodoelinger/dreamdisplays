package com.dreamdisplays.core.api

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayBounds
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayState
import com.dreamdisplays.api.display.model.settings.DisplaySettings
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.core.display.DisplaySpace
import com.dreamdisplays.core.display.StoredDisplayLookup
import com.dreamdisplays.core.display.TransformHub
import com.dreamdisplays.core.services.DefaultDisplayService
import com.dreamdisplays.core.services.DefaultDisplaySystem
import com.dreamdisplays.core.services.DefaultPlaybackService
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LiveDisplayGeometryTest {
    private val system = DefaultDisplaySystem()
    private val displayService = DefaultDisplayService(system, system)
    private val playbackService = DefaultPlaybackService(system)
    private val hub = TransformHub()
    private val stored = HashMap<DisplayId, StoredDisplay>()
    private val space = DisplaySpace(StoredDisplayLookup { stored[it] }, hub)

    private fun id(n: Int) = DisplayId(UUID.fromString("00000000-0000-0000-0000-00000000000$n"))

    private fun add(n: Int, box: DisplayBox) {
        val id = id(n)
        stored[id] = StoredDisplay(id, "minecraft:overworld", box)
        system.recordDisplay(
            DisplayInfo(
                id = id,
                bounds = DisplayBounds(box.minX.toDouble(), box.minY.toDouble(), box.minZ.toDouble(), box.width, box.height, box.facing),
                settings = DisplaySettings.DEFAULT,
                url = null,
                state = DisplayState.Idle,
            ),
        )
    }

    private fun lift(n: Int, dy: Double) {
        hub.register { display, _ -> DisplayTransform.translation(0.0, dy, 0.0).takeIf { display.id == id(n) } }
    }

    @Test
    fun `a live display knows its stored blocks and where it really is`() {
        val box = DisplayBox(10, 64, 20, 4, 3, DisplayFacing.NORTH)
        add(1, box)
        val display = LiveDisplay(id(1), displayService, playbackService, space = space)
        assertEquals(box, display.box)
        assertEquals(DisplayTransform.IDENTITY, display.transform)
        assertEquals(0.0, display.distanceTo(12.0, 65.0, 20.5), 1e-9)

        lift(1, 100.0)
        assertEquals(DisplayTransform.translation(0.0, 100.0, 0.0), display.transformAt(0.5f))
        assertEquals(165.5, display.pose!!.centerY, 1e-9)
        assertEquals(97.0, display.distanceTo(12.0, 64.0 + 3 + 100 + 97, 20.5), 1e-9)
    }

    @Test
    fun `a removed display has no blocks and is infinitely far`() {
        add(1, DisplayBox(0, 0, 0, 1, 1, DisplayFacing.SOUTH))
        val display = LiveDisplay(id(1), displayService, playbackService, space = space)
        system.removeDisplay(id(1))
        assertNull(display.box)
        assertNull(display.pose)
        assertEquals(DisplayTransform.IDENTITY, display.transform)
        assertEquals(Double.POSITIVE_INFINITY, display.distanceTo(0.0, 0.0, 0.0))
    }

    @Test
    fun `without a lookup the box comes from the snapshot bounds`() {
        add(1, DisplayBox(3, 4, 5, 2, 2, DisplayFacing.EAST))
        val display = LiveDisplay(id(1), displayService, playbackService)
        assertEquals(DisplayBox(3, 4, 5, 2, 2, DisplayFacing.EAST), display.box)
    }

    @Test
    fun `near measures to the blocks where displays really are`() {
        add(1, DisplayBox(0, 0, 0, 4, 3, DisplayFacing.NORTH))
        add(2, DisplayBox(0, 200, 0, 4, 3, DisplayFacing.NORTH))
        add(3, DisplayBox(-20, 0, 0, 20, 3, DisplayFacing.NORTH))
        lift(1, 500.0)
        lift(2, -200.0)
        val displays = DefaultDisplays(displayService, playbackService, owner = null, space = space)

        assertEquals([id(2), id(3)], displays.near(2.0, 1.0, 0.5, 10.0).map { it.id })
    }
}
