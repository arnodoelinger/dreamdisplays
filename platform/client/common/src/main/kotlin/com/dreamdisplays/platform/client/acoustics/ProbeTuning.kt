package com.dreamdisplays.platform.client.acoustics

import com.dreamdisplays.core.audio.AcousticProbeTuning

/**
 * Client values for the voxel acoustic probe.
 */
internal val CLIENT_ACOUSTIC_PROBE_TUNING = AcousticProbeTuning(
    reverbRays = 24,
    reverbMaxDistance = 24.0,
    reverbMaxPierceSteps = 6,
    occlusionStepEpsilon = 0.15,
    maxOcclusionSteps = 5,
    occlusionSampleInset = 0.35,
    maxOcclusion = 3.0f,
    maxReflectivity = 1.5f,
    envIntervalTicks = 2,
    reverbIntervalTicks = 40,
    nearDistance = 16.0,
    midDistance = 48.0,
)
