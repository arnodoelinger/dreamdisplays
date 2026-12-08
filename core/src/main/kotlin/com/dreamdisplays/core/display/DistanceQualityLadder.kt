package com.dreamdisplays.core.display

import com.dreamdisplays.api.media.model.VideoQuality

/**
 * Steps a display's quality down as the viewer moves away.
 */
class DistanceQualityLadder(private val tuning: DistanceQualityTuning) {
    /**
     * Number of ladder steps currently applied (0 = full requested quality).
     */
    var steps: Int = 0; private set

    /**
     * Re-evaluates the steps for a distance [fraction].
     *
     * @return `true` if the step count changed.
     */
    fun update(fraction: Float): Boolean {
        var next = steps
        val thresholds = tuning.thresholds
        while (next < thresholds.size && fraction >= thresholds[next]) next++
        while (next > 0 && fraction < thresholds[next - 1] - tuning.hysteresis) next--
        if (next == steps) return false
        steps = next
        return true
    }

    /**
     * Drops all steps (for example in popout mode).
     *
     * @return `true` if there were any steps to drop.
     */
    fun reset(): Boolean {
        if (steps == 0) return false
        steps = 0
        return true
    }

    /**
     * Applies the current steps to [base].
     *
     * @return a fixed quality one ladder rung lower per step.
     */
    fun apply(base: VideoQuality): VideoQuality {
        if (steps <= 0) return base
        val ladder = tuning.ladder
        val baseHeight = base.targetHeight ?: tuning.defaultHeight
        val start = ladder.indexOfFirst { it <= baseHeight }.let { if (it < 0) ladder.lastIndex else it }
        return VideoQuality.Fixed(ladder[(start + steps).coerceAtMost(ladder.lastIndex)])
    }
}
