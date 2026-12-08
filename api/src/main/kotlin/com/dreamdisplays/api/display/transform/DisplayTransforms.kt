package com.dreamdisplays.api.display.transform

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayId
import java.util.UUID

/**
 * A display as `Dream Displays` stores it.
 *
 * @since 1.10.x
 */
class StoredDisplay(
    /**
     * The display's ID.
     */
    val id: DisplayId,

    /**
     * The world the display is stored in.
     */
    val world: String,

    /**
     * The blocks the display occupies, in stored block coordinates.
     */
    val box: DisplayBox,
) {
    /**
     * [id] as a plain [UUID].
     */
    val uuid: UUID get() = id.uuid

    override fun equals(other: Any?): Boolean =
        other is StoredDisplay && id == other.id && world == other.world && box == other.box

    override fun hashCode(): Int = 31 * (31 * id.hashCode() + world.hashCode()) + box.hashCode()

    override fun toString(): String = "StoredDisplay($id in $world, $box)"
}

/**
 * Says where displays really are when something carries them away from their stored blocks.
 *
 * Asked about every display and often (every frame on the client), so answer fast and return
 * `null` for displays that are not yours.
 *
 * Runs on the game thread.
 *
 * Example:
 * ```
 * DreamDisplays.transforms.register { display, partialTick ->
 *     val ship = ships.at(display.box.minX, display.box.minY, display.box.minZ) ?: return@register null
 *     ship.transformAt(partialTick)
 * }
 * ```
 *
 * @since 1.10.x
 */
fun interface DisplayTransformProvider {
    /**
     * Where [display] is at [partialTick] (`0..1` between game ticks;
     * always `1` on the server and for game logic), or `null` when it
     * sits at its stored blocks.
     */
    fun transformOf(display: StoredDisplay, partialTick: Float): DisplayTransform?
}

/**
 * Where [DisplayTransformProvider]s are registered.
 *
 * @since 1.10.x
 */
interface DisplayTransforms {
    /**
     * Registers [provider]; the first registered provider that answers
     * wins and one that throws is skipped.
     *
     * Close the handle (or let the addon or session that owns it end)
     * to remove it.
     */
    fun register(provider: DisplayTransformProvider): AutoCloseable

    /**
     * Where [display] is at [partialTick] according to the registered providers,
     * or [DisplayTransform.IDENTITY].
     *
     * Do not call it from inside a provider.
     */
    fun resolve(display: StoredDisplay, partialTick: Float): DisplayTransform
}
