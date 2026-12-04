package com.dreamdisplays.platform.client.render.backend

import com.dreamdisplays.platform.client.compat.render.view.SodiumTerrain
import com.dreamdisplays.platform.client.render.feature.AbstractRenderFeature

/**
 * Asks a `Sodium`-family terrain renderer (`Sodium`, `Embeddium`, `Rubidium`) what it draws.
 */
internal object SodiumCompat : AbstractRenderFeature("Sodium occlusion") {
    override val available: Boolean get() = ModPresence.isLoaded(*SodiumTerrain.MOD_IDS)

    /**
     * Whether a terrain section touching the block box is drawn this frame;
     * `null` when no such renderer can answer.
     */
    fun isBoxVisible(x1: Double, y1: Double, z1: Double, x2: Double, y2: Double, z2: Double): Boolean? =
        guard(null) { SodiumTerrain.isBoxVisible(x1, y1, z1, x2, y2, z2) }
}
