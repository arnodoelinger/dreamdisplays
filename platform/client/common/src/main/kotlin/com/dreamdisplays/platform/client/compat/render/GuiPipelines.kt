//? if >=26.4 {
package com.dreamdisplays.platform.client.compat.render

import net.minecraft.client.gui.GuiPipeline

/**
 * The GUI pipelines the UI draws with; from 26.4 GUI draws take a [GuiPipeline] instead of
 * a raw render pipeline.
 */
internal object RenderPipelines {
    val GUI_TEXTURED: GuiPipeline = GuiPipeline.TEXTURED
}
//?}
