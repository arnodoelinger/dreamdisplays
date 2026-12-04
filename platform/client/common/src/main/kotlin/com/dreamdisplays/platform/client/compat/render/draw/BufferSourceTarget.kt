package com.dreamdisplays.platform.client.compat.render.draw

import com.dreamdisplays.platform.client.compat.render.RenderType
//? if <26.2 {
import com.dreamdisplays.platform.client.render.screen.draw.DrawTarget
import com.dreamdisplays.platform.client.render.screen.draw.QuadAppender
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.MultiBufferSource

/**
 * Writes into the frame's [buffers] through the top of [stack] and
 * ends the batch when the pass is done.
 */
class BufferSourceTarget(
    private val stack: PoseStack,
    private val buffers: MultiBufferSource.BufferSource,
) : DrawTarget {
    override fun draw(type: RenderType, append: QuadAppender) = append(stack.last(), buffers.getBuffer(type))

    override fun finish() = buffers.endBatch()
}
//?}
