package com.dreamdisplays.core.server.commands

import java.util.*

/**
 * Filter display list.
 */
enum class ListFilter(val token: String) {
    MINE("mine"),
    WORLD("world"),
    OWNER("owner"),
    SYNC("sync");

    companion object {
        val tokens: List<String> = entries.map { it.token }

        fun fromToken(raw: String?): ListFilter? {
            val token = raw?.lowercase(Locale.ROOT) ?: return null
            return entries.firstOrNull { it.token == token }
        }
    }
}
