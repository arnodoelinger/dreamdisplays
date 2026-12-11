package com.dreamdisplays.api.playback.model

/**
 * Bounds for a display's per-display audio range, in blocks.
 *
 * Shared so the menu slider, the chat command and the server-side clamp cannot drift apart: the
 * slider offered 8..128 while the command accepted anything from 1 upwards and the server clamped
 * only the lower end, so a value the UI could never produce could still be stored and then shown
 * back in the slider as something else.
 *
 * `null` rather than a value in this range means "auto": each viewer's own audible radius applies.
 *
 * @since 1.10.x
 */
object AudioRange {
    /**
     * Narrowest audio range a display may be set to.
     */
    const val MIN: Int = 8

    /**
     * Widest audio range a display may be set to. A display's range only ever *narrows* a viewer's
     * own audible radius, so this is a usability bound rather than a safety one.
     */
    const val MAX: Int = 128

    /**
     * [blocks] clamped into [MIN]..[MAX], or `null` (auto) when it is `null`.
     */
    fun clamp(blocks: Int?): Int? = blocks?.coerceIn(MIN, MAX)

    /**
     * `true` if [blocks] is a range a client could legitimately have asked for.
     */
    fun isValid(blocks: Int): Boolean = blocks in MIN..MAX
}
