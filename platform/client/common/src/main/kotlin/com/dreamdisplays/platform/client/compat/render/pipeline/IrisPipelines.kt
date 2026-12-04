package com.dreamdisplays.platform.client.compat.render.pipeline

//? if >=26.3 {
import com.dreamdisplays.platform.client.compat.render.RenderPipeline
//?}
//? if >=1.21.11 <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline
//?}
//? if >=1.21.11 {
//? if <26.4 {
import com.dreamdisplays.platform.client.render.backend.IrisCompat
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.api.v0.IrisProgram
//?}

/**
 * Lets `Iris` draw [pipeline] with its plain textured program.
 */
internal fun assignIrisTexturedProgram(pipeline: RenderPipeline) {
    //? if >=26.4 {
    // TODO: PLEASE CHECK ME BEFORE 1.10.12!!!!!!!!!!!!!!!
    //?} else
    /*IrisCompat.call(Unit) { IrisApi.getInstance().assignPipeline(pipeline, IrisProgram.TEXTURED) }*/
}
//?}
