package com.dreamdisplays.platform.client.displays

import com.dreamdisplays.core.display.DistanceQualityTuning

/** Client quality ladder and distance thresholds for displays. */
internal val CLIENT_DISTANCE_QUALITY_TUNING = DistanceQualityTuning(
    ladder = [2160, 1440, 1080, 720, 480, 360, 240, 144],
    thresholds = [0.66f, 0.75f],
    hysteresis = 0.05f,
    defaultHeight = 1080,
)
