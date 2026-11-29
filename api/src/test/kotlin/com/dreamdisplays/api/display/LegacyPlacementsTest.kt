@file:Suppress("DEPRECATION")

package com.dreamdisplays.api.display

import com.dreamdisplays.api.DreamDisplays
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.placement.DisplayPlacement
import com.dreamdisplays.api.display.placement.PlacementTransform
import com.dreamdisplays.api.display.transform.DisplayTransformProvider
import com.dreamdisplays.api.display.transform.DisplayTransforms
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.api.internal.ApiBackend
import com.dreamdisplays.api.internal.ApiHolder
import java.lang.reflect.Proxy
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LegacyPlacementsTest {
    private class Registry : DisplayTransforms {
        val providers = CopyOnWriteArrayList<DisplayTransformProvider>()

        override fun register(provider: DisplayTransformProvider): AutoCloseable {
            providers += provider
            return AutoCloseable { providers -= provider }
        }

        override fun resolve(display: StoredDisplay, partialTick: Float): DisplayTransform =
            providers.firstNotNullOfOrNull { it.transformOf(display, partialTick) } ?: DisplayTransform.IDENTITY
    }

    private val registry = Registry()
    private val backend = Proxy.newProxyInstance(javaClass.classLoader, [ApiBackend::class.java]) { _, method, _ ->
        if (method.name == "getTransforms") registry else error("unexpected ${method.name}")
    } as ApiBackend

    private val id = DisplayId(UUID.fromString("00000000-0000-0000-0000-000000000001"))
    private val other = DisplayId(UUID.fromString("00000000-0000-0000-0000-000000000002"))
    private fun stored(id: DisplayId) = StoredDisplay(id, "minecraft:overworld", DisplayBox(10, 64, 20, 4, 3, DisplayFacing.NORTH))

    @AfterTest
    fun detach() = ApiHolder.detach()

    @Test
    fun `an old placement provider registered the 1_10_7 way still moves its display`() {
        ApiHolder.attach(backend)
        val handle = DreamDisplays.placements.register { requested ->
            if (requested != id) null else DisplayPlacement { tick -> PlacementTransform(10, 64, 20, 100.0 + tick, 5.0, -3.0) }
        }

        assertEquals(DisplayTransform(10.0, 64.0, 20.0, 100.5, 5.0, -3.0), registry.resolve(stored(id), 0.5f))
        assertEquals(DisplayTransform.IDENTITY, registry.resolve(stored(other), 0.5f))

        handle.close()
        assertEquals(DisplayTransform.IDENTITY, registry.resolve(stored(id), 0.5f))
    }
}
