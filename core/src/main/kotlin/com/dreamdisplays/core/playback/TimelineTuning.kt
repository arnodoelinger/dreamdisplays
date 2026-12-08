package com.dreamdisplays.core.playback

/**
 * Drift thresholds and seek timing for a [TimelineFollower].
 */
data class TimelineTuning(
    val catchUpToleranceMs: Long,
    val aheadToleranceMs: Long,
    val seekLeadMs: Long,
    val seekCooldownMs: Long,
    val maxLeadMs: Long,
    val leadMarginMs: Long,
    val maxBackoffShift: Int,
    val maxBackoffToleranceMs: Long,
    val endMarginMs: Long,
)
