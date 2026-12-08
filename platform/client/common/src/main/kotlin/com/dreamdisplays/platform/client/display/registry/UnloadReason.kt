package com.dreamdisplays.platform.client.display.registry

/**
 * Why every display is being unloaded; decides what survives the unload.
 */
enum class UnloadReason {
    LEVEL_CHANGE,
    SERVER_SWITCH,
    LEFT_TO_MENU,
    DISCONNECT,
    SHUTDOWN;

    val carriesPopouts: Boolean get() = this == LEVEL_CHANGE || this == SERVER_SWITCH
}
