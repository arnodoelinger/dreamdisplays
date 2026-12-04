package com.dreamdisplays.platform.client.render.backend

import com.dreamdisplays.platform.client.render.feature.ReflectiveCompat
import java.lang.reflect.Method

/**
 * Asks a `Sodium`-family terrain renderer (`Sodium`, `Embeddium`) what it draws.
 */
internal object SodiumCompat : ReflectiveCompat<SodiumCompat.Handles>("Sodium occlusion") {
    class Handles(val instance: Method, val isBoxVisible: Method)

    override fun resolve(): Handles? {
        val type = findClass(
            "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer",
            "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer",
            "org.embeddedt.embeddium.impl.render.EmbeddiumWorldRenderer",
        ) ?: return null
        val instance = runCatching { type.getMethod("instanceNullable") }.getOrNull() ?: type.getMethod("instance")
        val d = Double::class.javaPrimitiveType
        return Handles(instance, type.getMethod("isBoxVisible", d, d, d, d, d, d))
    }

    /**
     * Whether a terrain section touching the block box is drawn this frame;
     * `null` when no such renderer can answer.
     */
    fun isBoxVisible(x1: Double, y1: Double, z1: Double, x2: Double, y2: Double, z2: Double): Boolean? = call(null) { h ->
        // No renderer between worlds is normal, not a failure.
        val renderer = runCatching { h.instance.invoke(null) }.getOrNull() ?: return@call null
        h.isBoxVisible.invoke(renderer, x1, y1, z1, x2, y2, z2) as Boolean
    }
}
