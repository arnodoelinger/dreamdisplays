package com.dreamdisplays.core.render

import com.dreamdisplays.api.util.WireEnum

/**
 * Shader-pack integration currently controlling the world render pass.
 */
enum class ShaderBackend(override val wire: String) : WireEnum {
    NONE("none"),
    IRIS("iris"),
    OPTIFINE("optifine"),
    CANVAS("canvas"),
    UNKNOWN("unknown"),
}
