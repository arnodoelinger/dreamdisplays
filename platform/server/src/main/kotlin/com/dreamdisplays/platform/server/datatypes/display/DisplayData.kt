package com.dreamdisplays.platform.server.datatypes.display

import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.shared.playback.PlaybackPermissions
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Instant

/**
 * Shared display data.
 */
interface DisplayData {
    val id: UUID
    val ownerId: UUID
    val width: Int
    val height: Int
    val depth: Int get() = 1
    val conforming: Boolean get() = false
    val displayBox: DisplayBox
    val stored: StoredDisplay
    val rotation: DisplayRotation
    val virtual: Boolean
    var url: String
    val customData: MutableMap<String, ByteArray>
    var lang: String
    var name: String?
    var mode: PlaybackMode
    var access: DisplayAccess

    var isLocked: Boolean
        get() = access != DisplayAccess.EVERYONE
        set(value) {
            access = DisplayAccess.fromLegacyLocked(value)
        }

    /**
     * Whether the display replays its video from the start when it reaches the end, instead of
     * stopping. Defaults to `false`. Forced `true` for [PlaybackMode.BROADCAST], which always loops
     * by design. The client-side toggle also locks while the current video is a live stream (no
     * fixed end to loop from) -- that gating is client-only, since "is this live" is read off the
     * local media player, not tracked here.
     */
    var loop: Boolean

    /**
     * The max distance in blocks this display's audio can be heard at, or `null` to use each
     * viewer's own default. Only ever narrows a viewer's own cap -- never lets a display's audio
     * reach farther than a viewer's client already allows.
     */
    var audioRange: Int?

    /**
     * The display it is linked to for Sync Groups, or `null` when unlinked. Always mutual: when
     * this is set, the other display's [linkedTo] points back here. Playing, pausing, seeking, or
     * changing the video on either display echoes the same action to its sibling -- each keeps its
     * own independent mode/timeline otherwise, this is not a shared timeline. Displays may only be
     * linked while physically adjacent (see `DisplayManager.areAdjacent`), which is what keeps a
     * group capped at two.
     */
    var linkedTo: UUID?

    /**
     * Videos waiting their turn after the one currently playing, in order. Turning [loop] off
     * is what lets the queue advance on its own when the current video ends -- with [loop] on,
     * the current video just keeps repeating and the queue waits (it isn't cleared). Manually
     * skipping (`/display queue skip`) works either way.
     *
     * When this display is part of a Sync Group ([linkedTo] set), `/display queue` mirrors
     * every add/remove/clear onto the sibling too, and advancing (automatic or manual) pops both
     * queues and applies the same video to both -- so a linked pair always has the same queue and
     * plays the same thing, the same way their video and playback commands already echo.
     */
    val queue: MutableList<QueueEntry>

    var duration: Long?
    var scheduledStart: Instant?
    var scheduledAction: PlaybackAction?
    val isSync: Boolean get() = mode == PlaybackMode.SYNCED
    val qualityCap: Int; get() = if (mode == PlaybackMode.BROADCAST) PlaybackPermissions.BROADCAST_QUALITY_CAP else 0

    /**
     * Whether the display is turned on. Defaults to `true`. While `false`, every client viewing
     * it blanks its screen and tears down its own local player -- the stored [url] / position are
     * untouched, so turning it back on resumes the same video from where it was. This is purely a
     * per-display "is anything showing" switch: it does not pause the authoritative timeline for
     * [PlaybackMode.SYNCED] / [PlaybackMode.BROADCAST] displays, which keeps ticking underneath so
     * re-powering a display never desyncs it from a Sync Group sibling or other viewers.
     */
    var powered: Boolean
}

val DisplayData.shortLabel: String get() = name ?: id.toString().take(8)

/**
 * Display data.
 */
abstract class BaseDisplayData(override val virtual: Boolean = false) : DisplayData {
    override var url: String = ""
    override val customData: MutableMap<String, ByteArray> = ConcurrentHashMap()
    override var lang: String = ""
    override var name: String? = null
    override var mode: PlaybackMode = PlaybackMode.LOCAL
    override var access: DisplayAccess = DisplayAccess.DEFAULT
    override var loop: Boolean = false
    override var audioRange: Int? = null
    override var linkedTo: UUID? = null
    // Concurrent for the same reason [customData] is: the queue is mutated on the main thread
    // (queue commands, and TimelineManager advancing to the next entry) but iterated off-thread by
    // QueueCodec.encode during the fire-and-forget save. A plain ArrayList throws
    // ConcurrentModificationException there, and because the save runs inside a coroutine /
    // async task the exception is swallowed -- the write is simply lost, silently.
    override val queue: MutableList<QueueEntry> = CopyOnWriteArrayList()
    override var duration: Long? = null
    override var scheduledStart: Instant? = null
    override var scheduledAction: PlaybackAction? = null
    override var powered: Boolean = true
}
