package com.dreamdisplays.core.server.meta

import org.semver4j.Semver

/**
 * Checks for updates of plugin / mod from GitHub releases.
 */
object VersionState {
    @Volatile
    var modLatestVersion: Semver? = null

    @Volatile
    var pluginLatestVersion: String? = null
}
