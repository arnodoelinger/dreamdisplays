package com.dreamdisplays.platform.client.compat.minecraft.window

import com.dreamdisplays.core.popout.WindowBackend
import com.dreamdisplays.util.OsInfo

/**
 * Platform choice of the default popout [WindowBackend].
 */
object WindowBackends {
    /**
     * Picks [WindowBackend.GLFW] on macOS and [WindowBackend.AWT] everywhere else;
     * 26.3 macOS uses [WindowBackend.SDL].
     */
    fun detectDefault(): WindowBackend =
        //? if >=26.3 {
        if (OsInfo.isMac) WindowBackend.SDL else WindowBackend.AWT
        //?} else
        /*if (OsInfo.isMac) WindowBackend.GLFW else WindowBackend.AWT*/
}
