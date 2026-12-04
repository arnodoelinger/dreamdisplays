package com.dreamdisplays.platform.client.render.backend

import com.dreamdisplays.core.render.ShaderBackend

/**
 * Detects an active `Iris`, `OptiFine` or `Canvas` shader pack without hard dependencies.
 */
internal object ShaderPackCompat {
    /** `true` when any supported shader pack is currently in use. */
    val isShaderPackActive: Boolean get() = shaderBackend() != ShaderBackend.NONE

    /** Active shader backend, or [ShaderBackend.NONE]. */
    fun shaderBackend(): ShaderBackend = when {
        iris.query() -> ShaderBackend.IRIS
        optifine.query() -> ShaderBackend.OPTIFINE
        canvas -> ShaderBackend.CANVAS
        else -> ShaderBackend.NONE
    }

    private val iris: (() -> Boolean)? by lazy {
        runCatching {
            val apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi")
            val api = apiClass.getMethod("getInstance").invoke(null)
            val inUse = apiClass.getMethod("isShaderPackInUse")
            val query: () -> Boolean = { inUse.invoke(api) as? Boolean == true }
            query
        }.getOrNull()
    }

    private val optifine: (() -> Boolean)? by lazy {
        runCatching {
            val isShaders = Class.forName("net.optifine.Config").getMethod("isShaders")
            val query: () -> Boolean = { isShaders.invoke(null) as? Boolean == true }
            query
        }.getOrNull()
    }

    private val canvas: Boolean by lazy {
        classPresent("grondag.canvas.CanvasMod") || classPresent("io.vram.canvas.CanvasFabricMod")
    }

    private fun (() -> Boolean)?.query(): Boolean = this != null && runCatching { this() }.getOrDefault(false)

    private fun classPresent(name: String): Boolean =
        runCatching { Class.forName(name, false, ShaderPackCompat::class.java.classLoader) }.isSuccess
}
