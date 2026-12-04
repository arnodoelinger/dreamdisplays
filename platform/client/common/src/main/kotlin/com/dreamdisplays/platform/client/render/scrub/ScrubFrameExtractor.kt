package com.dreamdisplays.platform.client.render.scrub

import com.dreamdisplays.media.player.process.MediaProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.slf4j.LoggerFactory
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Runs one `FFmpeg` process that extracts a single scrub-preview frame at a given offset
 * and returns its encoded bytes.
 */
internal object ScrubFrameExtractor {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val EXTRACT_TIMEOUT = 25.seconds

    /**
     * Extracts the frame at [offsetNanos] from [sourceUrl] and returns it encoded,
     * or `null` when extraction failed or timed out.
     */
    suspend fun extract(
        key: String, ffmpeg: String, sourceUrl: String, offsetNanos: Long, seekByDecoding: Boolean,
    ): ByteArray? =
        coroutineScope {
            val proc = runCatching {
                MediaProcess.buildFrameExtract(
                    ffmpeg, sourceUrl, offsetNanos, ScrubPreview.FRAME_WIDTH, ScrubPreview.FRAME_HEIGHT, seekByDecoding,
                )
            }.onFailure { e ->
                logger.warn("Scrub frame process start failed for $key@$offsetNanos: ${e.message}.")
            }.getOrNull() ?: return@coroutineScope null

            val stderrDeferred =
                async(Dispatchers.IO) { runCatching { proc.errorStream.use { it.readBytes() } }.getOrNull() }
            val stdoutDeferred =
                async(Dispatchers.IO) { runCatching { proc.inputStream.use { it.readBytes() } }.getOrNull() }

            val result = runCatching {
                val exited = withTimeoutOrNull(EXTRACT_TIMEOUT) {
                    withContext(Dispatchers.IO) { proc.waitFor() }
                }

                val bytes = stdoutDeferred.await()
                stderrDeferred.await()

                when {
                    exited == null -> {
                        logger.warn("Scrub frame extraction timed out for $key@$offsetNanos.")
                        null
                    }

                    bytes == null || bytes.isEmpty() -> {
                        logger.warn("Scrub frame extraction produced no output for $key@$offsetNanos (exit=${proc.exitValue()}).")
                        null
                    }

                    else -> bytes
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                logger.warn("Scrub frame extraction failed for $key@$offsetNanos: ${e.message}.")
            }
            try {
                result.getOrNull()
            } finally {
                MediaProcess.gracefulDestroy(proc)
            }
        }
}
