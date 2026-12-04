package com.dreamdisplays.platform.client.render.thumbnail

import com.dreamdisplays.util.net.DreamHttpClient
import org.slf4j.LoggerFactory
import java.util.Locale

/**
 * Downloads thumbnail images over HTTP, sending the referer that some hosts require.
 */
internal object ThumbnailFetcher {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Fetches [url] and returns the body on HTTP 200, or `null` on any failure.
     */
    fun fetch(url: String): ByteArray? {
        return try {
            val response = DreamHttpClient.execute(
                url,
                DreamHttpClient.RequestOptions(
                    headers = DreamHttpClient.headersOf(
                        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36",
                        "Accept" to "image/jpeg,image/png,image/webp",
                        *listOfNotNull(refererFor(url)?.let { "Referer" to it }).toTypedArray(),
                    ),
                    connectTimeoutMs = 8_000,
                    readTimeoutMs = 15_000,
                ),
            )
            if (response.code != 200) {
                logger.warn("Thumbnail fetch got HTTP ${response.code} for $url.")
                null
            } else {
                response.body
            }
        } catch (e: Exception) {
            logger.warn("Thumbnail fetch failed for $url.", e)
            null
        }
    }

    private fun refererFor(url: String): String? {
        val host = runCatching { java.net.URI(url).host }.getOrNull()?.lowercase(Locale.ROOT) ?: return null
        return when {
            host.endsWith("kick.com") -> "https://kick.com/"
            host.endsWith("vimeocdn.com") || host.endsWith("vimeo.com") -> "https://vimeo.com/"
            host.endsWith("bilibili.com") || host.endsWith("hdslb.com") -> "https://www.bilibili.com/"
            else -> null
        }
    }
}
