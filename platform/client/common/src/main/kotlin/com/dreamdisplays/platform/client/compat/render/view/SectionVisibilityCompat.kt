package com.dreamdisplays.platform.client.compat.render.view

import net.minecraft.client.Minecraft
//? if <1.21.11 {
import net.minecraft.core.SectionPos
//?}

/**
 * Passes the key of every terrain section vanilla draws this frame to [action];
 * `false` when the renderer does not tell.
 */
internal inline fun forEachVisibleSection(action: (Long) -> Unit): Boolean {
    val renderer = Minecraft.getInstance().levelRenderer
    //? if >=26.2 {
    val sections = renderer.visibleSections()
    //?}
    //? if >=1.21.11 <26.2 {
    val sections = renderer.getVisibleSections()
    //?}
    //? if >=1.20.2 <1.21.11 {
    val sections = renderer.visibleSections
    //?}
    //? if <1.20.2 {
    val sections = renderer.renderChunksInFrustum
    //?}
    if (sections.isEmpty()) return false
    for (i in 0 until sections.size) {
        //? if >=1.21.11 {
        action(sections[i].sectionNode)
        //?}
        //? if >=1.20.2 <1.21.11 {
        val origin = sections[i].origin
        action(SectionPos.asLong(origin.x shr 4, origin.y shr 4, origin.z shr 4))
        //?}
        //? if <1.20.2 {
        val origin = sections[i].chunk.origin
        action(SectionPos.asLong(origin.x shr 4, origin.y shr 4, origin.z shr 4))
        //?}
    }
    return true
}
