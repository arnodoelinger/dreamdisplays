package com.dreamdisplays.platform.client.compat.render.texture

import com.mojang.blaze3d.systems.RenderSystem

/**
 * Lower-cased description of the active render device, used to tell the GPU backend apart.
 */
internal fun backendFingerprint(): String =
    //? if >=1.21.11 {
        //? if >=26.2 {
        RenderSystem.getDevice().deviceInfo.backendName().lowercase()
    //?} else
    /*RenderSystem.getDevice().backendName.lowercase()*/
    //?} else
    /*RenderSystem.getBackendDescription().lowercase()*/
