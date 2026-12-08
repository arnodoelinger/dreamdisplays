package com.dreamdisplays.core.display

/**
 * Quality ladder and distance thresholds for [DistanceQualityLadder].
 */
data class DistanceQualityTuning(
    val ladder: List<Int>,
    val thresholds: List<Float>,
    val hysteresis: Float,
    val defaultHeight: Int,
)
