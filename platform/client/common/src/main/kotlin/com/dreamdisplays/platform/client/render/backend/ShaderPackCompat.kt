package com.dreamdisplays.platform.client.render.backend

import com.dreamdisplays.core.render.ShaderBackend

/**
 * Detects an active `Iris`, `OptiFine` or `Canvas` shader pack without hard dependencies.
 */
internal object ShaderPackCompat {
    /**
     * `true` when any supported shader pack is currently in use.
     */
    val isShaderPackActive: Boolean get() = shaderBackend() != ShaderBackend.NONE

    /**
     * Active shader backend, or [ShaderBackend.NONE].
     */
    fun shaderBackend(): ShaderBackend = when {
        IrisCompat.isShaderPackInUse -> ShaderBackend.IRIS
        OptiFineCompat.isShaderPackInUse -> ShaderBackend.OPTIFINE
        CompatMod.CANVAS.isLoaded -> ShaderBackend.CANVAS
        else -> ShaderBackend.NONE
    }
}
