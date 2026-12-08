package com.dreamdisplays.platform.client.render.screen

import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.compat.render.draw.putVertex
import com.dreamdisplays.platform.client.render.screen.draw.DrawTarget
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer

/**
 * Collects the quads of one pass grouped by render type, so every type costs
 * one draw no matter how many screens and layers use it.
 *
 * Types flush in order of first use; nothing is allocated per frame.
 */
internal class QuadBatch {
    private val runs = ArrayList<Run>()
    private var used = 0
    private var last: Run? = null

    // Submit-based targets read a flushed run later in the frame, so each run rotates through
    // GENERATIONS buffers: a flushed one stays untouched until that run has been flushed twice more
    // (the main pass and the shader-pack replay pass of the next frame).
    private class Run(var type: RenderType) {
        val buffers = Array(GENERATIONS) { FloatArray(STRIDE * 64) }
        val snapshots = Array(GENERATIONS) { Snapshot() }
        var generation = 0
        var size = 0
    }

    private class Snapshot : (PoseStack.Pose, VertexConsumer) -> Unit {
        var data = FloatArray(0)
        var count = 0

        override fun invoke(pose: PoseStack.Pose, builder: VertexConsumer) {
            val d = data
            var j = 0
            while (j < count) {
                val rgb = d[j + 5].toRawBits()
                putVertex(
                    pose, builder, d[j], d[j + 1], d[j + 2],
                    (rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF,
                    d[j + 3], d[j + 4],
                )
                j += STRIDE
            }
        }
    }

    /**
     * Appends one vertex: camera-relative position, texture coordinates
     * and an opaque `0xRRGGBB` color.
     */
    fun vertex(type: RenderType, x: Float, y: Float, z: Float, u: Float, v: Float, rgb: Int) {
        val run = run(type)
        var d = run.buffers[run.generation]
        val i = run.size
        if (i + STRIDE > d.size) {
            d = d.copyOf(d.size * 2)
            run.buffers[run.generation] = d
        }
        d[i] = x
        d[i + 1] = y
        d[i + 2] = z
        d[i + 3] = u
        d[i + 4] = v
        d[i + 5] = Float.fromBits(rgb)
        run.size = i + STRIDE
    }

    /**
     * Hands every non-empty run to [target] and empties the batch.
     */
    fun flush(target: DrawTarget) {
        for (i in 0 until used) {
            val run = runs[i]
            if (run.size == 0) continue
            val snapshot = run.snapshots[run.generation]
            snapshot.data = run.buffers[run.generation]
            snapshot.count = run.size
            run.generation = (run.generation + 1) % GENERATIONS
            run.size = 0
            target.draw(run.type, snapshot)
        }
        used = 0
        last = null
    }

    private fun run(type: RenderType): Run {
        last?.let { if (it.type === type) return it }
        for (i in 0 until used) {
            val run = runs[i]
            if (run.type === type) return run.also { last = it }
        }
        val run = if (used < runs.size) runs[used].also { it.type = type } else Run(type).also { runs += it }
        used++
        last = run
        return run
    }

    private companion object {
        const val STRIDE = 6
        const val GENERATIONS = 3
    }
}
