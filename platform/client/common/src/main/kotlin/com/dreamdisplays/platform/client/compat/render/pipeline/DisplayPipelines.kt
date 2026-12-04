package com.dreamdisplays.platform.client.compat.render.pipeline

import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.compat.render.Identifier
//? if >=26.3 {
import com.dreamdisplays.platform.client.compat.render.BlendFunction
import com.dreamdisplays.platform.client.compat.render.RenderPipeline
import com.dreamdisplays.platform.client.compat.render.UniformType
import com.dreamdisplays.platform.client.compat.render.AddressMode
import com.dreamdisplays.platform.client.compat.render.FilterMode
import com.dreamdisplays.platform.client.compat.render.GpuSampler
import com.dreamdisplays.platform.client.compat.render.GpuTexture
import com.dreamdisplays.platform.client.compat.render.VertexFormat
//?}
import com.dreamdisplays.platform.client.Initializer
import com.dreamdisplays.platform.client.utils.identifier
import net.minecraft.client.renderer.texture.AbstractTexture
//? if >=1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.renderer.rendertype.RenderSetup
import java.util.OptionalDouble
//? if >=26.3 {
import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.pipeline.BindGroupLayout
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.renderpearl.api.pipeline.CompareOp
import com.mojang.renderpearl.api.pipeline.DepthStencilState
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import net.minecraft.client.renderer.BindGroupLayouts
//?} else
/*import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.blaze3d.textures.FilterMode
import com.mojang.blaze3d.textures.GpuSampler
import com.mojang.blaze3d.textures.GpuTexture
//? if >=26 {
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.platform.CompareOp
//?}
//? if <26 {
import com.mojang.blaze3d.platform.DepthTestFunction
//?}
//? if >=26.2 {
import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.pipeline.BindGroupLayout
import net.minecraft.client.renderer.BindGroupLayouts
//?}
//? if <26.2 {
import com.mojang.blaze3d.shaders.UniformType
import com.mojang.blaze3d.textures.TextureFormat
import com.mojang.blaze3d.vertex.VertexFormat
//?}
*/
//?} else
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.GameRenderer
import net.minecraft.client.renderer.RenderStateShard*/

/**
 * The display pipelines per Minecraft version.
 */
internal object DisplayPipelines {
    //? if >=1.21.11 {
    const val yuvAvailable = true
    //?} else
    /*const val yuvAvailable = false*/

    //? if >=1.21.11 {
    private const val SAMPLER_Y = "Sampler0"
    private const val SAMPLER_U = "Sampler1"
    private const val SAMPLER_V = "Sampler3"
    private const val DEPTH_BIAS = 3.0f

    //? if >=26.3 {
    private const val SHADER_SUFFIX = "_rp"
    //?} else
    /*private const val SHADER_SUFFIX = ""*/

    private val unlitPipeline: RenderPipeline by lazy {
        pipeline("display_unlit_textured", "display_fog", [SAMPLER_Y]).also(::assignIrisTexturedProgram)
    }

    private val yuvPipeline: RenderPipeline by lazy {
        pipeline("display_yuv", "display_yuv", [SAMPLER_Y, SAMPLER_U, SAMPLER_V])
    }

    /** An unlit render type named [name] sampling texture [id]. */
    fun unlit(name: String, id: Identifier): RenderType =
        RenderType.create(name, RenderSetup.builder(unlitPipeline).withTexture(SAMPLER_Y, id).createRenderSetup())

    /** The render type drawing a display from its [y], [u] and [v] plane textures. */
    fun yuv(y: Identifier, u: Identifier, v: Identifier): RenderType = RenderType.create(
        "dream-displays-yuv",
        RenderSetup.builder(yuvPipeline)
            .withTexture(SAMPLER_Y, y) { planeSampler }
            .withTexture(SAMPLER_U, u) { planeSampler }
            .withTexture(SAMPLER_V, v) { planeSampler }
            .createRenderSetup(),
    )

    private fun pipeline(name: String, fragment: String, samplers: List<String>): RenderPipeline {
        val builder = RenderPipeline.builder()
            .withLocation(identifier(Initializer.MOD_ID, "pipeline/$name"))
            .withVertexShader(identifier(Initializer.MOD_ID, "core/display_fog$SHADER_SUFFIX"))
            .withFragmentShader(identifier(Initializer.MOD_ID, "core/$fragment$SHADER_SUFFIX"))
            .withCull(false)
        //? if >=26 {
        // Pull the quad toward the camera; with reversed-Z (26.x default) "toward" is a positive bias.
        val depth = DepthStencilState.DEFAULT
        val bias = if (depth.depthTest() == CompareOp.GREATER_THAN_OR_EQUAL) DEPTH_BIAS else -DEPTH_BIAS
        builder
            .withDepthStencilState(DepthStencilState(depth.depthTest(), depth.writeDepth(), bias, bias))
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        //?} else
        /*builder
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(true)
            .withBlend(BlendFunction.TRANSLUCENT)*/
        //? if >=26.2 {
        builder
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(if (samplers.size == 1) BindGroupLayouts.SAMPLER0 else samplerLayout(samplers))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
        //?} else
        /*builder
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
        samplers.forEach { builder.withSampler(it) }*/
        return builder.build()
    }

    /** Lets Iris draw the unlit pipeline with its plain textured program instead of guessing one. */
    private fun assignIrisTexturedProgram(pipeline: RenderPipeline) {
        runCatching {
            val apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi")
            val programClass = Class.forName("net.irisshaders.iris.api.v0.IrisProgram")
            val textured = programClass.enumConstants.first { (it as Enum<*>).name == "TEXTURED" }
            apiClass.getMethod("assignPipeline", RenderPipeline::class.java, programClass)
                .invoke(apiClass.getMethod("getInstance").invoke(null), pipeline, textured)
        }
    }

    private val planeSampler: GpuSampler by lazy {
        RenderSystem.getDevice().createSampler(
            AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, 1, OptionalDouble.empty(),
        )
    }

    /** One single-channel plane texture of a [width] x [height] I420 frame. */
    fun planeTexture(label: String, width: Int, height: Int): AbstractTexture = gpuTexture(label, width, height, rgba = false)

    /** An RGBA texture of [width] x [height] that a GPU pass can render into. */
    fun targetTexture(label: String, width: Int, height: Int): AbstractTexture = gpuTexture(label, width, height, rgba = true)

    private fun gpuTexture(label: String, width: Int, height: Int, rgba: Boolean): AbstractTexture = object : AbstractTexture() {
        init {
            val device = RenderSystem.getDevice()
            //? if >=26.2 {
            val format = if (rgba) GpuFormat.RGBA8_UNORM else GpuFormat.R8_UNORM
            //?} else
            /*val format = if (rgba) TextureFormat.RGBA8 else TextureFormat.RED8*/
            val usage = GpuTexture.USAGE_TEXTURE_BINDING or GpuTexture.USAGE_COPY_DST or
                (if (rgba) GpuTexture.USAGE_RENDER_ATTACHMENT else 0)
            texture = device.createTexture(label, usage, format, width, height, 1, 1)
            textureView = device.createTextureView(texture!!)
            sampler = planeSampler
        }
    }
    //? if >=26.2 {

    private fun samplerLayout(samplers: List<String>): BindGroupLayout = BindGroupLayout.builder().apply {
        //? if >=26.3 {
        samplers.forEach { withUniform(it, UniformType.COMBINED_IMAGE_SAMPLER) }
        //?} else
        /*samplers.forEach { withSampler(it) }*/
    }.build()
    //?}
    //?} else
    /*fun unlit(name: String, id: Identifier): RenderType {
        val state = LegacyShards.texturedState(id)
        val create = RenderType::class.java.declaredMethods.first { m ->
            m.parameterCount == 7 && m.parameterTypes.let { p ->
                p[0] == String::class.java && p[1] == VertexFormat::class.java && p[2] == VertexFormat.Mode::class.java &&
                    p[3] == Int::class.javaPrimitiveType && p[4] == Boolean::class.javaPrimitiveType &&
                    p[5] == Boolean::class.javaPrimitiveType && p[6].isAssignableFrom(state.javaClass)
            }
        }
        return create.apply { isAccessible = true }.invoke(
            null, name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false, state,
        ) as RenderType
    }

    fun yuv(y: Identifier, u: Identifier, v: Identifier): RenderType = error("GPU YUV needs Minecraft 1.21.11 or newer.")

    fun planeTexture(label: String, width: Int, height: Int): AbstractTexture = error("GPU YUV needs Minecraft 1.21.11 or newer.")

    fun targetTexture(label: String, width: Int, height: Int): AbstractTexture = error("GPU YUV needs Minecraft 1.21.11 or newer.")

    private object LegacyShards : RenderType(
        "dreamdisplays_legacy_shards", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
        256, false, false, {}, {},
    ) {
        fun texturedState(id: Identifier): Any = CompositeState.builder()
            .setShaderState(ShaderStateShard { GameRenderer.getPositionTexColorShader() })
            .setTextureState(TextureStateShard(id, false, false))
            .setTransparencyState(NO_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setLayeringState(POLYGON_OFFSET_LAYERING)
            .createCompositeState(false)
    }*/
}
