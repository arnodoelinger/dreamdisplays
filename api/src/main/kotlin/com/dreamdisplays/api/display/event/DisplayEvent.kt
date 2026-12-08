package com.dreamdisplays.api.display.event

import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayState
import com.dreamdisplays.api.display.model.settings.DisplaySettings
import com.dreamdisplays.api.media.model.DreamMediaException

/**
 * Represents an event that occurred on a display.
 *
 * @since 1.8.x
 */
sealed interface DisplayEvent {
    /**
     * The ID of the display that the event occurred on.
     */
    val displayId: DisplayId

    /**
     * Created when a display is created.
     */
    data class Created(override val displayId: DisplayId, val display: DisplayInfo) : DisplayEvent

    /**
     * Created when a display is removed.
     */
    data class Removed(override val displayId: DisplayId) : DisplayEvent

    /**
     * Signifies that the display's settings have been changed.
     */
    data class SettingsChanged(
        override val displayId: DisplayId,
        val previous: DisplaySettings,
        val current: DisplaySettings,
    ) : DisplayEvent

    /**
     * Signifies that the display's state has changed.
     */
    data class StateChanged(
        override val displayId: DisplayId,
        val previous: DisplayState,
        val current: DisplayState,
    ) : DisplayEvent

    /**
     * Signifies that the display's URL has changed.
     */
    data class UrlChanged(override val displayId: DisplayId, val url: String?) : DisplayEvent

    /**
     * Signifies that addon data on the display changed;
     *
     * [keys] are the keys that were added, changed or removed.
     */
    data class CustomDataChanged(override val displayId: DisplayId, val keys: Set<String>) : DisplayEvent

    /**
     * Signifies that the display's media has encountered an error.
     */
    data class MediaError(override val displayId: DisplayId, val cause: DreamMediaException) : DisplayEvent
}
