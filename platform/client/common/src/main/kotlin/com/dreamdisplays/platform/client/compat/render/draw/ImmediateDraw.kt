package com.dreamdisplays.platform.client.compat.render.draw

import com.dreamdisplays.platform.client.compat.render.RenderType
//? if >=26.2 {
import net.minecraft.client.renderer.StagedVertexBuffer
//?} else
/*import com.mojang.blaze3d.vertex.Tesselator*/
//? if <1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
//?}
import com.dreamdisplays.platform.client.render.screen.draw.QuadAppender
import com.mojang.blaze3d.vertex.PoseStack

/**
 * Draws outside any submit collector. 26.2+ stages every draw
 * of a pass in one vertex buffer and uploads it once in [finish];
 * older versions draw each call through the tesselator right away.
 */
internal object ImmediateDraw {
    //? if >=26.3 {
    // False on 26.3, which draws staged geometry only inside a render pass the caller opens
    const val available = false
    //?} else
    /*const val available = true*/

    //? if >=26.2 {
    private var staged: StagedVertexBuffer? = null
    private val types = ArrayList<RenderType>()
    private val draws = ArrayList<StagedVertexBuffer.Draw>()
    //?}

    /**
     * Draws the vertices from [append] with [type] through [pose].
     */
    fun draw(pose: PoseStack.Pose, type: RenderType, append: QuadAppender) {
        //? if >=26.2 {
        if (!available) return
        val buffer = staged ?: StagedVertexBuffer({ "dream-displays-immediate" }, 16_384).also { staged = it }
        val draw = buffer.appendDraw(type.format(), type.primitiveTopology())
        types += type
        draws += draw
        append(pose, buffer.getVertexBuilder(draw))
        //?} else
        /*
        //? if <1.21.11 {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f)
        //?}
        //? if >=1.21.1 {
        val builder = Tesselator.getInstance().begin(type.mode(), type.format())
        append(pose, builder)
        type.draw(builder.buildOrThrow())
        //?}
        //? if <1.21.1 {
        val builder = Tesselator.getInstance().builder
        builder.begin(type.mode(), type.format())
        append(pose, builder)
        //? if >=1.20 {
        type.end(builder, RenderSystem.getVertexSorting())
        //?}
        //? if <1.20 {
        type.end(builder, 0, 0, 0)
        //?}
        //?}
        */
    }

    /**
     * Uploads and draws everything staged since the last call.
     */
    fun finish() {
        //? if >=26.2 {
        val buffer = staged ?: return
        if (draws.isEmpty()) return
        try {
            buffer.upload()
            for (i in draws.indices) {
                val info = buffer.getExecuteInfo(draws[i]) ?: continue
                drawStaged(types[i], info)
            }
        } finally {
            types.clear()
            draws.clear()
            runCatching { buffer.endFrame() }.onFailure {
                runCatching { buffer.close() }
                staged = null
            }
        }
        //?}
    }

    //? if >=26.2 {
    private fun drawStaged(type: RenderType, info: StagedVertexBuffer.ExecuteInfo) {
        //? if <26.3 {
        type.prepare().drawFromBuffer(info)
        //?}
    }
    //?}
}
