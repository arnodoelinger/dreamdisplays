package com.dreamdisplays.platform.client.render.scrub

import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.runtime.security.MediaHostGuard
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.texture.newDynamicTexture
import com.dreamdisplays.platform.client.render.texture.sha1Hex
import com.dreamdisplays.platform.client.utils.TextureUploadUtil
import com.dreamdisplays.platform.client.utils.identifier
import com.dreamdisplays.shared.policy.MediaHosts
import com.dreamdisplays.util.DreamCoroutines
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.RemovalCause
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * Generates and caches seek-bar scrub-preview thumbnails: sparse frames sampled across
 * the video duration via `FFmpeg`.
 */
object ScrubPreview {
    private val logger = LoggerFactory.getLogger(javaClass)

    private const val SAMPLE_COUNT = 20
    private const val THIRD_PARTY_SAMPLE_COUNT = 6
    private const val MIN_SAMPLE_SPACING_NANOS = 5_000_000_000L
    private const val EXTRACT_CONCURRENCY = 2
    private const val THIRD_PARTY_CONCURRENCY = 1

    const val FRAME_WIDTH = 256
    const val FRAME_HEIGHT = 144

    private class Frame(val timestampNanos: Long, val texture: Identifier)

    private val FRAMES: Cache<String, List<Frame>> = Caffeine.newBuilder()
        .maximumSize(8)
        .expireAfterAccess(30, TimeUnit.MINUTES)
        .removalListener<String, List<Frame>> { _, frames, cause ->
            if (cause != RemovalCause.REPLACED) releaseAll(frames)
        }
        .build()

    private val IN_FLIGHT: Cache<String, Boolean> = Caffeine.newBuilder()
        .maximumSize(64)
        .expireAfterWrite(10, TimeUnit.MINUTES)
        .build()

    /**
     * Schedules background generation of scrub-preview frames for [key] if
     * not already generated or in flight.
     */
    fun request(key: String, rawUrl: String, durationNanos: Long, seekByDecoding: Boolean = false) {
        if (durationNanos <= 0 || FRAMES.getIfPresent(key) != null) return
        if (IN_FLIGHT.asMap().putIfAbsent(key, true) != null) return

        logger.info("Requesting scrub preview for $key (durationNanos=$durationNanos).")

        DreamCoroutines.clientIo.launch {
            runCatching {
                val safeUrl = MediaHostGuard.resolveSafeUrl(rawUrl)
                generate(key, safeUrl, durationNanos, seekByDecoding)
            }.onFailure { e ->
                if (e is CancellationException) throw e

                logger.warn("Scrub preview generation failed for $key: ${e.message}.", e)
                FRAMES.put(key, [])
            }.also {
                IN_FLIGHT.invalidate(key)
            }
        }
    }

    /**
     * @return the texture of the frame nearest [positionNanos] for [key],
     * or `null` if not ready yet.
     */
    fun frameAt(key: String, positionNanos: Long): Identifier? {
        val frames = FRAMES.getIfPresent(key) ?: return null
        if (frames.isEmpty()) return null
        var lo = 0
        var hi = frames.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (frames[mid].timestampNanos <= positionNanos) lo = mid else hi = mid - 1
        }
        return frames[lo].texture
    }

    private suspend fun generate(key: String, sourceUrl: String, durationNanos: Long, seekByDecoding: Boolean) {
        val ffmpeg = FFmpegBinary.getPath()
        if (ffmpeg == null) {
            logger.warn("Scrub preview aborted for $key: no FFmpeg binary available.")
            FRAMES.put(key, [])
            return
        }
        val firstParty = MediaHosts.isFirstParty(sourceUrl)
        val samples = if (firstParty) SAMPLE_COUNT else THIRD_PARTY_SAMPLE_COUNT
        val concurrency = if (firstParty) EXTRACT_CONCURRENCY else THIRD_PARTY_CONCURRENCY
        val spacing = (durationNanos / samples).coerceAtLeast(MIN_SAMPLE_SPACING_NANOS)
        val timestamps = generateSequence(spacing / 2) { it + spacing }.takeWhile { it < durationNanos }.toList()
        logger.info("Generating $key: ${timestamps.size} sample(s), concurrency=$concurrency, ffmpeg=$ffmpeg.")

        val collected = Collections.synchronizedList(ArrayList<Frame>(timestamps.size))
        val semaphore = Semaphore(concurrency)
        FRAMES.put(key, [])
        val outcomes = coroutineScope {
            timestamps.map { ts ->
                async {
                    semaphore.withPermit {
                        val bytes = ScrubFrameExtractor.extract(key, ffmpeg, sourceUrl, ts, seekByDecoding)
                        val id = bytes?.let { registerFrame(key, ts, it) }
                        if (id != null) {
                            collected.add(Frame(ts, id))
                            FRAMES.put(key, collected.sortedBy { it.timestampNanos })
                        }
                        id != null
                    }
                }
            }.awaitAll()
        }
        val failures = outcomes.count { !it }
        logger.info("Generated $key: ${collected.size} frame(s) ready, $failures extraction failure(s).")
    }

    private fun registerFrame(key: String, timestampNanos: Long, bytes: ByteArray): Identifier? {
        val image = runCatching {
            ScrubFrameDecoder.decode(bytes)
        }.onFailure { e ->
            logger.warn("Scrub frame decode failed for $key@$timestampNanos: ${e.message}.")
        }.getOrNull() ?: return null

        val latch = CountDownLatch(1)
        var result: Identifier? = null
        Minecraft.getInstance().execute {
            runCatching {
                val texKey = "$key@$timestampNanos"
                val tex = newDynamicTexture({ "scrub-$texKey" }, image)
                val id = identifier("dreamdisplays", "scrub/${sha1Hex(texKey)}")
                Minecraft.getInstance().textureManager.register(id, tex)
                TextureUploadUtil.applyBilinearFilter(tex)
                result = id
            }.onFailure { e ->
                logger.warn("Scrub frame register failed for $key@$timestampNanos: ${e.message}.")
                runCatching { image.close() }
            }.also {
                latch.countDown()
            }
        }
        latch.await(5, TimeUnit.SECONDS)
        return result
    }

    private fun releaseAll(frames: List<Frame>?) {
        if (frames.isNullOrEmpty()) return
        Minecraft.getInstance().execute {
            for (f in frames) runCatching { Minecraft.getInstance().textureManager.release(f.texture) }
        }
    }
}
