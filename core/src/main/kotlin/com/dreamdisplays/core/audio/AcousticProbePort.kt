@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticEnvironment
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourcePlane

/**
 * Traces the world around a display.
 */
interface AcousticProbePort {
    /**
     * Reverb character of the space around [plane].
     */
    fun probeReverb(plane: SourcePlane): AcousticEnvironment

    /**
     * Occlusion from 0 (open) to 1 (blocked) between [plane] and [listener].
     */
    fun probeOcclusion(plane: SourcePlane, listener: ListenerPose): Float
}
