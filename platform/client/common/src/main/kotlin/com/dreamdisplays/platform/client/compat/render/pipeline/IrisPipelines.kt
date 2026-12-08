package com.dreamdisplays.platform.client.compat.render.pipeline

//? if >=26.3 {
import com.dreamdisplays.platform.client.compat.render.RenderPipeline
//?}
//? if >=1.21.11 <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline
//?}
//? if >=1.21.11 {
import com.dreamdisplays.platform.client.render.backend.IrisCompat
//? if <26.4 {
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.api.v0.IrisProgram
//?}

/**
 * Lets `Iris` draw [pipeline] with its plain textured program.
 */
internal fun assignIrisTexturedProgram(pipeline: RenderPipeline) {
    //? if >=26.4 {
    IrisCompat.call(Unit) { irisAssignPipeline?.invoke(pipeline) }
    //?} else
    /*IrisCompat.call(Unit) { IrisApi.getInstance().assignPipeline(pipeline, IrisProgram.TEXTURED) }*/
}
// TODO: remove this in 1.11?
//? if >=26.4 {
private val irisAssignPipeline: ((Any) -> Unit)? by lazy {
    runCatching {
        val api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null)
        val textured = Class.forName("net.irisshaders.iris.api.v0.IrisProgram").enumConstants
            .first { (it as Enum<*>).name == "TEXTURED" }
        val assign = api.javaClass.methods.first { it.name == "assignPipeline" && it.parameterCount == 2 }
        val call: (Any) -> Unit = { pipeline -> runCatching { assign.invoke(api, pipeline, textured) } }
        call
    }.getOrNull()
}
//?}
//?}
