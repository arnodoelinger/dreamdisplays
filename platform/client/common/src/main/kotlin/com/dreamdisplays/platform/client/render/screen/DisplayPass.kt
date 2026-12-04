package com.dreamdisplays.platform.client.render.screen

/**
 * Which pass draws the displays: the level pass, or the shader-pack replay
 * over the finished frame.
 */
enum class DisplayPass {
    MAIN,
    REPLAY,
}
