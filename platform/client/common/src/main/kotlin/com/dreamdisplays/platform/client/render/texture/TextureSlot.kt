package com.dreamdisplays.platform.client.render.texture

/**
 * Where a texture sits in a display allocation: one RGBA texture, or the Y / U / V planes
 * plus the RGBA target they are converted into.
 */
internal enum class TextureSlot(val index: Int) {
    RGBA(0),
    Y(0),
    U(1),
    V(2),
    CONVERTED(3),
}
