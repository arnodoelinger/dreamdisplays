package com.dreamdisplays.platform.client.render.screen

import com.dreamdisplays.platform.client.compat.render.view.cameraPosition
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.display.placement.MovedDisplays
import com.dreamdisplays.platform.client.render.backend.ShaderPackCompat
import com.dreamdisplays.platform.client.render.screen.draw.DrawTarget
import com.dreamdisplays.platform.client.render.screen.draw.ImmediateTarget
import com.dreamdisplays.platform.client.render.screen.layer.LayerCanvas
import com.dreamdisplays.platform.client.render.screen.layer.PictureLayer
import com.dreamdisplays.platform.client.render.screen.layer.PlaceholderLayer
import com.dreamdisplays.platform.client.render.screen.layer.ScreenLayer
import com.dreamdisplays.platform.client.render.screen.layer.SubtitleLayer
import com.dreamdisplays.platform.client.render.screen.surface.DisplaySurface
import com.dreamdisplays.platform.client.render.screen.visibility.FrustumTest
import com.dreamdisplays.platform.client.render.screen.visibility.OcclusionTest
import com.dreamdisplays.platform.client.render.screen.visibility.VisibilityTest
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Camera

/**
 * Renders every display in the world, relative to the camera,
 * with one draw per render type.
 */
object ScreenRenderer {
    private val layers: List<ScreenLayer> = [PictureLayer, PlaceholderLayer, SubtitleLayer]
    private val visibility: List<VisibilityTest> = [FrustumTest, OcclusionTest]
    private val batch = QuadBatch()
    private val placement = ScreenPlacement()
    private val canvas = LayerCanvas(batch, placement)
    private val immediate = ImmediateTarget()
    private val sphere = DoubleArray(4)

    private const val SURFACE_CLEARANCE = 0.008f
    private const val SHADER_SURFACE_CLEARANCE = 0.016f
    private const val REPLAY_LIFT = 0.01f

    /**
     * Draws all displays right away through [stack].
     */
    fun render(stack: PoseStack, camera: Camera, pass: DisplayPass = DisplayPass.MAIN) {
        immediate.pose = stack.last()
        render(camera, immediate, pass)
    }

    /**
     * Draws all displays into [target], one draw per render type.
     */
    fun render(camera: Camera, target: DrawTarget, pass: DisplayPass = DisplayPass.MAIN) {
        try {
            collect(camera, pass)
            batch.flush(target)
        } finally {
            target.finish()
        }
    }

    private fun collect(camera: Camera, pass: DisplayPass) {
        val replay = pass == DisplayPass.REPLAY
        val cameraPos = cameraPosition(camera)
        val partialTick = MovedDisplays.partialTick()
        val clearance = (if (ShaderPackCompat.isShaderPackActive) SHADER_SURFACE_CLEARANCE else SURFACE_CLEARANCE) +
            (if (replay) REPLAY_LIFT else 0f)
        for (i in visibility.indices) visibility[i].begin(camera, cameraPos)
        for (screen in LiveDisplays.current.getScreens()) {
            if (screen.isDormant || !screen.powered || !screen.hasTexture) continue
            val transform = MovedDisplays.screenTransform(screen, partialTick)
            if (transform == null) screen.box.boundingSphere(sphere) else screen.box.boundingSphere(sphere, transform)
            if (!visible(screen, transform != null)) {
                if (!replay) screen.fitTextureWhileHidden()
                continue
            }
            if (!replay) screen.fitTexture()
            val surface = DisplaySurface.of(screen)
            if (surface.quads.isEmpty()) continue
            placement.set(screen, transform, cameraPos)
            canvas.set(surface, clearance)
            for (i in layers.indices) layers[i].draw(screen, canvas)
        }
    }

    private fun visible(screen: DisplayScreen, transformed: Boolean): Boolean {
        for (i in visibility.indices) if (!visibility[i].isVisible(screen, sphere, transformed)) return false
        return true
    }
}
