package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.transform.DisplayTransformProvider
import com.dreamdisplays.api.display.transform.StoredDisplay
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TransformHubTest {
    private val hub = TransformHub()
    private val display = StoredDisplay(
        DisplayId(UUID.fromString("00000000-0000-0000-0000-000000000001")),
        "minecraft:overworld",
        DisplayBox(10, 64, 20, 4, 3, DisplayFacing.NORTH),
    )
    private val moved = DisplayTransform.translation(0.0, 10.0, 0.0)

    @Test
    fun `with no provider every display sits at its stored blocks`() {
        assertTrue(hub.isEmpty)
        assertNull(hub.transformOf(display, 1f))
        assertEquals(DisplayTransform.IDENTITY, hub.resolve(display, 1f))
    }

    @Test
    fun `the first provider that answers wins and gets the partial tick`() {
        val ticks = mutableListOf<Float>()
        hub.register { _, _ -> null }
        hub.register { requested, tick ->
            ticks += tick
            moved.takeIf { requested.box.minY == 64 }
        }
        hub.register { _, _ -> DisplayTransform.translation(1.0, 1.0, 1.0) }

        assertFalse(hub.isEmpty)
        assertEquals(moved, hub.transformOf(display, 0.25f))
        assertEquals([0.25f], ticks)
    }

    @Test
    fun `a throwing provider is skipped and closing a registration removes it`() {
        val failing = hub.register(DisplayTransformProvider { _, _ -> error("provider bug") })
        val working = hub.register { _, _ -> moved }
        assertEquals(moved, hub.resolve(display, 1f), "the second provider still answers")

        failing.close()
        working.close()
        assertTrue(hub.isEmpty)
        assertNull(hub.transformOf(display, 1f))
    }

    @Test
    fun `each side has its own hub`() {
        val client = TransformHub()
        val server = TransformHub()
        client.register { _, _ -> moved }
        assertEquals(moved, client.resolve(display, 1f))
        assertTrue(server.isEmpty)
        assertEquals(DisplayTransform.IDENTITY, server.resolve(display, 1f))
    }

    @Test
    fun `a display space asks its lookup and its hub`() {
        val space = DisplaySpace(StoredDisplayLookup { id -> display.takeIf { it.id == id } }, hub)
        assertEquals(display, space.stored(display.id))
        assertNull(space.stored(DisplayId(UUID.randomUUID())))
        assertEquals(DisplayTransform.IDENTITY, space.transformOf(display))
        hub.register { _, _ -> moved }
        assertEquals(moved, space.transformOf(display))
    }
}
