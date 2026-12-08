package com.dreamdisplays.api.server

import com.dreamdisplays.api.CommandResult
import com.dreamdisplays.api.display.data.MutableDisplayCustomData
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.geometry.DisplayPose
import com.dreamdisplays.api.display.geometry.DisplayTransform
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackMode
import java.util.UUID

/**
 * A display as the server knows it: who owns it, where it is and what it shows.
 *
 * The server does not play video; playback happens on the players' clients.
 *
 * @since 1.10.x
 */
interface ServerDisplay {
    /**
     * Persistent ID.
     */
    val id: UUID

    /**
     * The player who created the display.
     */
    val ownerId: UUID

    /**
     * `false` once the display has been removed.
     */
    val isAlive: Boolean

    /**
     * Name of the world the display is in.
     *
     * The world name on `Paper` and the dimension ID (like `minecraft:overworld`)
     * on `Fabric` / `NeoForge`.
     */
    val world: String

    /**
     * The blocks the display occupies, as stored.
     */
    val box: DisplayBox

    /**
     * Where the display really is.
     */
    val transform: DisplayTransform

    /**
     * The display's center and axes where it really is.
     */
    val pose: DisplayPose
        get() = box.pose(transform)

    /**
     * Distance from the point ([x], [y], [z]) in [world] to the display where it really is.
     */
    fun distanceTo(x: Double, y: Double, z: Double): Double = box.distanceTo(x, y, z, transform)

    /**
     * [x] coordinate of the center of the stored blocks.
     *
     * *Deprecated. Use [box] for the stored blocks or [pose] for where the display really is.*
     */
    @Deprecated("Use box for the stored blocks or pose for where the display really is.", ReplaceWith("box.centerX"))
    val x: Double
        get() = box.centerX

    /**
     * [y] coordinate of the center of the stored blocks.
     *
     * *Deprecated. Use [box] for the stored blocks or [pose] for where the display really is.*
     */
    @Deprecated("Use box for the stored blocks or pose for where the display really is.", ReplaceWith("box.centerY"))
    val y: Double
        get() = box.centerY

    /**
     * [z] coordinate of the center of the stored blocks.
     *
     * *Deprecated. Use [box] for the stored blocks or [pose] for where the display really is.*
     */
    @Deprecated("Use box for the stored blocks or pose for where the display really is.", ReplaceWith("box.centerZ"))
    val z: Double
        get() = box.centerZ

    /**
     * Width of display.
     */
    val width: Int

    /**
     * Height of display.
     */
    val height: Int

    /**
     * Optional short name, or `null`.
     */
    val name: String?

    /**
     * The video link, or empty when none is set.
     */
    val url: String

    /**
     * Preferred audio language code of the video.
     */
    val lang: String

    /**
     * Persistent base playback mode.
     */
    val mode: PlaybackMode

    /**
     * Who may change this display.
     */
    val access: DisplayAccess

    /**
     * Events of this display only.
     *
     * Subscriptions end by themselves when the display is removed;
     * close a returned handle to end one earlier.
     */
    val events: ServerEvents

    /**
     * Data addons keep on this display: saved with it and sent to every client that sees it.
     */
    val customData: MutableDisplayCustomData

    /**
     * Moves (and resizes) the display to [box] in [world], for example when its blocks were carried
     * somewhere else.
     *
     * The blocks must be free of other displays.
     */
    fun moveTo(world: String, box: DisplayBox): CommandResult

    /**
     * Same as the world version, staying in this display's [world].
     */
    fun moveTo(box: DisplayBox): CommandResult = moveTo(world, box)

    /**
     * Moves the display (and resizes it to fit) to the area between two opposite corner blocks in [world], facing
     * [facing].
     *
     * *Deprecated. Use [DisplayBox].*
     */
    @Deprecated(
        "Use moveTo(world, DisplayBox).",
        ReplaceWith(
            "moveTo(world, DisplayBox.between(x1, y1, z1, x2, y2, z2, facing))",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    fun moveTo(world: String, x1: Int, y1: Int, z1: Int, x2: Int, y2: Int, z2: Int, facing: DisplayFacing): CommandResult =
        moveTo(world, DisplayBox.between(x1, y1, z1, x2, y2, z2, facing))

    /**
     * Same as the world version, staying in this display's [world].
     *
     * *Deprecated. Use [DisplayBox].*
     */
    @Deprecated(
        "Use moveTo(DisplayBox).",
        ReplaceWith(
            "moveTo(DisplayBox.between(x1, y1, z1, x2, y2, z2, facing))",
            "com.dreamdisplays.api.display.geometry.DisplayBox",
        ),
    )
    fun moveTo(x1: Int, y1: Int, z1: Int, x2: Int, y2: Int, z2: Int, facing: DisplayFacing): CommandResult =
        moveTo(DisplayBox.between(x1, y1, z1, x2, y2, z2, facing))

    /**
     * Changes the video.
     *
     * The link goes through the same rules as a player's request (allowed hosts, custom-link policy);
     * a refused link answers [CommandResult.REFUSED].
     *
     * Saves, tells nearby players and restarts the timeline.
     */
    fun setUrl(url: String, lang: String = ""): CommandResult

    /**
     * Changes who may use the display.
     */
    fun setAccess(access: DisplayAccess): CommandResult

    /**
     * Removes the display and tells nearby players.
     */
    fun delete(): CommandResult
}
