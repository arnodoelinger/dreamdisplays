@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.render.thumbnail

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.source.YouTubeUrls
import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.texture.newDynamicTexture
import com.dreamdisplays.platform.client.render.texture.sha1Hex
import com.dreamdisplays.platform.client.utils.TextureUploadUtil
import com.dreamdisplays.platform.client.utils.identifier
import com.dreamdisplays.util.AsyncMemo
import com.dreamdisplays.util.DreamCoroutines
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import com.mojang.blaze3d.platform.NativeImage
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.launch
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.DynamicTexture
import org.slf4j.LoggerFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO
import kotlin.coroutines.cancellation.CancellationException

/**
 * Downloads, caches and registers video thumbnails from YouTube
 * and other sources as Minecraft textures.
 */
object Thumbnails {
    private val logger = LoggerFactory.getLogger(javaClass)

    private val READY: Cache<String, Identifier> = Caffeine.newBuilder()
        .maximumSize(1_024)
        .expireAfterAccess(6, TimeUnit.HOURS)
        .removalListener<String, Identifier> { _, id, _ -> releaseTexture(id) }
        .build()

    private val AVG_COLOR: Cache<String, Int> = Caffeine.newBuilder()
        .maximumSize(1_024)
        .expireAfterAccess(6, TimeUnit.HOURS)
        .build()

    private val AMBIENT_TEX: Cache<String, Identifier> = Caffeine.newBuilder()
        .maximumSize(1_024)
        .expireAfterAccess(6, TimeUnit.HOURS)
        .removalListener<String, Identifier> { _, id, _ -> releaseTexture(id) }
        .build()

    private val IN_FLIGHT: Cache<String, Boolean> = Caffeine.newBuilder()
        .maximumSize(512)
        .expireAfterWrite(2, TimeUnit.MINUTES)
        .build()

    private val FAILED: Cache<String, Boolean> = Caffeine.newBuilder()
        .maximumSize(1_024)
        .expireAfterWrite(5, TimeUnit.MINUTES)
        .build()

    private val BYTES = AsyncMemo<String, ByteArray>(
        maxSize = 512,
        ttlMs = 30L * 60L * 1_000L,
        scope = DreamCoroutines.clientIo,
        tag = "thumbnail",
    )

    private const val MAXRES_PLACEHOLDER_MAX_BYTES = 4_096

    enum class Quality { HIGH, LOW }

    init {
        try {
            ImageIO.scanForPlugins()
        } catch (t: Throwable) {
            logger.warn("Image IO failed to scan: ${t.message ?: t::class.java.name}.")
        }
    }

    /**
     * @return the registered texture [Identifier] for [videoId] at [quality], or `null` if not loaded.
     */
    fun get(videoId: String, quality: Quality = Quality.HIGH): Identifier? = READY.getIfPresent(key(videoId, quality))

    /**
     * @return the average ARGB color of [videoId]'s thumbnail, or `null` until it has been decoded.
     */
    fun averageColor(videoId: String): Int? = AVG_COLOR.getIfPresent(videoId)

    /**
     * @return the blurred ambient-backdrop texture [Identifier] for [videoId], or `null` until decoded.
     */
    fun ambientTexture(videoId: String): Identifier? = AMBIENT_TEX.getIfPresent(videoId)

    /**
     * `true` when [videoId]'s thumbnail at [quality] recently failed, so the UI shows placeholder art
     * instead of retrying.
     */
    fun isFailed(videoId: String, quality: Quality = Quality.HIGH): Boolean =
        FAILED.getIfPresent(key(videoId, quality)) != null

    /**
     * Schedules a background download of [videoId]'s thumbnail at [quality] unless it is in flight,
     * ready or recently failed.
     */
    fun request(videoId: String, quality: Quality = Quality.HIGH) {
        val k = key(videoId, quality)
        if (READY.getIfPresent(k) != null || FAILED.getIfPresent(k) != null) return
        if (IN_FLIGHT.asMap().putIfAbsent(k, true) != null) return
        DreamCoroutines.clientIo.launch {
            download(videoId, k, loadBytesAsync(k) { fetchForQuality(videoId, quality) })
        }
    }

    /**
     * Schedules a background download of the image at [directUrl], cached and registered under [key]
     * (e.g. a Twitch composite key) instead of deriving a YouTube thumbnail URL from an ID.
     */
    fun request(key: String, directUrl: String) {
        if (READY.getIfPresent(key) != null || FAILED.getIfPresent(key) != null) return
        if (IN_FLIGHT.asMap().putIfAbsent(key, true) != null) return
        DreamCoroutines.clientIo.launch { download(key, key, loadBytesAsync(key) { ThumbnailFetcher.fetch(directUrl) }) }
    }

    private fun key(videoId: String, quality: Quality): String =
        if (quality == Quality.HIGH) videoId else "$videoId@lq"

    private fun releaseTexture(id: Identifier?) {
        if (id == null) return
        Minecraft.getInstance().execute { Minecraft.getInstance().textureManager.release(id) }
    }

    private fun loadBytesAsync(key: String, fetchBytes: () -> ByteArray?): Deferred<ByteArray> =
        BYTES.load(key) { loadBytes(key, fetchBytes) }

    private fun loadBytes(key: String, fetchBytes: () -> ByteArray?): ByteArray {
        ThumbnailDiskCache.read(key)?.let { return it }
        val bytes = fetchBytes() ?: throw IOException("thumbnail HTTP fetch failed")
        ThumbnailDiskCache.writeAsync(key, bytes)
        return bytes
    }

    private fun fetchForQuality(videoId: String, quality: Quality): ByteArray? = when (quality) {
        Quality.LOW -> ThumbnailFetcher.fetch(YouTubeUrls.mqThumbnailUrl(videoId))
        Quality.HIGH -> {
            val maxRes = ThumbnailFetcher.fetch(YouTubeUrls.maxResThumbnailUrl(videoId))
            if (maxRes != null && maxRes.size > MAXRES_PLACEHOLDER_MAX_BYTES) maxRes
            else ThumbnailFetcher.fetch(YouTubeUrls.mqThumbnailUrl(videoId))
        }
    }

    private suspend fun download(avgColorKey: String, cacheKey: String, bytesDeferred: Deferred<ByteArray>) {
        runCatching { bytesDeferred.await() }
            .onSuccess { bytes ->
                Minecraft.getInstance().execute { register(avgColorKey, cacheKey, bytes) }
            }
            .onFailure { e ->
                if (e is CancellationException) throw e

                logger.warn("Fetch failed for $cacheKey: ${e.message}.")
                BYTES.invalidate(cacheKey)
                IN_FLIGHT.invalidate(cacheKey)
                FAILED.put(cacheKey, true)
            }
    }

    private fun register(avgColorKey: String, key: String, bytes: ByteArray) {
        var image: NativeImage? = null
        var tex: DynamicTexture? = null
        var ambientImage: NativeImage? = null
        var ambientTex: DynamicTexture? = null

        runCatching {
            val decoded = ThumbnailDecoder.decode(bytes)
            image = decoded.image
            ambientImage = decoded.ambientImage
            tex = newDynamicTexture({ "yt-thumb-$key" }, decoded.image)
            val id = identifier(Initializer.MOD_ID, "yt_thumb/${sha1Hex(key)}")
            Minecraft.getInstance().textureManager.register(id, tex)
            TextureUploadUtil.applyBilinearFilter(tex)
            AVG_COLOR.put(avgColorKey, decoded.avgColor)
            READY.put(key, id)

            if (AMBIENT_TEX.getIfPresent(avgColorKey) == null) {
                ambientTex = newDynamicTexture({ "yt-thumb-ambient-$avgColorKey" }, decoded.ambientImage)
                val ambientId = identifier(Initializer.MOD_ID, "yt_thumb_ambient/${sha1Hex(avgColorKey)}")
                Minecraft.getInstance().textureManager.register(ambientId, ambientTex)
                TextureUploadUtil.applyBilinearFilter(ambientTex)
                AMBIENT_TEX.put(avgColorKey, ambientId)
            } else {
                decoded.ambientImage.close()
            }
        }.onFailure { e ->
            logger.warn("Decode / register failed for $key: ${e.message}.")
            BYTES.invalidate(key)
            FAILED.put(key, true)
            runCatching { tex?.close() ?: image?.close() }
            runCatching { ambientTex?.close() ?: ambientImage?.close() }
        }.also {
            IN_FLIGHT.invalidate(key)
        }
    }
}
