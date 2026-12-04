package com.dreamdisplays.platform.client.compat.render.view

import com.mojang.blaze3d.vertex.PoseStack

/**
 * Float overload of [PoseStack.translate]; the member takes doubles on
 * every supported version.
 */
fun PoseStack.translate(x: Float, y: Float, z: Float) = translate(x.toDouble(), y.toDouble(), z.toDouble())
