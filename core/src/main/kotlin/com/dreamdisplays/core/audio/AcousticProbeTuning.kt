package com.dreamdisplays.core.audio

/**
 * Ray counts, distances, clamps and probe cadence for acoustics.
 */
data class AcousticProbeTuning(
    val reverbRays: Int,
    val reverbMaxDistance: Double,
    val reverbMaxPierceSteps: Int,
    val occlusionStepEpsilon: Double,
    val maxOcclusionSteps: Int,
    val occlusionSampleInset: Double,
    val maxOcclusion: Float,
    val maxReflectivity: Float,
    val envIntervalTicks: Int,
    val reverbIntervalTicks: Int,
    val nearDistance: Double,
    val midDistance: Double,
)
