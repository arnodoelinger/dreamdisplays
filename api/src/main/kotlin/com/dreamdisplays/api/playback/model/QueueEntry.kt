package com.dreamdisplays.api.playback.model

import kotlinx.serialization.Serializable

/**
 * One queued video on a display's Queue: the same `(url, lang)` pair [DisplayData.url]/
 * [DisplayData.lang] hold for the video currently playing, just waiting its turn.
 *
 * @since 1.9.x
 */
@Serializable
data class QueueEntry(val url: String, val lang: String = "")
