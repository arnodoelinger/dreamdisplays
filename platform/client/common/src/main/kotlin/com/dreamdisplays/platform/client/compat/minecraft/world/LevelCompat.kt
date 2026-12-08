package com.dreamdisplays.platform.client.compat.minecraft.world

import net.minecraft.client.multiplayer.ClientLevel

/**
 * Level accessors renamed between versions.
 */
object LevelCompat {
    /**
     * The dimension ID of [level], such as `minecraft:overworld`.
     */
    fun dimensionId(level: ClientLevel): String =
        //? if >=1.21.11 {
        level.dimension().identifier().toString()
        //?} else
        /*level.dimension().location().toString()*/
}
