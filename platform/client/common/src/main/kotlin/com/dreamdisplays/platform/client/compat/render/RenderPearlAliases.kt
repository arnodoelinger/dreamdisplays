//? if >=26.3 {
package com.dreamdisplays.platform.client.compat.render

internal typealias BlendFunction = com.mojang.renderpearl.api.pipeline.BlendFunction
//? if >=26.4 {
internal typealias RenderPipeline = com.mojang.blaze3d.pipeline.RenderPipeline
//?} else
/*internal typealias RenderPipeline = com.mojang.renderpearl.api.pipeline.RenderPipeline*/
internal typealias UniformType = com.mojang.renderpearl.api.pipeline.UniformType
internal typealias AddressMode = com.mojang.renderpearl.api.textures.AddressMode
internal typealias FilterMode = com.mojang.renderpearl.api.textures.FilterMode
internal typealias GpuSampler = com.mojang.renderpearl.api.textures.GpuSampler
internal typealias GpuTexture = com.mojang.renderpearl.api.textures.GpuTexture
//? if >=26.4 {
internal typealias VertexFormat = com.mojang.blaze3d.vertex.VertexFormat
//?} else
/*internal typealias VertexFormat = com.mojang.renderpearl.api.vertex.VertexFormat*/
internal typealias GlTexture = com.mojang.renderpearl.backend.opengl.GlTexture
internal typealias GlStateManager = com.mojang.renderpearl.backend.opengl.GlStateManager
//?}
