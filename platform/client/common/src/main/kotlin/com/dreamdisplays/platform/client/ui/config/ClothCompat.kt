package com.dreamdisplays.platform.client.ui.config

// TODO: remove in future
object ClothCompat {
    fun usable(clothVersion: String?): Boolean {
        //? if >=26.4 {
        val match = Regex("""^(\d+)\.(\d+)""").find(clothVersion.orEmpty()) ?: return false
        val (major, minor) = match.destructured
        return major.toInt() > 26 || major.toInt() == 26 && minor.toInt() >= 4
        //?} else
        /*return clothVersion != null*/
    }
}
