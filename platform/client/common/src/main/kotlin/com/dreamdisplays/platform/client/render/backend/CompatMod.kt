package com.dreamdisplays.platform.client.render.backend

/**
 * Other mods we adapt to, by the IDs their loaders know them under.
 */
enum class CompatMod(vararg val ids: String) {
    //? if >=1.21 {
    SODIUM("sodium"),
    //?} else
    /*SODIUM("sodium", "embeddium", "rubidium"),*/
    IRIS("iris", "oculus"),
    OPTIFINE("optifine", "optifabric"),
    CANVAS("canvas"),
    VULKAN_MOD("vulkanmod");

    /** `true` when any of [ids] is installed. */
    val isLoaded: Boolean get() = ModPresence.isLoaded(*ids)
}
