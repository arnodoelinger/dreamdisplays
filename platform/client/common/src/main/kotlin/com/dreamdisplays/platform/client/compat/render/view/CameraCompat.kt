package com.dreamdisplays.platform.client.compat.render.view

import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.world.phys.Vec3

/**
 * World-space position of [camera].
 */
internal fun cameraPosition(camera: Camera): Vec3 =
    //? if >=1.21.11 {
    camera.position()
//?} else
/*camera.getPosition()*/

/**
 * Unit-free forward direction of [camera] as a [Vec3].
 */
internal fun cameraForward(camera: Camera): Vec3 {
    //? if >=1.21.11 {
    val forward = camera.forwardVector()
    //?} else
    /*val forward = camera.getLookVector()*/
    return Vec3(forward.x().toDouble(), forward.y().toDouble(), forward.z().toDouble())
}

/**
 * Unit up direction of [camera] as a [Vec3].
 */
internal fun cameraUp(camera: Camera): Vec3 {
    //? if >=1.21.11 {
    val up = camera.upVector()
    //?} else
    /*val up = camera.getUpVector()*/
    return Vec3(up.x().toDouble(), up.y().toDouble(), up.z().toDouble())
}

/**
 * The configured field of view of [mc], in degrees.
 */
internal fun configuredFovDegrees(mc: Minecraft): Double =
    //? if >=1.19 {
    mc.options.fov().get().toDouble()
//?} else
/*mc.options.fov.toDouble()*/
