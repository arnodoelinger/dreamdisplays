@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.audio

//? if <1.19.3 {
import com.dreamdisplays.platform.client.compat.render.view.toJoml
//?}
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.ListenerPose
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import org.joml.Vector3f

/** Reads the current game camera pose for the acoustics engine's shared listener state. */
internal object ListenerPoseTracker {
    /** @return the current camera pose, or [ListenerPose.IDENTITY] before a camera exists. */
    fun currentPose(minecraft: Minecraft): ListenerPose {
        val camera = runCatching { mainCameraOf(minecraft) }.getOrNull() ?: return ListenerPose.IDENTITY
        val pos =
            //? if >=1.21.11 {
            camera.position()
        //?} else
        /*camera.getPosition()*/
        //? if >=1.19.3 {
        val rotation = camera.rotation()
        //?} else
        /*val rotation = camera.rotation().toJoml()*/
        val forward = Vector3f(0f, 0f, -1f).rotate(rotation)
        val up = Vector3f(0f, 1f, 0f).rotate(rotation)
        return ListenerPose(
            pos.x, pos.y, pos.z,
            forward.x.toDouble(), forward.y.toDouble(), forward.z.toDouble(),
            up.x.toDouble(), up.y.toDouble(), up.z.toDouble(),
        )
    }

    private fun mainCameraOf(minecraft: Minecraft): Camera {
        //? if >=26.2 {
        return minecraft.gameRenderer.mainCamera()
        //?} else
        /*return minecraft.gameRenderer.getMainCamera()*/
    }
}
