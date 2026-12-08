@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.acoustics

import com.dreamdisplays.platform.client.compat.minecraft.client.ClientCompat
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.platform.client.compat.render.view.cameraForward
import com.dreamdisplays.platform.client.compat.render.view.cameraPosition
import com.dreamdisplays.platform.client.compat.render.view.cameraUp
import net.minecraft.client.Minecraft

/**
 * Reads the current game camera pose for the acoustics engine's shared
 * listener state.
 */
internal object CameraListener {
    /**
     * @return the current camera pose, or [ListenerPose.IDENTITY] before
     * a camera exists.
     */
    fun currentPose(minecraft: Minecraft): ListenerPose {
        val camera = runCatching { ClientCompat.mainCamera(minecraft) }.getOrNull() ?: return ListenerPose.IDENTITY
        val pos = cameraPosition(camera)
        val forward = cameraForward(camera)
        val up = cameraUp(camera)
        return ListenerPose(pos.x, pos.y, pos.z, forward.x, forward.y, forward.z, up.x, up.y, up.z)
    }
}
