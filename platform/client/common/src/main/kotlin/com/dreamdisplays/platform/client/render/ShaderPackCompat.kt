package com.dreamdisplays.platform.client.render

import com.dreamdisplays.core.render.ShaderBackend
import java.lang.reflect.Method

/** Shader-pack detector: checks for `Iris`, `OptiFine`, or `Canvas` shader packs without adding hard dependencies. */
internal object ShaderPackCompat {
    /** True when any supported shader pack is currently in use. */
    val isShaderPackActive: Boolean get() = shaderBackend() != ShaderBackend.NONE

    /** Active shader backend, or [ShaderBackend.NONE]. */
    fun shaderBackend(): ShaderBackend = when {
        irisShaderPackActive() -> ShaderBackend.IRIS
        optifineShaderPackActive() -> ShaderBackend.OPTIFINE
        canvasRendererActive() -> ShaderBackend.CANVAS
        else -> ShaderBackend.NONE
    }

    private val irisApi: Pair<Any, Method>? by lazy {
        runCatching {
            val api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null)
            api to api.javaClass.getMethod("isShaderPackInUse")
        }.getOrNull()
    }

    private val optifineIsShaders: Method? by lazy {
        runCatching { Class.forName("net.optifine.Config").getMethod("isShaders") }.getOrNull()
    }

    private val canvasPresent: Boolean by lazy {
        classPresent("grondag.canvas.CanvasMod") || classPresent("io.vram.canvas.CanvasFabricMod")
    }

    private fun irisShaderPackActive(): Boolean = runCatching {
        val (api, isShaderPackInUse) = irisApi ?: return false
        isShaderPackInUse.invoke(api) as? Boolean == true
    }.getOrDefault(false)

    private fun optifineShaderPackActive(): Boolean = runCatching {
        optifineIsShaders?.invoke(null) as? Boolean == true
    }.getOrDefault(false)

    private fun canvasRendererActive(): Boolean = canvasPresent

    private fun classPresent(name: String): Boolean = runCatching {
        Class.forName(name, false, ShaderPackCompat::class.java.classLoader)
        true
    }.getOrDefault(false)
}
