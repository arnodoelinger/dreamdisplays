package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.core.display.DistanceQualityTuning
import com.dreamdisplays.core.playback.TimelineTuning

/**
 * Client drift-correction values for the timeline follower.
 */
internal val CLIENT_TIMELINE_TUNING = TimelineTuning(
    catchUpToleranceMs = 1_500L,
    aheadToleranceMs = 3_500L,
    seekLeadMs = 2_500L,
    seekCooldownMs = 7_000L,
    maxLeadMs = 20_000L,
    leadMarginMs = 500L,
    maxBackoffShift = 3,
    maxBackoffToleranceMs = 10_000L,
    endMarginMs = 500L,
)

/**
 * Client quality ladder and distance thresholds for displays.
 */
internal val CLIENT_DISTANCE_QUALITY_TUNING = DistanceQualityTuning(
    ladder = [2160, 1440, 1080, 720, 480, 360, 240, 144],
    thresholds = [0.66f, 0.75f],
    hysteresis = 0.05f,
    defaultHeight = 1080,
)
