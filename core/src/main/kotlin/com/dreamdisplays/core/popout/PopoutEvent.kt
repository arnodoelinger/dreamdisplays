package com.dreamdisplays.core.popout

/**
 * Lifecycle events for popout surfaces.
 */
sealed interface PopoutEvent {
    val displayId: String

    data class Opened(override val displayId: String) : PopoutEvent
    data class Closed(override val displayId: String) : PopoutEvent

    data class BackendFailed(override val displayId: String, val reason: String? = null) : PopoutEvent
}
