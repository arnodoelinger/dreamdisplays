package com.dreamdisplays.core.popout

/**
 * Configuration for a pop-out window. The backend is chosen by the platform.
 */
data class WindowConfig(
    val backend: WindowBackend,
    val initialWidth: Int = 640,
    val initialHeight: Int = 360,
    val title: String = "DreamDisplays",
    val resizable: Boolean = true,
)
