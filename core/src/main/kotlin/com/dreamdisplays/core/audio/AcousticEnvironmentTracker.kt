@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticEnvironment
import com.dreamdisplays.api.media.audio.AcousticQuality

/**
 * Decides when a display re-runs the acoustic probe and caches the result
 * between runs.
 */
class AcousticEnvironmentTracker(
    private val probe: AcousticProbePort,
    private val tuning: AcousticProbeTuning,
    seed: Int,
) {
    private var cachedEnvironment: AcousticEnvironment = AcousticEnvironment.OPEN_AIR
    private var cachedReverb: AcousticEnvironment? = null
    private var envCountdown: Int = seed.mod(tuning.envIntervalTicks)
    private var reverbCountdown: Int = seed.mod(tuning.reverbIntervalTicks)

    /**
     * Drops the cached reverb after the source plane changed.
     */
    fun onPlaneChanged() {
        cachedReverb = null
    }

    /**
     * @return the environment for this tick.
     */
    fun update(
        tier: AcousticQuality,
        enabled: Boolean,
        silent: Boolean,
        distance: Double,
        source: () -> ProbeSource,
    ): AcousticEnvironment {
        if (!enabled || (tier != AcousticQuality.ADVANCED && tier != AcousticQuality.ULTRA)) {
            cachedEnvironment = AcousticEnvironment.OPEN_AIR
            cachedReverb = null
            envCountdown = 0
            return cachedEnvironment
        }
        if (silent) return cachedEnvironment
        reverbCountdown--
        if (envCountdown > 0) {
            envCountdown--
            return cachedEnvironment
        }
        val (plane, listener) = source()
        val reverb = cachedReverb?.takeIf { reverbCountdown > 0 }
            ?: probe.probeReverb(plane).also {
                cachedReverb = it
                reverbCountdown = tuning.reverbIntervalTicks
            }
        cachedEnvironment = reverb.copy(occlusion = probe.probeOcclusion(plane, listener))
        envCountdown = when {
            distance < tuning.nearDistance -> tuning.envIntervalTicks
            distance < tuning.midDistance -> tuning.envIntervalTicks * 2
            else -> tuning.envIntervalTicks * 4
        }
        return cachedEnvironment
    }
}
