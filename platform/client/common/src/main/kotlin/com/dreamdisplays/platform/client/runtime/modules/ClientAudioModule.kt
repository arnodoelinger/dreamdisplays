package com.dreamdisplays.platform.client.runtime.modules

import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.runtime.DreamDisplaysModule
import com.dreamdisplays.core.runtime.ModuleContext
import com.dreamdisplays.media.audio.engine.AcousticsEngine
import com.dreamdisplays.platform.client.managers.ClientStateManager

/** Installs the 3D acoustics engine and seeds it with the current config (quality tier, output profile, loudness normalization). */
object ClientAudioModule : DreamDisplaysModule {
    private var engine: AcousticsEngine? = null

    /** Applies a changed loudness normalization setting to every display at once. */
    fun setLoudnessNormalization(enabled: Boolean) {
        engine?.setLoudnessNormalization(enabled)
    }

    override val id: String = "dreamdisplays:client_audio"

    override fun install(context: ModuleContext) {
        val engine = AcousticsEngine().also { this.engine = it }
        engine.setGlobalQuality(ClientStateManager.config.audioAcoustics)
        engine.setBinauralOutput(ClientStateManager.config.audioBinauralOutput)
        engine.setLoudnessNormalization(ClientStateManager.config.audioNormalization)
        context.services.register(CoreServices.ACOUSTICS, engine)
    }
}
