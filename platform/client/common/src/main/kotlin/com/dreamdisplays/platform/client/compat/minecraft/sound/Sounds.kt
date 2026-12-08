package com.dreamdisplays.platform.client.compat.minecraft.sound

import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents

/**
 * The vanilla button click.
 */
fun buttonClickSound(): SoundEvent =
    //? if >=1.19.3 {
    SoundEvents.UI_BUTTON_CLICK.value()
    //?} else
    /*SoundEvents.UI_BUTTON_CLICK*/

/**
 * A UI click sound instance at [pitch].
 */
fun buttonClickUiSound(pitch: Float): SimpleSoundInstance =
    //? if >=26.4 {
    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch, 0.25f)
    //?} else
    /*SimpleSoundInstance.forUI(buttonClickSound(), pitch)*/
