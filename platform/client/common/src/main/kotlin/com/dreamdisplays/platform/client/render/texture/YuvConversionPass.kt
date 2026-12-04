package com.dreamdisplays.platform.client.render.texture

import com.dreamdisplays.platform.client.render.backend.RenderBackendCompat
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL13
import org.lwjgl.opengl.GL14
import org.lwjgl.opengl.GL20
import org.lwjgl.opengl.GL30
import org.lwjgl.opengl.GL33
import org.lwjgl.system.MemoryStack
import org.slf4j.LoggerFactory

/**
 * Converts the three I420 planes of a frame into one RGBA texture with raw GL, so shader packs
 * draw displays with their plain textured program.
 *
 * Every GL state it touches is put back.
 */
internal object YuvConversionPass {
    private val logger = LoggerFactory.getLogger(javaClass)

    private val CAPS = intArrayOf(
        GL11.GL_BLEND, GL11.GL_DEPTH_TEST, GL11.GL_SCISSOR_TEST, GL11.GL_CULL_FACE,
        GL11.GL_STENCIL_TEST, GL11.GL_POLYGON_OFFSET_FILL, GL11.GL_COLOR_LOGIC_OP,
    )

    private var program = 0
    private var vao = 0
    private var fbo = 0
    private var sampler = 0
    private var checkedTarget = 0
    private var failed = false

    private val viewport = IntArray(4)
    private val textures = IntArray(PLANES)
    private val samplers = IntArray(PLANES)
    private val caps = BooleanArray(CAPS.size)

    private const val PLANES = 3
    private const val SHADER_PATH = "/assets/dreamdisplays/shaders/convert/yuv_to_rgba"

    val isUsable: Boolean get() = !failed && RenderBackendCompat.canUseDirectOpenGl()

    /**
     * Converts the GL plane textures [y], [u], [v] of a [width] x [height] frame into [target];
     * `false` when it could not. Render thread only.
     */
    fun convert(y: Int, u: Int, v: Int, target: Int, width: Int, height: Int): Boolean {
        if (!isUsable) return false
        val prevFbo = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)
        val prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM)
        val prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING)
        val prevActive = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE)
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport)
        for (i in 0 until PLANES) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i)
            textures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
            samplers[i] = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING)
        }
        for (i in CAPS.indices) caps[i] = GL11.glIsEnabled(CAPS[i])
        MemoryStack.stackPush().use { stack ->
            val mask = stack.malloc(4)
            GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, mask)
            try {
                if (program == 0 && !setUp()) return false
                draw(y, u, v, target, width, height)
                return true
            } catch (e: Throwable) {
                failed = true
                logger.warn("GPU YUV conversion failed, falling back to RGBA frames: {}.", e.message ?: e::class.java.name)
                return false
            } finally {
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevFbo)
                GL20.glUseProgram(prevProgram)
                GL30.glBindVertexArray(prevVao)
                for (i in 0 until PLANES) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + i)
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i])
                    GL33.glBindSampler(i, samplers[i])
                }
                GL13.glActiveTexture(prevActive)
                GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3])
                for (i in CAPS.indices) if (caps[i]) GL11.glEnable(CAPS[i]) else GL11.glDisable(CAPS[i])
                GL11.glColorMask(mask[0].toInt() != 0, mask[1].toInt() != 0, mask[2].toInt() != 0, mask[3].toInt() != 0)
            }
        }
    }

    private fun draw(y: Int, u: Int, v: Int, target: Int, width: Int, height: Int) {
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo)
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, target, 0)
        if (target != checkedTarget) {
            val status = GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER)
            check(status == GL30.GL_FRAMEBUFFER_COMPLETE) { "conversion target incomplete: 0x${status.toString(16)}." }
            checkedTarget = target
        }
        GL11.glViewport(0, 0, width, height)
        for (cap in CAPS) GL11.glDisable(cap)
        GL11.glColorMask(true, true, true, true)
        GL20.glUseProgram(program)
        GL30.glBindVertexArray(vao)
        bindPlane(0, y)
        bindPlane(1, u)
        bindPlane(2, v)
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3)
        // An attachment keeps a deleted texture alive, so the target never stays attached
        GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, 0, 0)
    }

    private fun bindPlane(unit: Int, texture: Int) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture)
        GL33.glBindSampler(unit, sampler)
    }

    private fun setUp(): Boolean {
        val vs = compile(GL20.GL_VERTEX_SHADER, source("vsh"))
        val fs = compile(GL20.GL_FRAGMENT_SHADER, source("fsh"))
        val p = GL20.glCreateProgram()
        GL20.glAttachShader(p, vs)
        GL20.glAttachShader(p, fs)
        GL20.glLinkProgram(p)
        GL20.glDeleteShader(vs)
        GL20.glDeleteShader(fs)
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            val log = GL20.glGetProgramInfoLog(p)
            GL20.glDeleteProgram(p)
            error("link: $log.")
        }
        GL20.glUseProgram(p)
        GL20.glUniform1i(GL20.glGetUniformLocation(p, "PlaneY"), 0)
        GL20.glUniform1i(GL20.glGetUniformLocation(p, "PlaneU"), 1)
        GL20.glUniform1i(GL20.glGetUniformLocation(p, "PlaneV"), 2)

        sampler = GL33.glGenSamplers()
        GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR)
        GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR)
        GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_WRAP_S, GL14.GL_CLAMP_TO_EDGE)
        GL33.glSamplerParameteri(sampler, GL11.GL_TEXTURE_WRAP_T, GL14.GL_CLAMP_TO_EDGE)
        vao = GL30.glGenVertexArrays()
        fbo = GL30.glGenFramebuffers()
        program = p
        return true
    }

    private fun source(extension: String): String {
        val path = "$SHADER_PATH.$extension"
        val stream = YuvConversionPass::class.java.getResourceAsStream(path) ?: error("missing $path.")
        return stream.bufferedReader().use { it.readText() }
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GL20.glCreateShader(type)
        GL20.glShaderSource(shader, source)
        GL20.glCompileShader(shader)
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            val log = GL20.glGetShaderInfoLog(shader)
            GL20.glDeleteShader(shader)
            error("compile: $log.")
        }
        return shader
    }
}
