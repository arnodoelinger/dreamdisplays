package com.dreamdisplays.platform.client.render.unshaded

import com.dreamdisplays.platform.client.compat.render.draw.ImmediateDraw
import com.dreamdisplays.platform.client.compat.render.view.captureModelView
import com.dreamdisplays.platform.client.compat.render.view.runWithModelView
import com.dreamdisplays.platform.client.managers.ClientStateManager
import com.dreamdisplays.platform.client.render.backend.ShaderPackCompat
import com.dreamdisplays.platform.client.render.screen.DisplayPass
import com.dreamdisplays.platform.client.render.screen.ScreenRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import org.joml.Matrix4f

/**
 * Repeats the display draw once the level pass — and with it a shader pack's whole composite chain —
 * is over, so the video itself is never graded by the pack.
 *
 * Displays are always drawn inside the level pass as well, right before translucent terrain. That is
 * what keeps them behind blocks and underneath water and glass. This pass only paints the untouched
 * picture back over the part of the quad that nothing translucent covers, so it is pointless without
 * a shader pack, there the level-pass draw already runs our own program and is skipped.
 */
object UnshadedDisplayPass {
    @Volatile
    private var tailHookAlive = false
    private var pendingCamera: Camera? = null
    private val pendingView = Matrix4f()
    private var pending = false
    private val enabled: Boolean
        get() = runCatching { ClientStateManager.config.unshadedDisplays }.getOrDefault(true)

    val active: Boolean get() = ImmediateDraw.available && tailHookAlive && enabled && ShaderPackCompat.isShaderPackActive

    /**
     * Captures the model-view of the level pass so [drawPending] can replay it
     * after the composite.
     */
    fun capture(stack: PoseStack, camera: Camera) {
        if (!active) {
            pending = false
            return
        }
        pendingCamera = camera
        pending = captureModelView(stack, pendingView)
    }

    /**
     * Draws the captured displays again over the composited frame, if [capture] stored
     * a pass this frame.
     */
    fun drawPending() {
        tailHookAlive = true
        if (!pending) return
        pending = false
        val camera = pendingCamera ?: return
        if (Minecraft.getInstance().level == null) return

        runWithModelView(pendingView) {
            ScreenRenderer.render(PoseStack(), camera, DisplayPass.REPLAY)
        }
    }
}
