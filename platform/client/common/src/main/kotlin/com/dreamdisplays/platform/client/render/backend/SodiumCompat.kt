package com.dreamdisplays.platform.client.render.backend

import java.lang.reflect.Method

/**
 * Asks a `Sodium`-family terrain renderer (`Sodium`, `Embeddium`) what it draws.
 */
internal object SodiumCompat {
    private val RENDERERS: List<String> = [
        "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer",
        "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer",
        "org.embeddedt.embeddium.impl.render.EmbeddiumWorldRenderer",
    ]

    private class Handles(val instance: Method, val isBoxVisible: Method)

    private val handles: Handles? by lazy { RENDERERS.firstNotNullOfOrNull(::resolve) }
    private var broken = false

    /**
     * Whether a terrain section touching the block box is drawn this frame;
     * `null` when no such renderer can answer.
     */
    fun isBoxVisible(x1: Double, y1: Double, z1: Double, x2: Double, y2: Double, z2: Double): Boolean? {
        if (broken) return null
        val h = handles ?: return null
        val renderer = runCatching { h.instance.invoke(null) }.getOrNull() ?: return null
        return try {
            h.isBoxVisible.invoke(renderer, x1, y1, z1, x2, y2, z2) as Boolean
        } catch (_: Throwable) {
            broken = true
            null
        }
    }

    private fun resolve(name: String): Handles? = runCatching {
        val type = Class.forName(name)
        val instance = runCatching { type.getMethod("instanceNullable") }.getOrNull() ?: type.getMethod("instance")
        val d = Double::class.javaPrimitiveType
        Handles(instance, type.getMethod("isBoxVisible", d, d, d, d, d, d))
    }.getOrNull()
}
