package com.dreamdisplays.platform.server.storage

import com.dreamdisplays.util.json.JsonFileStore
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/**
 * On-disk locations of the per-server display registries. Names are filesystem-safe
 * (a slug plus a hash of the server id); the pre-slug name is still read as a fallback
 * so existing data keeps loading.
 */
internal object ServerDisplayFiles {
    /**
     * The file new saves are written to.
     */
    fun writeFile(files: JsonFileStore, serverId: String): File =
        files.file("server-${safeId(serverId)}-displays.json")

    /**
     * The file to load from: the current name if it exists, otherwise the legacy one if present.
     */
    fun readFile(files: JsonFileStore, serverId: String): File {
        val current = writeFile(files, serverId)
        val legacy = files.file("server-$serverId-displays.json")
        return if (current.exists() || !legacy.exists()) current else legacy
    }

    private fun safeId(serverId: String): String {
        val slug = serverId
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_')
            .take(48)
            .ifEmpty { "server" }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(serverId.toByteArray(Charsets.UTF_8))
            .take(6)
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        return "$slug-$hash"
    }
}
