package com.dreamdisplays.platform.client.lifecycle

/**
 * Told about every phase change, after the listeners of the new phase have run.
 */
fun interface PhaseObserver {
    fun onPhaseChanged(from: ClientPhase, to: ClientPhase)
}
