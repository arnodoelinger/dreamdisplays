package com.dreamdisplays.platform.client.render.screen.draw

import com.dreamdisplays.platform.client.compat.render.draw.ImmediateDraw
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.mojang.blaze3d.vertex.PoseStack

/**
 * Draws outside any collector, through [ImmediateDraw].
 *
 * Used by loaders without a submit hook and by the shader-pack replay pass.
 */
internal class ImmediateTarget : DrawTarget {
    lateinit var pose: PoseStack.Pose

    override fun draw(type: RenderType, append: QuadAppender) = ImmediateDraw.draw(pose, type, append)

    override fun finish() = ImmediateDraw.finish()
}
