package com.dreamdisplays.platform.client.render.backend

import com.dreamdisplays.platform.client.render.feature.AbstractRenderFeature
import net.irisshaders.iris.api.v0.IrisApi

/**
 * The `Iris` (or `Oculus`) API: whether a shader pack is on.
 */
internal object IrisCompat : AbstractRenderFeature("Iris") {
    override val available: Boolean get() = ModPresence.isLoaded("iris", "oculus")

    /** `true` when Iris has a shader pack in use. */
    val isShaderPackInUse: Boolean get() = guard(false) { Api.isShaderPackInUse() }

    /** Runs [block], which may touch Iris classes, only while Iris is present and working. */
    fun <T> call(fallback: T, block: () -> T): T = guard(fallback, block)

    // Iris classes stay unloaded until the loader reported Iris present.
    private object Api {
        fun isShaderPackInUse(): Boolean = IrisApi.getInstance().isShaderPackInUse
    }
}
