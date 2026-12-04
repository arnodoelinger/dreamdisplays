package com.dreamdisplays.platform.client.compat.render.draw

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer

/**
 * Appends one fully opaque, textured and colored vertex at ([x], [y], [z]) through [pose].
 */
internal fun putVertex(
    pose: PoseStack.Pose,
    builder: VertexConsumer,
    x: Float,
    y: Float,
    z: Float,
    r: Int,
    g: Int,
    b: Int,
    u: Float,
    v: Float,
) {
    //? if >=1.21.1 {
    builder.addVertex(pose, x, y, z).setUv(u, v).setColor(r, g, b, 255)
    //?} else
    /*builder.vertex(pose.pose(), x, y, z).uv(u, v).color(r, g, b, 255).endVertex()*/
}
