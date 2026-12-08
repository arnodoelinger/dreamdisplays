package com.dreamdisplays.core.server.utils

import org.semver4j.Semver

/**
 * Utility for parsing and sanitizing version strings.
 */
object VersionUtil {
    private val DISALLOWED_CHARS = "[^0-9A-Za-z+.-]".toRegex()

    private const val MAX_VERSION_LENGTH = 64

    /**
     * @return the parsed [Semver], or `null` if [raw] is empty, oversized,
     * or not coercible to a version.
     */
    fun parseOrNull(raw: String): Semver? {
        if (raw.isEmpty() || raw.length > MAX_VERSION_LENGTH) return null
        val sanitized = raw.trim().replace(DISALLOWED_CHARS, "").takeIf { it.isNotEmpty() } ?: return null
        return Semver.coerce(sanitized)
    }
}
