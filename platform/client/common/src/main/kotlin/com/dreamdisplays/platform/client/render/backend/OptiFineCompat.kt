package com.dreamdisplays.platform.client.render.backend

import net.minecraft.client.Minecraft
import com.dreamdisplays.platform.client.render.feature.AbstractRenderFeature
import java.io.File

/**
 * `OptiFine`: whether its shaders are on.
 */
internal object OptiFineCompat : AbstractRenderFeature("OptiFine") {
    private val OFF_VALUES: Set<String> = ["", "OFF", "(internal)"]
    private val file by lazy { File(Minecraft.getInstance().gameDirectory, "optionsshaders.txt") }
    private var readAt = -1L
    private var inUse = false

    override val available: Boolean get() = ModPresence.isLoaded("optifine", "optifabric")

    /** `true` when `OptiFine` has a shader pack selected. */
    val isShaderPackInUse: Boolean
        get() = guard(false) {
            val modified = file.lastModified()
            if (modified != readAt) {
                readAt = modified
                val pack = file.takeIf { it.isFile }?.readLines()?.firstNotNullOfOrNull { it.removePrefixOrNull("shaderPack=") }
                inUse = pack != null && pack.trim() !in OFF_VALUES
            }
            inUse
        }

    private fun String.removePrefixOrNull(prefix: String): String? = if (startsWith(prefix)) substring(prefix.length) else null
}
