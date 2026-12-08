package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.media.audio.engine.AcousticsEngine
import com.dreamdisplays.platform.client.runtime.ClientState

/**
 * Installs the 3D acoustics engine and seeds it with the current config
 * (quality tier, output profile, loudness normalization, etc.).
 */
object AudioModule : DreamDisplaysModule {
    private var engine: AcousticsEngine? = null

    override val id: String = "dreamdisplays:client_audio"

    /**
     * Applies a changed loudness normalization setting to every display at once.
     */
    fun setLoudnessNormalization(enabled: Boolean) {
        engine?.setLoudnessNormalization(enabled)
    }

    override fun install(context: ModuleContext) {
        val engine = AcousticsEngine().also { this.engine = it }
        engine.setGlobalQuality(ClientState.current.config.audioAcoustics)
        engine.setBinauralOutput(ClientState.current.config.audioBinauralOutput)
        engine.setLoudnessNormalization(ClientState.current.config.audioNormalization)
        context.services.register(CoreServices.ACOUSTICS, engine)
    }
}
