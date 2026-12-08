package com.dreamdisplays.media.player.pipeline

import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.api.media.player.GpuTextureRef
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.LockSupport

/**
 * Render-facing contract shared by the JVM ([VideoFramePipe]) and native
 * ([NativeVideoFramePipe]) video pipes.
 */
internal interface FramePipe {
    val lastFrameReceivedNanos: AtomicLong
    var popoutFrameSink: ((ByteBuffer, Int, Int, FramePixelFormat) -> Unit)?

    /**
     * @return `true` once a frame is available for upload or has already
     * been uploaded to the GPU texture.
     */
    fun textureFilled(): Boolean

    /**
     * Uploads the ready frame to [texture] if one is available.
     *
     * Must be called from the render thread.
     *
     * @return true when a frame was actually uploaded (drives
     * the dual-texture quality handoff).
     */
    fun updateFrame(texture: GpuTextureRef, actualW: Int, actualH: Int): Boolean

    /**
     * Uploads the ready I420 frame into the three plane textures if one is
     * available.
     *
     * Only meaningful for pipes producing planar output (GPU-YUV mode);
     * no-op otherwise.
     *
     * Must be called from the render thread.
     *
     * @return `true` when a frame was actually uploaded.
     */
    fun updateFramePlanar(y: GpuTextureRef, u: GpuTextureRef, v: GpuTextureRef, actualW: Int, actualH: Int): Boolean =
        false

    /**
     * Discards the current ready frame.
     *
     * Call when stopping or seeking.
     */
    fun clear()

    /**
     * Drops non-essential raw frame buffers while a session is fully
     * warm-parked.
     */
    fun trimForPark() = clear()

    /**
     * Releases GPU resources. Must be called from the render thread
     * on permanent shutdown.
     */
    fun cleanup()
}

/**
 * Caches the most recent frame handed to a pipe's raw-frame sink
 * (popout / menu preview) so a sink that attaches late gets an
 * immediate first frame instead of a blank one.
 */
internal class LastFrameCache {
    private val lock = Any()
    private var buffer: ByteBuffer? = null
    private var width = 0
    private var height = 0
    private var storedAtNanos = 0L
    private var format = FramePixelFormat.RGB24

    /**
     * Reader-thread only: stores a copy of the first [size] bytes of
     * [src] (read from position 0).
     */
    fun store(src: ByteBuffer, w: Int, h: Int, size: Int, fmt: FramePixelFormat): Unit = synchronized(lock) {
        val now = System.nanoTime()
        val sameShape = buffer != null && w == width && h == height && fmt == format
        if (sameShape && now - storedAtNanos < STORE_INTERVAL_NANOS) return
        storedAtNanos = now
        var dst = buffer
        if (dst == null || dst.capacity() < size) {
            dst = ByteBuffer.allocateDirect(size)
        }
        dst.clear()
        val view = src.duplicate()
        view.position(0).limit(size)
        dst.put(view)
        dst.flip()
        width = w
        height = h
        format = fmt
        buffer = dst
    }

    /**
     * Replays the cached frame into [sink], if one has been stored yet.
     *
     * Safe to call from any thread.
     */
    fun replay(sink: (ByteBuffer, Int, Int, FramePixelFormat) -> Unit): Unit = synchronized(lock) {
        val buf = buffer ?: return
        sink(buf.duplicate(), width, height, format)
    }

    private companion object {
        const val STORE_INTERVAL_NANOS = 250_000_000L
    }
}

/**
 * A / V pacing shared by both frame pipes: sleep until a frame is due,
 * drop when too late.
 */
internal object FramePacing {
    private const val SPIN_THRESHOLD_NS = 300L * 1_000L
    private const val DROP_THRESHOLD_NS = 80_000_000L
    private const val ABORT_POLL_NS = 50L * 1_000_000L
    private const val SUSPICIOUS_WAIT_NS = 2_000_000_000L
    private const val STALE_TIMELINE_DIFF_NS = 1_000_000_000L
    private const val MAX_PACING_WAIT_NS = 1_500_000_000L
    private const val GIVE_UP_PRESENT_THRESHOLD_NS = DROP_THRESHOLD_NS
    private val lastWarnNanos = AtomicLong(0)
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Paces the reader thread against the audio clock: parks / spins
     * until [videoPts] is due, then re-samples the clock to
     * decide whether to present or drop the frame.
     *
     * [dropWhenBehind] is consulted only for a frame that ended up behind
     * the clock: dropping one pays off when a fresher frame is already
     * decoded, and is pure loss when it is the newest picture there is
     * (the decoder is behind, and dropping freezes the screen without
     * helping it catch up).
     */
    fun pace(
        videoPts: Long,
        audioClock: () -> Long,
        abort: () -> Boolean = { false },
        dropStaleTimeline: Boolean = true,
        dropWhenBehind: () -> Boolean = { true },
        leadNs: Long = 0L,
    ): Boolean {
        val started = System.nanoTime()
        val due = videoPts - leadNs
        while (true) {
            if (abort()) return true
            val clock = audioClock()
            val diff = due - if (clock >= 0) clock else due
            if (diff <= 0) break
            if (dropStaleTimeline && diff >= STALE_TIMELINE_DIFF_NS) {
                val now = System.nanoTime()
                val last = lastWarnNanos.get()
                if (now - last >= 1_000_000_000L && lastWarnNanos.compareAndSet(last, now)) {
                    logger.debug(
                        "Dropping stale frame (videoPts=${videoPts / 1_000_000} ms, " +
                                "audioClock=${clock / 1_000_000} ms, diff=${diff / 1_000_000} ms); " +
                                "clock belongs to a different timeline than the frame."
                    )
                }
                return true
            }
            if (System.nanoTime() - started >= MAX_PACING_WAIT_NS) {
                if (diff <= GIVE_UP_PRESENT_THRESHOLD_NS) {
                    logger.warn(
                        "Pacing wait hit ${MAX_PACING_WAIT_NS / 1_000_000} ms with nearly-due frame " +
                                "(videoPts=${videoPts / 1_000_000} ms, audioClock=${clock / 1_000_000} ms); " +
                                "clock appears frozen, presenting instead of dropping."
                    )
                    break
                }
                logger.warn(
                    "Gave up pacing after ${MAX_PACING_WAIT_NS / 1_000_000} ms " +
                            "(videoPts=${videoPts / 1_000_000} ms, audioClock=${clock / 1_000_000} ms); " +
                            "dropping the frame."
                )
                return true
            }
            if (diff >= SUSPICIOUS_WAIT_NS) {
                val now = System.nanoTime()
                val last = lastWarnNanos.get()
                if (now - last >= 1_000_000_000L && lastWarnNanos.compareAndSet(last, now)) {
                    logger.warn(
                        "Pacing wait of ${diff / 1_000_000} ms (videoPts=${videoPts / 1_000_000} ms, " +
                                "audioClock=${clock / 1_000_000} ms); clock stalled or far behind; waiting."
                    )
                }
            }
            if (diff > SPIN_THRESHOLD_NS) {
                LockSupport.parkNanos(minOf(diff - SPIN_THRESHOLD_NS, ABORT_POLL_NS))
                if (Thread.interrupted()) {
                    Thread.currentThread().interrupt()
                    break
                }
                continue
            }
            val deadline = System.nanoTime() + diff
            while (System.nanoTime() < deadline) {
                if (abort()) return true
                Thread.onSpinWait()
            }
            break
        }
        val latestClock = audioClock()
        val latestDiff = videoPts - if (latestClock >= 0) latestClock else videoPts
        return latestDiff < -DROP_THRESHOLD_NS && dropWhenBehind()
    }
}
