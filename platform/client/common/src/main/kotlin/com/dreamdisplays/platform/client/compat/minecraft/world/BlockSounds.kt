package com.dreamdisplays.platform.client.compat.minecraft.world

import net.minecraft.world.level.block.state.BlockState
//? if >=26.4 {
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.block.sounds.BlockSoundSet
//?}

/**
 * A block's sound set: a registry key from 26.4, a `SoundType` before.
 */
//? if >=26.4 {
typealias BlockSound = ResourceKey<BlockSoundSet>
//?} else
/*typealias BlockSound = net.minecraft.world.level.block.SoundType*/

/**
 * The vanilla sound set constants.
 */
//? if >=26.4 {
typealias BlockSounds = net.minecraft.world.level.block.sounds.BlockSoundSets
//?} else
/*typealias BlockSounds = net.minecraft.world.level.block.SoundType*/

/**
 * Sound-set lookups that differ between versions.
 */
object BlockSoundCompat {
    val AMETHYST: BlockSound =
        //? if >=26.4 {
        BlockSounds.AMETHYST_BLOCK
        //?} else
        /*BlockSounds.AMETHYST*/

    @Suppress("DEPRECATION")
    fun soundOf(state: BlockState): BlockSound? =
        //? if >=26.4 {
        state.getSounds().orElse(null)
        //?} else
        /*runCatching { state.soundType }.getOrNull() // TODO: replace soundType in future*/
}
