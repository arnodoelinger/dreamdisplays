package com.dreamdisplays.platform.client.render.backend

/**
 * Which other mods are installed, as the loader reports it;
 * each loader installs its check at startup.
 */
object ModPresence {
    @Volatile
    private var check: (String) -> Boolean = { false }

    /**
     * Uses [isLoaded] (the loader's own mod list) for every later question.
     */
    fun install(isLoaded: (String) -> Boolean) {
        check = isLoaded
    }

    /**
     * `true` when any of the mods [ids] is installed.
     */
    fun isLoaded(vararg ids: String): Boolean = ids.any(check)
}
