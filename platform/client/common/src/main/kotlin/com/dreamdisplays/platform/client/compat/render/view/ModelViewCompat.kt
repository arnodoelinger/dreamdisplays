package com.dreamdisplays.platform.client.compat.render.view

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import org.joml.Matrix4f

/**
 * Stores the game's model-view matrix multiplied by [stack] into [into].
 *
 * @return `false` when the running version cannot capture the matrix.
 */
internal fun captureModelView(stack: PoseStack, into: Matrix4f): Boolean {
    //? if >=1.20.5 {
    into.set(RenderSystem.getModelViewStack()).mul(stack.last().pose())
    return true
    //?} else
    /*
    //? if >=1.19.3 {
    into.set(RenderSystem.getModelViewStack().last().pose()).mul(stack.last().pose())
    return true
    //?}
    //? if <1.19.3 {
    return false
    //?}
    */
}

/**
 * Runs [body] with [view] installed as the model-view matrix,
 * restoring the previous one afterward.
 */
internal fun runWithModelView(view: Matrix4f, body: () -> Unit) {
    val modelView = RenderSystem.getModelViewStack()
    //? if >=1.20.5 {
    modelView.pushMatrix()
    modelView.set(view)
    //?} else
    /*modelView.pushPose()
    //? if >=1.19.3 {
    modelView.last().pose().set(view)
    //?}
    */
    //? if >=1.21.11 {
    //?} else
    /*RenderSystem.applyModelViewMatrix()*/
    try {
        body()
    } finally {
        //? if >=1.20.5 {
        modelView.popMatrix()
        //?} else
        /*modelView.popPose()*/
        //? if >=1.21.11 {
        //?} else
        /*RenderSystem.applyModelViewMatrix()*/
    }
}
