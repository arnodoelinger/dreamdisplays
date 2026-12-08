package com.dreamdisplays.core.render

import com.dreamdisplays.api.util.WireEnum

/**
 * Texture-upload path selected for the active render backend.
 */
enum class TextureUploadPath(override val wire: String) : WireEnum {
    DIRECT_OPENGL_PBO("direct_opengl_pbo"),
    COMMAND_ENCODER("command_encoder"),
    UNKNOWN("unknown"),
}
