package com.dreamdisplays.platform.client.compat.render.view

//? if >=1.21 {
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer
//?} else
/*import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer*/

/**
 * Direct calls into the `Sodium`-family terrain renderer;
 * touch only after its mod is reported present.
 */
internal object SodiumTerrain {
    //? if >=1.21 {
    val MOD_IDS: Array<String> = ["sodium"]
    //?} else
    /*val MOD_IDS: Array<String> = ["sodium", "embeddium", "rubidium"]*/

    /**
     * Whether a terrain section touching the block box is drawn this frame;
     * `null` between worlds.
     */
    fun isBoxVisible(x1: Double, y1: Double, z1: Double, x2: Double, y2: Double, z2: Double): Boolean? =
        SodiumWorldRenderer.instanceNullable()?.isBoxVisible(x1, y1, z1, x2, y2, z2)
}
