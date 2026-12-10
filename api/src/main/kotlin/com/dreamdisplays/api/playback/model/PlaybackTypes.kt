package com.dreamdisplays.api.playback.model

import kotlinx.serialization.Serializable

/**
 * How a display drives its playback timeline.
 *
 * @since 1.8.x
 */
@Serializable
enum class PlaybackMode {
    /**
     * No synchronization: every client plays independently of its own
     * saved position.
     */
    LOCAL,

    /**
     * Server-authoritative shared timeline; nearby players join the live position.
     */
    SYNCED,

    /**
     * Ephemeral host-driven co-watch session layered over a base mode;
     * never stored as a base mode.
     */
    WATCH_PARTY,

    /**
     * Persistent server-driven public screen: loops forever,
     * capped quality, always locked.
     */
    BROADCAST,

    ;

    /**
     * The append-only wire value for this mode.
     */
    val wire: Int get() = ordinal

    companion object {
        private val byWire = entries.associateBy { it.ordinal }

        /**
         * The mode for [wire], or [LOCAL] for unknown values (forward-compat with newer peers).
         */
        fun fromWire(wire: Int): PlaybackMode = byWire[wire] ?: LOCAL

        /**
         * Persistable base modes a display can hold; excludes the ephemeral [WATCH_PARTY].
         */
        val baseModes: List<PlaybackMode> = [LOCAL, SYNCED, BROADCAST]

        /**
         * `true` if [mode] is a valid persistent base mode (i.e. not [WATCH_PARTY]).
         */
        fun isBaseMode(mode: PlaybackMode): Boolean = mode != WATCH_PARTY
    }
}

/**
 * Who may change a display's playback and settings.
 *
 * @since 1.10.x
 */
@Serializable
enum class DisplayAccess {
    /**
     * Legacy: historically "any player may change the display, whether or not they belong to
     * the region it stands in." Retired -- no longer offered in the menu, and no longer
     * produced by [fromWire] / [fromLegacyLocked] for new or re-read data (see [STAFF]). Kept
     * only so old wire values still decode to *something* and `when` blocks over this enum
     * stay exhaustive; a display can no longer end up here going forward.
     */
    EVERYONE,

    /**
     * Only members (and owners) of the `WorldGuard` region the display stands in.
     */
    REGION,

    /**
     * Only the display's owner and server admins.
     */
    LOCKED,

    /**
     * Only players holding server-staff/moderator permission -- deliberately **not** the
     * display's owner. Lets staff reach into a display for moderation purposes even if its
     * owner is unreachable, uncooperative, or the one causing the problem; the owner cannot
     * toggle this back off themselves once set (only staff can), by design.
     *
     * Added after [EVERYONE] / [REGION] / [LOCKED], so it gets a new wire value -- old data
     * never has it on disk, it only arrives via the [EVERYONE]-retirement remap below.
     */
    STAFF,

    ;

    /**
     * The append-only wire value for this level.
     */
    val wire: Int get() = ordinal

    companion object {
        private val byWire = entries.associateBy { it.ordinal }

        val DEFAULT: DisplayAccess = LOCKED

        /**
         * [wire] decoded to a level. [EVERYONE]'s old wire value is remapped to [STAFF]: true
         * wide-open access was retired as a concept, not just hidden from the UI, so a display
         * saved under the old "Everyone" level behaves as staff-only from here on.
         */
        fun fromWire(wire: Int): DisplayAccess = when (byWire[wire] ?: DEFAULT) {
            EVERYONE -> STAFF
            else -> byWire[wire] ?: DEFAULT
        }

        /**
         * For data saved before the access level existed at all, back when only a boolean
         * "locked" column did. Mirrors [fromWire]'s retirement of open access: `false` now
         * means [STAFF], not [EVERYONE].
         */
        fun fromLegacyLocked(locked: Boolean): DisplayAccess = if (locked) LOCKED else STAFF
    }
}

/**
 * Lifecycle state of a watch-party session.
 */
enum class WatchPartySessionState {
    /**
     * Host started the party and the display is session-locked;
     * URL is being applied.
     */
    CREATED,

    /**
     * Media is resolving and buffering on the host and joining clients.
     */
    PREPARING,

    /**
     * Ready-check: host watches how many nearby players have marked
     * themselves ready.
     */
    WAITING,

    /**
     * Synchronized 3-2-1 countdown toward a shared start instant.
     */
    COUNTDOWN,

    /**
     * Timeline is running, host-controlled.
     */
    PLAYING,

    /**
     * Host paused the timeline.
     */
    PAUSED,

    /**
     * Video finished or host ended it; the display freezes here until
     * host / owner closes or restarts.
     */
    ENDED,

    ;

    /**
     * The append-only wire value for this state.
     */
    val wire: Int get() = ordinal

    /**
     * True once the session reached its frozen terminal state.
     */
    val isEnded: Boolean get() = this == ENDED

    companion object {
        private val byWire = entries.associateBy { it.ordinal }

        /**
         * The state for [wire], or [ENDED] for unknown values
         * (newer peer -> treat as terminal).
         */
        fun fromWire(wire: Int): WatchPartySessionState = byWire[wire] ?: ENDED
    }
}

/**
 * A playback intent a client sends to a server-authoritative timeline.
 */
enum class PlaybackAction {
    PLAY,
    PAUSE,
    SEEK,
    RESTART,

    ;

    /**
     * The append-only wire value for this action.
     */
    val wire: Int get() = ordinal

    companion object {
        private val byWire = entries.associateBy { it.ordinal }

        /**
         * The action for [wire], or null for unknown values (ignore unknown intents).
         */
        fun fromWire(wire: Int): PlaybackAction? = byWire[wire]
    }
}

/**
 * A watch-party control sent by a participant or the host (everything else).
 */
enum class WatchPartyAction {
    READY,
    UNREADY,
    BEGIN,
    PAUSE,
    RESUME,
    SEEK,
    END,
    RESTART,
    CLOSE,

    ;

    /**
     * The append-only wire value for this action.
     */
    val wire: Int get() = ordinal

    /**
     * `true` if any nearby participant (not just the host) may send this action.
     */
    val isParticipantAction: Boolean get() = this == READY || this == UNREADY

    companion object {
        private val byWire = entries.associateBy { it.ordinal }

        fun fromWire(wire: Int): WatchPartyAction? = byWire[wire]
    }
}
