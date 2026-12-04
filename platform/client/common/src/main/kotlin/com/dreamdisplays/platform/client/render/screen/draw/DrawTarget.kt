package com.dreamdisplays.platform.client.render.screen.draw

import com.dreamdisplays.platform.client.compat.render.RenderType
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer

/**
 * Writes the vertices of one draw through the given pose into the given consumer.
 */
typealias QuadAppender = (PoseStack.Pose, VertexConsumer) -> Unit

/**
 * Where a display pass ends up: drawn right away, submitted to
 * the frame's collector, or buffered into a buffer source.
 *
 * Gets one [draw] per render type, then one [finish].
 */
interface DrawTarget {
    /**
     * Draws the vertices [append] writes with [type];
     * [append] may run later in the frame.
     */
    fun draw(type: RenderType, append: QuadAppender)

    /**
     * Ends the pass; called once after the last [draw], even when
     * the pass failed.
     */
    fun finish() {}
}
