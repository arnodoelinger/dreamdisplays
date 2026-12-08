package com.dreamdisplays.platform.client.ui.kit

import net.minecraft.client.gui.components.AbstractWidget

/**
 * The vanilla `visible` flag.
 */
var AbstractWidget.shown: Boolean
    //? if >=26.4 {
    get() = isVisible
    set(value) {
        isVisible = value
    }
    //?} else
    /*get() = visible
    set(value) {
        visible = value
    }*/
