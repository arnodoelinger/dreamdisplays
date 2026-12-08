@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourcePlane

/**
 * Probe geometry for one display: its plane and the listener pose the trace starts from.
 */
data class ProbeSource(val plane: SourcePlane, val listener: ListenerPose)
