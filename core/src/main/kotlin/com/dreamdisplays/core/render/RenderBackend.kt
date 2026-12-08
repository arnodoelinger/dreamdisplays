package com.dreamdisplays.core.render

import com.dreamdisplays.api.util.WireEnum

/**
 * Render backend the game runs on.
 */
enum class RenderBackend(override val wire: String) : WireEnum {
    OPENGL("opengl"),
    VULKAN("vulkan"),
    VULKAN_MOD("vulkanmod"),
    OTHER("other"),
    UNKNOWN("unknown"),
}
