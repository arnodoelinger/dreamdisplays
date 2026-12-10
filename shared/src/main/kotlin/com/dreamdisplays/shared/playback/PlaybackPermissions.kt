package com.dreamdisplays.shared.playback

import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.PlaybackMode.*

/**
 * The single source of truth for who may do what in each [PlaybackMode].
 */
object PlaybackPermissions {
    private fun isEditor(c: PlaybackContext): Boolean = c.isOwner || c.isAdmin || !c.isLocked

    /**
     * Max video height for broadcast displays; never exceeded, not even by the owner.
     */
    const val BROADCAST_QUALITY_CAP: Int = 720

    /**
     * Play / pause the timeline. Locked displays only allow owner / admin controls,
     * even in local display mode.
     */
    fun canPlayPause(c: PlaybackContext): Boolean = when (c.mode) {
        LOCAL -> isEditor(c)
        SYNCED -> isEditor(c)
        WATCH_PARTY -> c.isPartyHost
        BROADCAST -> false
    }

    /**
     * Seek the shared timeline (same authority as play / pause).
     */
    fun canSeek(c: PlaybackContext): Boolean = canPlayPause(c)

    /**
     * Change the display's video URL.
     */
    fun canSetVideo(c: PlaybackContext): Boolean = when (c.mode) {
        WATCH_PARTY -> c.isPartyHost
        BROADCAST -> c.isOwner || c.isAdmin
        else -> isEditor(c)
    }

    /**
     * Change the persistent base mode. Forbidden while a watch party is live.
     */
    fun canSetMode(c: PlaybackContext): Boolean =
        (c.isOwner || c.isAdmin || !c.isLocked) && !c.hasActiveParty

    /**
     * Toggle the base lock. Impossible in watch party / broadcast (forced-locked there).
     */
    fun canToggleLock(c: PlaybackContext): Boolean =
        (c.isOwner || c.isAdmin) && c.mode != WATCH_PARTY && c.mode != BROADCAST

    /**
     * Toggle whether the display replays from the start instead of stopping at the end.
     * Impossible in watch party (party-governed) / broadcast (always loops by design).
     */
    fun canToggleLoop(c: PlaybackContext): Boolean =
        (c.isOwner || c.isAdmin) && c.mode != WATCH_PARTY && c.mode != BROADCAST

    /**
     * Change the max distance this display's audio can be heard at. Owner / admin only, same
     * as [canToggleLoop] -- this changes what everyone nearby hears, not just the caller's own
     * viewing experience.
     */
    fun canChangeAudioRange(c: PlaybackContext): Boolean =
        (c.isOwner || c.isAdmin) && c.mode != WATCH_PARTY && c.mode != BROADCAST

    /**
     * Turn the display itself on / off (blank screen, playback stops for everyone looking at it).
     * Owner / admin only, same as [canToggleLoop] -- and, like locking, forbidden while a watch
     * party or broadcast session is live: those already have their own host-driven notion of
     * when the display is "on".
     */
    fun canTogglePower(c: PlaybackContext): Boolean =
        (c.isOwner || c.isAdmin) && c.mode != WATCH_PARTY && c.mode != BROADCAST

    /**
     * Link or unlink a display as part of a Sync Group. Owner / admin only, same as
     * [canToggleLock] -- and, like locking, forbidden while a watch party or broadcast forces the
     * display's own mode, since those already have their own notion of togetherness.
     */
    fun canLink(c: PlaybackContext): Boolean =
        (c.isOwner || c.isAdmin) && c.mode != WATCH_PARTY && c.mode != BROADCAST

    /**
     * Change the (personal) video quality. broadcast is hard-capped and cannot be changed.
     */
    fun canChangeQuality(c: PlaybackContext): Boolean =
        c.mode != BROADCAST

    /**
     * Open the picture-in-Picture / windowed popout. Forbidden in broadcast for everyone
     * (owner / admin included).
     */
    fun canPopout(c: PlaybackContext): Boolean =
        c.mode != BROADCAST

    /**
     * Start a watch party: anyone nearby when unlocked, owner / admin when locked.
     */
    fun canStartWatchParty(c: PlaybackContext): Boolean =
        !c.hasActiveParty && (c.isOwner || c.isAdmin || !c.isLocked)

    /**
     * Drive an active session (begin / pause / seek / end / restart). Host only.
     */
    fun canControlWatchParty(c: PlaybackContext): Boolean =
        c.isPartyHost

    /**
     * Close a session and free the display. Host, owner, or admin (covers a dead host).
     */
    fun canCloseWatchParty(c: PlaybackContext): Boolean =
        c.isPartyHost || c.isOwner || c.isAdmin

    /**
     * The lock the world actually sees: the base lock, or forced on by watch party / broadcast.
     */
    fun isEffectivelyLocked(mode: PlaybackMode, baseLocked: Boolean): Boolean =
        baseLocked || mode == WATCH_PARTY || mode == BROADCAST
}
