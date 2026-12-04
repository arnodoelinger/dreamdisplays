package com.dreamdisplays.platform.client.render.backend

import com.dreamdisplays.core.render.RenderBackend
import com.dreamdisplays.core.render.TextureUploadPath
import com.dreamdisplays.platform.client.compat.render.texture.backendFingerprint

/**
 * Probes for renderer backends that replace or virtualize `OpenGL`.
 *
 * The device never changes while the game runs, so its fingerprint is read once.
 */
internal object RenderBackendCompat {
    @Suppress("MemberVisibilityCanBePrivate")
    val isVulkanModLoaded: Boolean by lazy {
        isFabricModLoaded("vulkanmod") || isNeoForgeModLoaded("vulkanmod")
    }

    @Volatile
    private var fingerprint: String? = null

    /** `true` when raw `OpenGL` calls are safe: a real GL backend and no `Vulkan` replacement. */
    fun canUseDirectOpenGl(): Boolean = isOpenGlBackend() && !isVulkanModLoaded

    /** Best-effort typed active render backend. */
    fun backend(): RenderBackend = runCatching {
        val device = fingerprint()
        when {
            isVulkanModLoaded -> RenderBackend.VULKAN_MOD
            "vulkan" in device -> RenderBackend.VULKAN
            isOpenGl(device) -> RenderBackend.OPENGL
            else -> RenderBackend.OTHER
        }
    }.getOrDefault(RenderBackend.UNKNOWN)

    /** Texture-upload path taken for this backend: direct PBO or the command encoder. */
    fun textureUploadPath(): TextureUploadPath =
        if (canUseDirectOpenGl()) TextureUploadPath.DIRECT_OPENGL_PBO else TextureUploadPath.COMMAND_ENCODER

    /** `true` when the active render device is a real `OpenGL` backend. */
    @Suppress("MemberVisibilityCanBePrivate")
    fun isOpenGlBackend(): Boolean = isOpenGl(fingerprint())

    private fun fingerprint(): String = fingerprint ?: backendFingerprint().also { fingerprint = it }

    private fun isOpenGl(value: String): Boolean =
        "opengl" in value || "lwjgl" in value || value.substringAfterLast('.').startsWith("gl")

    @Suppress("SameParameterValue")
    private fun isFabricModLoaded(id: String): Boolean = runCatching {
        val loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader")
        val loader = loaderClass.getMethod("getInstance").invoke(null)
        loaderClass.getMethod("isModLoaded", String::class.java).invoke(loader, id) as Boolean
    }.getOrDefault(false)

    @Suppress("SameParameterValue")
    private fun isNeoForgeModLoaded(id: String): Boolean = runCatching {
        val modListClass = Class.forName("net.neoforged.fml.ModList")
        val modList = modListClass.getMethod("get").invoke(null)
        modListClass.getMethod("isLoaded", String::class.java).invoke(modList, id) as Boolean
    }.getOrDefault(false)
}
