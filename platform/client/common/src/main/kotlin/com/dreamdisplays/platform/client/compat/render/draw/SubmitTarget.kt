package com.dreamdisplays.platform.client.compat.render.draw

import com.dreamdisplays.platform.client.compat.render.RenderType
//? if >=26.2 {
import com.dreamdisplays.platform.client.render.screen.draw.DrawTarget
import com.dreamdisplays.platform.client.render.screen.draw.QuadAppender
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.SubmitNodeCollector

/**
 * Hands every draw to the frame's [collector] as custom geometry under [stack]; the vertices are
 * written when the collector executes, later in the frame.
 */
class SubmitTarget(
    private val stack: PoseStack,
    private val collector: SubmitNodeCollector,
) : DrawTarget {
    override fun draw(type: RenderType, append: QuadAppender) {
        collector.submitCustomGeometry(stack, type, SubmitNodeCollector.CustomGeometryRenderer { pose, consumer -> append(pose, consumer) })
    }
}
//?}
