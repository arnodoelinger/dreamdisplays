package com.dreamdisplays.api.server

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import java.util.UUID
import java.util.function.Predicate

/**
 * A lazy view over the displays on this server. Every iteration reads the displays
 * that exist right now.
 *
 * @since 1.10.x
 */
interface ServerDisplays : Iterable<ServerDisplay> {
    /**
     * Number of displays in this view.
     */
    val size: Int

    /**
     * The display with [id], or `null`.
     */
    operator fun get(id: UUID): ServerDisplay?

    /**
     * The display called [name], or `null`.
     */
    fun byName(name: String): ServerDisplay?

    /**
     * Keeps only displays owned by [owner].
     */
    fun ownedBy(owner: UUID): ServerDisplays

    /**
     * Keeps only displays in [world] within [radius] blocks of the point, measured to their nearest
     * block where they really are.
     */
    fun near(world: String, x: Double, y: Double, z: Double, radius: Double): ServerDisplays

    /**
     * Keeps only displays that match [predicate].
     */
    fun filter(predicate: Predicate<ServerDisplay>): ServerDisplays

    /**
     * Creates a display on [box] in [world]. The blocks must be free of other displays;
     * the caller is responsible for them being a suitable wall.
     *
     * @return `null` when the world is unknown, the blocks overlap another display or
     * a veto refused it.
     */
    fun create(owner: UUID, world: String, box: DisplayBox): ServerDisplay?

    /**
     * Creates a display in [world] between two opposite corner blocks, facing [facing].
     *
     * *Deprecated. Use [DisplayBox].*
     */
    @Deprecated(
        "Use create(owner, world, DisplayBox).",
        ReplaceWith(
            "create(owner, world, DisplayBox.between(x1, y1, z1, x2, y2, z2, facing))",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    fun create(
        owner: UUID,
        world: String,
        x1: Int, y1: Int, z1: Int,
        x2: Int, y2: Int, z2: Int,
        facing: DisplayFacing,
    ): ServerDisplay? = create(owner, world, DisplayBox.between(x1, y1, z1, x2, y2, z2, facing))
}
