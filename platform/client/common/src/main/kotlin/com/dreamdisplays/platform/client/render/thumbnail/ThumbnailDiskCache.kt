package com.dreamdisplays.platform.client.render.thumbnail

import com.dreamdisplays.platform.client.render.texture.sha1Hex
import com.dreamdisplays.util.DreamCoroutines
import kotlinx.coroutines.launch
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Disk cache for YouTube thumbnail images.
 */
internal object ThumbnailDiskCache {
    private val DIR: Path = Path.of("config", "dreamdisplays", "thumb-cache")
    private const val TTL_MS = 7L * 24L * 60L * 60L * 1_000L

    /**
     * @return the cached bytes for [cacheKey], or `null` when missing, expired or unreadable.
     */
    fun read(cacheKey: String): ByteArray? = try {
        val f = file(cacheKey)
        when {
            !f.isFile -> null
            System.currentTimeMillis() - f.lastModified() > TTL_MS -> {
                f.delete(); null
            }

            else -> Files.readAllBytes(f.toPath())
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Writes [bytes] for [cacheKey] in the background, replacing any previous file atomically.
     */
    @Suppress("BlockingMethodInNonBlockingContext")
    fun writeAsync(cacheKey: String, bytes: ByteArray) {
        DreamCoroutines.clientIo.launch {
            try {
                Files.createDirectories(DIR)
                val target = file(cacheKey)
                val tmp = File(target.parentFile, target.name + ".tmp")
                Files.write(tmp.toPath(), bytes)
                Files.move(
                    tmp.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun file(cacheKey: String): File =
        File(DIR.toFile(), sha1Hex(cacheKey) + ".jpg")
}
