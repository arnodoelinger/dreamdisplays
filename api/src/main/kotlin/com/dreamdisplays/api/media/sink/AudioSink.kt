package com.dreamdisplays.api.media.sink

/**
 * PCM audio output controlled by the media player.
 *
 * @since 1.8.x
 */
interface AudioSink : AutoCloseable {
    /**
     * `true` when the platform audio output is ready to accept data.
     */
    val isAvailable: Boolean

    /**
     * Queues decoded PCM bytes with their media timestamp in microseconds.
     */
    fun onAudioData(pcmData: ByteArray, timestampUs: Long)

    /**
     * Sets the output volume multiplier.
     */
    fun setVolume(volume: Float)

    /**
     * Drops buffered audio so playback can resume after a seek or stream reset.
     */
    fun flush()
}
