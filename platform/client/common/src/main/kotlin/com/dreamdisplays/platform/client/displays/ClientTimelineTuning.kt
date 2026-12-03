package com.dreamdisplays.platform.client.displays

import com.dreamdisplays.core.playback.TimelineTuning

/** Client drift-correction values for the timeline follower. */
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
